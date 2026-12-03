import "dotenv/config";
import express from "express";
import cors from "cors";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import crypto from "node:crypto";
import { initializeApp, applicationDefault } from "firebase-admin/app";
import { getFirestore, FieldValue } from "firebase-admin/firestore";
import { requireFirebaseAuth } from "./middleware/firebaseAuth.js";
import { encryptBrokerSecret, decryptBrokerSecret, maskAccountNumber } from "./crypto/credentialVault.js";
import { TickerAllAdapter } from "./adapters/tickerAllAdapter.js";
import { validateMt5Order } from "./services/mt5OrderValidator.js";

const PORT = Number(process.env.PORT || 8080);
const FIREBASE_PROJECT_ID = process.env.FIREBASE_PROJECT_ID || "gen-lang-client-0081603647";
const FIRESTORE_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-axuusdsc-c3221d53-0bbe-494f-b442-67553041c242";

const firebaseApp = initializeApp({
  credential: applicationDefault(),
  projectId: FIREBASE_PROJECT_ID,
});

// Always bind explicitly to the provisioned named Firestore database
const db = getFirestore(firebaseApp, FIRESTORE_DATABASE_ID);
const tickerAll = new TickerAllAdapter();

export const app = express();
app.use(helmet());
app.use(express.json({ limit: "64kb" }));

const allowedOrigins = (process.env.ALLOWED_ORIGINS || "https://hommiebrian23-ctrl.github.io")
  .split(",")
  .map((s) => s.trim())
  .filter(Boolean);

app.use(
  cors({
    origin(origin, cb) {
      // Allow Android WebView local assets (origin null/file) and allowlisted HTTPS origins
      if (!origin || origin === "null" || allowedOrigins.includes(origin)) {
        return cb(null, true);
      }
      return cb(new Error("Origin not permitted by CORS policy."));
    },
    credentials: false,
  })
);

app.use(
  rateLimit({
    windowMs: 60 * 1000,
    max: 120,
    standardHeaders: true,
    legacyHeaders: false,
  })
);

function safeDocId(rawId) {
  const cleaned = String(rawId || "").replace(/[^a-zA-Z0-9_-]/g, "");
  return cleaned.length >= 1 && cleaned.length <= 128 ? cleaned : null;
}

function vaultDocId(uid, accountDocId) {
  return `${uid}__${accountDocId}`;
}

function getClientIdempotencyKey(req) {
  const raw = req.headers["idempotency-key"];
  return typeof raw === "string" && raw.trim().length >= 8 ? raw.trim().slice(0, 128) : null;
}

function extractTickerAllAccountId(payload) {
  return (
    payload?.accountId ||
    payload?.account_id ||
    payload?.id ||
    payload?.session?.accountId ||
    payload?.data?.accountId ||
    null
  );
}

/**
 * Loads an MT5 account owned strictly by req.user.uid + its server-only decrypted vault secret
 * + its per-account risk settings + Demo Test Mode verification status.
 */
async function loadOwnedAccountAndSecret(uid, accountDocId) {
  const accountRef = db.collection("users").doc(uid).collection("mt5_accounts").doc(accountDocId);
  const accountSnap = await accountRef.get();
  if (!accountSnap.exists) {
    return { error: { status: 404, code: "ACCOUNT_NOT_FOUND", message: "MT5 account not found for this user." } };
  }
  const accountMeta = { id: accountSnap.id, ...accountSnap.data() };
  if (accountMeta.userId !== uid) {
    return { error: { status: 403, code: "FORBIDDEN", message: "Account ownership check failed." } };
  }

  const vaultSnap = await db.collection("mt5_credential_vault").doc(vaultDocId(uid, accountDocId)).get();
  const secret = vaultSnap.exists ? decryptBrokerSecret(vaultSnap.data(), uid, accountDocId) : null;

  const riskSnap = await db.collection("users").doc(uid).collection("risk_settings").doc(accountDocId).get();
  const riskSettings = riskSnap.exists ? riskSnap.data() : null;

  if (!accountMeta.testModePassed) {
    const passedRunSnap = await db
      .collection("users")
      .doc(uid)
      .collection("test_runs")
      .where("allPassed", "==", true)
      .limit(1)
      .get();
    if (!passedRunSnap.empty) {
      accountMeta.testModePassed = true;
    }
  }

  return { accountRef, accountMeta, secret, riskSettings };
}

/**
 * Executes a TickerAll operation and transparently re-warms a cold session once
 * if TickerAll returns 409 BROKER_ACCOUNT_NOT_HOT using the owner's encrypted vault credentials.
 */
async function runWithHotSession(loaded, fn) {
  let taId = loaded.accountMeta.tickerallAccountId;

  if (!taId) {
    if (!loaded.secret) {
      return {
        ok: false,
        status: 409,
        code: "SESSION_NOT_CONNECTED",
        message: "TickerAll session is not connected. Reconnect your MT5 account.",
      };
    }
    const reconnect = await tickerAll.connectSession({
      broker: loaded.accountMeta.platform || "mt5",
      server: loaded.secret.server,
      account: loaded.secret.login,
      password: loaded.secret.password,
      terminalType: "MOBILE",
    });
    if (!reconnect.ok) return reconnect;
    taId = extractTickerAllAccountId(reconnect.data);
    if (!taId) {
      return { ok: false, status: 502, code: "MISSING_ACCOUNT_ID", message: "TickerAll did not return an accountId." };
    }
    loaded.accountMeta.tickerallAccountId = taId;
    await loaded.accountRef.update({
      tickerallAccountId: taId,
      connectionStatus: "CONNECTED",
      lastError: FieldValue.delete(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  }

  let result = await fn(taId);

  if (!result.ok && result.isNotHot && loaded.secret) {
    const reheat = await tickerAll.connectSession({
      broker: loaded.accountMeta.platform || "mt5",
      server: loaded.secret.server,
      account: loaded.secret.login,
      password: loaded.secret.password,
      terminalType: "MOBILE",
    });
    if (reheat.ok) {
      const nextTaId = extractTickerAllAccountId(reheat.data) || taId;
      if (nextTaId !== taId) {
        loaded.accountMeta.tickerallAccountId = nextTaId;
        await loaded.accountRef.update({
          tickerallAccountId: nextTaId,
          connectionStatus: "CONNECTED",
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
      result = await fn(nextTaId);
    }
  }

  return result;
}

function normalizeAccountMetrics(accountPayload) {
  const src = accountPayload?.account || accountPayload?.data || accountPayload || {};
  const balance = Number(src.balance ?? src.accountInfo?.balance);
  const equity = Number(src.equity ?? src.accountInfo?.equity);
  const freeMargin = Number(src.freeMargin ?? src.marginFree ?? src.free_margin ?? src.margin_free);
  const margin = Number(src.margin ?? src.usedMargin);
  const leverage = Number(src.leverage);
  const currency = src.currency || src.depositCurrency || "USD";
  const dailyPnl = Number(src.dailyPnl ?? src.dailyProfit ?? src.profit);
  return {
    balance: Number.isFinite(balance) ? balance : null,
    equity: Number.isFinite(equity) ? equity : null,
    freeMargin: Number.isFinite(freeMargin) ? freeMargin : null,
    margin: Number.isFinite(margin) ? margin : null,
    leverage: Number.isFinite(leverage) ? leverage : null,
    currency,
    dailyPnl: Number.isFinite(dailyPnl) ? dailyPnl : null,
    status: src.status || (src.connected ? "connected" : undefined),
    raw: src,
  };
}

function normalizePositions(posPayload, accountPayload) {
  const list = Array.isArray(posPayload)
    ? posPayload
    : Array.isArray(posPayload?.positions)
      ? posPayload.positions
      : Array.isArray(posPayload?.data)
        ? posPayload.data
        : Array.isArray(accountPayload?.positions)
          ? accountPayload.positions
          : [];
  return list.map((p) => ({
    ticket: String(p.ticket ?? p.id ?? p.positionId ?? p.position ?? ""),
    symbol: String(p.symbol || ""),
    side: String(p.side ?? p.type ?? "OPEN").toUpperCase(),
    volume: Number(p.volume ?? p.lots ?? 0),
    entryPrice: Number(p.entryPrice ?? p.openPrice ?? p.priceOpen ?? 0),
    currentPrice: Number(p.currentPrice ?? p.priceCurrent ?? 0),
    stopLoss: Number(p.stopLoss ?? p.sl ?? 0),
    takeProfit: Number(p.takeProfit ?? p.tp ?? 0),
    profit: Number(p.profit ?? 0),
    openTime: p.brokerOpenTime ?? p.openTime ?? p.time ?? null,
  }));
}

// Public non-sensitive server health check (NEVER leaks TICKERALL_API_KEY or user data)
app.get("/health", (_req, res) => {
  res.json({
    ok: true,
    service: "hommie-scalper-tickerall-backend",
    provider: "TICKERALL",
    apiBaseUrl: tickerAll.baseUrl,
    apiKeyConfigured: tickerAll.isConfigured(),
    timestamp: new Date().toISOString(),
  });
});

// Build router for all authenticated TickerAll Universal MT5 endpoints
const router = express.Router();
router.use(requireFirebaseAuth);

// 1. Verify live TickerAll API connectivity (GET /v1/accounts — returns only connection health & count, never other users' accounts)
router.get("/status", async (_req, res) => {
  const result = await tickerAll.listAccounts();
  if (!result.ok) {
    return res.status(result.status || 502).json({
      ok: false,
      provider: "TICKERALL",
      code: result.code,
      message: result.message,
    });
  }
  const list = Array.isArray(result.data)
    ? result.data
    : Array.isArray(result.data?.accounts)
      ? result.data.accounts
      : Array.isArray(result.data?.data)
        ? result.data.data
        : [];
  return res.json({
    ok: true,
    provider: "TICKERALL",
    apiBaseUrl: tickerAll.baseUrl,
    terminalType: "MOBILE",
    connectedPoolCount: list.length,
    checkedAt: new Date().toISOString(),
  });
});

// 2. List authenticated user's own TickerAll MT5 accounts (strict owner isolation; NEVER returns passwords)
router.get("/accounts", async (req, res) => {
  try {
    const snap = await db.collection("users").doc(req.user.uid).collection("mt5_accounts").get();
    const accounts = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    res.json({ ok: true, accounts });
  } catch {
    res.status(500).json({ ok: false, code: "FIRESTORE_ERROR", message: "Failed to load user MT5 accounts." });
  }
});

// 3. Connect & verify an MT5 broker account via POST /v1/sessions (terminalType: "MOBILE")
router.post("/accounts/connect", async (req, res) => {
  try {
    const uid = req.user.uid;
    const brokerName = String(req.body?.brokerName || "").trim();
    const platform = String(req.body?.platform || "mt5").toLowerCase() === "mt4" ? "mt4" : "mt5";
    const accountNumber = String(req.body?.accountNumber || "").trim();
    const password = String(req.body?.password || "");
    const server = String(req.body?.server || "").trim();
    const requestedEnv = String(req.body?.environment || "DEMO").toUpperCase() === "LIVE" ? "LIVE" : "DEMO";

    if (brokerName.length < 2 || brokerName.length > 80) {
      return res.status(400).json({ ok: false, code: "INVALID_INPUT", message: "Broker name must be 2–80 characters." });
    }
    if (!/^\d{4,20}$/.test(accountNumber)) {
      return res.status(400).json({ ok: false, code: "INVALID_INPUT", message: "MT5 login must be a valid numeric account number." });
    }
    if (!password || password.length < 2 || password.length > 128) {
      return res.status(400).json({ ok: false, code: "INVALID_INPUT", message: "MT5 trading password is required." });
    }
    if (server.length < 2 || server.length > 120) {
      return res.status(400).json({ ok: false, code: "INVALID_INPUT", message: "Broker server name is required." });
    }

    // Call official TickerAll POST /v1/sessions with terminalType: "MOBILE" and unique Idempotency-Key
    const sessionResult = await tickerAll.connectSession({
      broker: platform,
      server,
      account: accountNumber,
      password,
      terminalType: "MOBILE",
      idempotencyKey: getClientIdempotencyKey(req),
    });

    const tickerallAccountId = sessionResult.ok ? extractTickerAllAccountId(sessionResult.data) : null;
    const resolvedEnv =
      typeof sessionResult.data?.isDemo === "boolean"
        ? sessionResult.data.isDemo
          ? "DEMO"
          : "LIVE"
        : requestedEnv;

    const accountDocId =
      safeDocId(req.body?.accountId) ||
      `ta_${crypto.createHash("sha256").update(`${uid}:${platform}:${server}:${accountNumber}`).digest("hex").slice(0, 16)}`;

    // Encrypt broker password at rest bound strictly to (uid, accountDocId) in server-only vault
    const encryptedVaultRecord = encryptBrokerSecret({
      userId: uid,
      accountId: accountDocId,
      login: accountNumber,
      password,
      server,
    });

    const masked = maskAccountNumber(accountNumber);
    const last4 = accountNumber.slice(-4);
    const accountDocRef = db.collection("users").doc(uid).collection("mt5_accounts").doc(accountDocId);
    const existingSnap = await accountDocRef.get();
    const now = FieldValue.serverTimestamp();

    const metadataPayload = {
      userId: uid,
      ...(tickerallAccountId ? { tickerallAccountId: String(tickerallAccountId).slice(0, 128) } : {}),
      platform,
      terminalType: "MOBILE",
      brokerName,
      accountNumberMasked: masked,
      accountNumberLast4: last4,
      server,
      environment: resolvedEnv,
      connectionStatus: sessionResult.ok && tickerallAccountId ? "CONNECTED" : "ERROR",
      ...(sessionResult.ok && tickerallAccountId
        ? {}
        : { lastError: String(sessionResult.message || "TickerAll session validation failed").slice(0, 300) }),
      testModePassed: existingSnap.exists ? Boolean(existingSnap.data()?.testModePassed) : false,
      createdAt: existingSnap.exists ? existingSnap.data().createdAt : now,
      updatedAt: now,
    };

    const batch = db.batch();
    batch.set(db.collection("mt5_credential_vault").doc(vaultDocId(uid, accountDocId)), {
      ...encryptedVaultRecord,
      updatedAt: now,
    });
    batch.set(accountDocRef, metadataPayload, { merge: false });
    await batch.commit();

    if (!sessionResult.ok || !tickerallAccountId) {
      return res.status(sessionResult.status || 502).json({
        ok: false,
        code: sessionResult.code || "TICKERALL_CONNECT_FAILED",
        message: sessionResult.message || "Failed to establish TickerAll MT5 session.",
        account: { id: accountDocId, ...metadataPayload, createdAt: undefined, updatedAt: undefined },
      });
    }

    return res.json({
      ok: true,
      account: { id: accountDocId, ...metadataPayload, createdAt: undefined, updatedAt: undefined },
      session: {
        accountId: tickerallAccountId,
        isDemo: resolvedEnv === "DEMO",
        status: sessionResult.data?.status || "connected",
        expiresAt: sessionResult.data?.expiresAt || null,
      },
    });
  } catch (err) {
    return res.status(500).json({
      ok: false,
      code: "CONNECT_ERROR",
      message: err?.message?.includes("CREDENTIALS_ENCRYPTION_KEY")
        ? "Backend encryption key CREDENTIALS_ENCRYPTION_KEY is not configured."
        : "Failed to connect MT5 account through TickerAll.",
    });
  }
});

// 4. Reconnect an existing user-owned MT5 account using encrypted vault credentials
router.post("/accounts/:accountId/reconnect", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  if (!accountDocId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });
  if (!loaded.secret) return res.status(404).json({ ok: false, message: "Encrypted credentials not found." });

  const result = await tickerAll.connectSession({
    broker: loaded.accountMeta.platform || "mt5",
    server: loaded.secret.server,
    account: loaded.secret.login,
    password: loaded.secret.password,
    terminalType: "MOBILE",
    idempotencyKey: getClientIdempotencyKey(req),
  });

  const taId = result.ok ? extractTickerAllAccountId(result.data) : null;
  await loaded.accountRef.update({
    ...(taId ? { tickerallAccountId: String(taId).slice(0, 128) } : {}),
    connectionStatus: result.ok && taId ? "CONNECTED" : "ERROR",
    ...(result.ok && taId
      ? { lastError: FieldValue.delete() }
      : { lastError: String(result.message || "Reconnect failed").slice(0, 300) }),
    updatedAt: FieldValue.serverTimestamp(),
  });

  return res.status(result.ok ? 200 : result.status || 502).json({
    ok: Boolean(result.ok && taId),
    tickerallAccountId: taId,
    message: result.message,
    data: result.data,
  });
});

// 5. Disconnect active TickerAll session (DELETE /v1/sessions/{accountId})
router.post("/accounts/:accountId/disconnect", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  if (!accountDocId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  let result = { ok: true };
  if (loaded.accountMeta.tickerallAccountId) {
    result = await tickerAll.disconnectSession(
      loaded.accountMeta.tickerallAccountId,
      getClientIdempotencyKey(req)
    );
  }

  await loaded.accountRef.update({
    connectionStatus: "DISCONNECTED",
    updatedAt: FieldValue.serverTimestamp(),
  });

  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// 6. Delete user-owned MT5 account from TickerAll + Firestore metadata + encrypted vault
router.delete("/accounts/:accountId", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  if (!accountDocId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (!loaded.error && loaded.accountMeta?.tickerallAccountId) {
    await tickerAll.disconnectSession(loaded.accountMeta.tickerallAccountId).catch(() => {});
    await tickerAll.deleteAccount(loaded.accountMeta.tickerallAccountId).catch(() => {});
  }

  const batch = db.batch();
  batch.delete(db.collection("users").doc(req.user.uid).collection("mt5_accounts").doc(accountDocId));
  batch.delete(db.collection("mt5_credential_vault").doc(vaultDocId(req.user.uid, accountDocId)));
  await batch.commit();
  return res.json({ ok: true });
});

// 7. Account Info, Balance, Equity, Free Margin & Open Positions (GET /v1/accounts/{id} + /positions)
router.get("/accounts/:accountId/dashboard", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  if (!accountDocId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const accountRes = await runWithHotSession(loaded, (taId) => tickerAll.getAccount(taId));
  if (!accountRes.ok) {
    return res.status(accountRes.status || 502).json({
      ok: false,
      code: accountRes.code,
      message: accountRes.message,
      account: loaded.accountMeta,
    });
  }

  const taId = loaded.accountMeta.tickerallAccountId;
  const positionsRes = await tickerAll.getOpenPositions(taId);
  const metrics = normalizeAccountMetrics(accountRes.data);
  const positions = normalizePositions(positionsRes.ok ? positionsRes.data : null, accountRes.data);

  return res.json({
    ok: true,
    account: loaded.accountMeta,
    metrics,
    positions,
    accountInfo: { ok: true, data: metrics },
    balanceEquity: { ok: true, data: metrics },
    positionsStatus: { ok: positionsRes.ok || Array.isArray(accountRes.data?.positions) },
  });
});

// 8. Available Broker Symbols & Specs (GET /v1/accounts/{id}/symbols + /symbol-specs)
router.get("/accounts/:accountId/symbols", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  if (!accountDocId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const [symRes, specsRes] = await Promise.all([
    runWithHotSession(loaded, (taId) => tickerAll.getSymbols(taId)),
    loaded.accountMeta.tickerallAccountId
      ? tickerAll.getSymbolSpecs(loaded.accountMeta.tickerallAccountId)
      : Promise.resolve({ ok: false }),
  ]);

  if (!symRes.ok && !specsRes.ok) {
    return res.status(symRes.status || 502).json(symRes);
  }

  const rawSpecs = Array.isArray(specsRes.data)
    ? specsRes.data
    : Array.isArray(specsRes.data?.symbols)
      ? specsRes.data.symbols
      : Array.isArray(specsRes.data?.data)
        ? specsRes.data.data
        : [];
  const rawSymbols = Array.isArray(symRes.data)
    ? symRes.data
    : Array.isArray(symRes.data?.symbols)
      ? symRes.data.symbols
      : Array.isArray(symRes.data?.data)
        ? symRes.data.data
        : [];

  return res.json({
    ok: true,
    data: rawSpecs.length > 0 ? rawSpecs : rawSymbols,
  });
});

// 9. Live Market Quote (GET /v1/accounts/{id}/symbols/{symbol}/quote)
router.get("/accounts/:accountId/prices/:symbol", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  const symbol = String(req.params.symbol || "").trim();
  if (!accountDocId || !symbol) return res.status(400).json({ ok: false, message: "Invalid accountId or symbol." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const result = await runWithHotSession(loaded, (taId) => tickerAll.getQuote(taId, symbol));
  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// 10. Execute Validated Market Order (POST /v1/accounts/{id}/orders + Idempotency-Key)
router.post("/accounts/:accountId/orders", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  if (!accountDocId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const symbol = String(req.body?.symbol || "").trim();
  const side = String(req.body?.side || "").toUpperCase();
  const volume = Number(req.body?.volume);
  const stopLoss = req.body?.stopLoss ? Number(req.body.stopLoss) : 0;
  const takeProfit = req.body?.takeProfit ? Number(req.body.takeProfit) : 0;
  const idempotencyKey = getClientIdempotencyKey(req) || tickerAll.generateIdempotencyKey("ord");

  const accountRes = await runWithHotSession(loaded, (taId) => tickerAll.getAccount(taId));
  if (!accountRes.ok) {
    return res.status(accountRes.status || 502).json(accountRes);
  }
  const taId = loaded.accountMeta.tickerallAccountId;

  const [specsRes, quoteRes, positionsRes] = await Promise.all([
    tickerAll.getSymbolSpecs(taId),
    tickerAll.getQuote(taId, symbol),
    tickerAll.getOpenPositions(taId),
  ]);

  const specList = Array.isArray(specsRes.data)
    ? specsRes.data
    : Array.isArray(specsRes.data?.symbols)
      ? specsRes.data.symbols
      : Array.isArray(specsRes.data?.data)
        ? specsRes.data.data
        : [];
  const symbolSpec = specList.find(
    (s) => (typeof s === "string" ? s : s.name || s.symbol)?.toUpperCase() === symbol.toUpperCase()
  );

  if (specsRes.ok && specList.length > 0 && !symbolSpec) {
    return res.status(400).json({
      ok: false,
      code: "SYMBOL_UNAVAILABLE",
      message: `Symbol '${symbol}' is not available on broker ${loaded.accountMeta.brokerName}.`,
    });
  }

  const metrics = normalizeAccountMetrics(accountRes.data);
  const openPositions = normalizePositions(positionsRes.ok ? positionsRes.data : null, accountRes.data);
  const floatingPnl = openPositions.reduce((s, p) => s + Number(p.profit || 0), 0);

  const validation = validateMt5Order({
    accountMeta: loaded.accountMeta,
    riskSettings: loaded.riskSettings,
    order: { symbol, side, volume, stopLoss, takeProfit },
    symbolSpec: typeof symbolSpec === "object" ? symbolSpec : null,
    liveTick: quoteRes.ok ? quoteRes.data : null,
    openPositionsCount: openPositions.length,
    dailyPnl: metrics.dailyPnl ?? floatingPnl,
  });

  if (!validation.valid) {
    return res.status(400).json({
      ok: false,
      code: "ORDER_VALIDATION_FAILED",
      message: validation.errors.join(" "),
      errors: validation.errors,
    });
  }

  const orderRes = await tickerAll.placeMarketOrder(taId, {
    symbol,
    side,
    volume,
    stopLoss,
    takeProfit,
    idempotencyKey,
  });

  return res.status(orderRes.ok ? 200 : orderRes.status || 502).json({
    ...orderRes,
    idempotencyKey,
  });
});

// 11. Close Position — Full or Partial (DELETE /v1/accounts/{id}/positions/{ticket} + Idempotency-Key)
router.post("/accounts/:accountId/positions/:ticket/close", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  const ticket = String(req.params.ticket || "").trim();
  if (!accountDocId || !ticket) return res.status(400).json({ ok: false, message: "Invalid accountId or ticket." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const result = await runWithHotSession(loaded, (taId) =>
    tickerAll.closePosition(taId, ticket, {
      volume: req.body?.volume ? Number(req.body.volume) : null,
      idempotencyKey: getClientIdempotencyKey(req),
    })
  );
  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// 12. Modify Stop Loss and/or Take Profit (PATCH /v1/accounts/{id}/positions/{ticket} + Idempotency-Key)
router.post("/accounts/:accountId/positions/:ticket/modify", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  const ticket = String(req.params.ticket || "").trim();
  if (!accountDocId || !ticket) return res.status(400).json({ ok: false, message: "Invalid accountId or ticket." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const hasSl = req.body?.stopLoss !== undefined && req.body?.stopLoss !== null;
  const hasTp = req.body?.takeProfit !== undefined && req.body?.takeProfit !== null;
  if (!hasSl && !hasTp) {
    return res.status(400).json({ ok: false, message: "Provide stopLoss and/or takeProfit." });
  }

  const result = await runWithHotSession(loaded, (taId) =>
    tickerAll.modifyPosition(taId, ticket, {
      stopLoss: hasSl ? Number(req.body.stopLoss) : undefined,
      takeProfit: hasTp ? Number(req.body.takeProfit) : undefined,
      idempotencyKey: getClientIdempotencyKey(req),
    })
  );
  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// 13. Trading History & MT5 Deals History (GET /v1/accounts/{id}/history + /deals-history)
router.get("/accounts/:accountId/history", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  if (!accountDocId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const limit = Math.min(100, Math.max(1, Number(req.query.limit || 50)));
  const cursor = req.query.cursor ? String(req.query.cursor) : null;

  const historyRes = await runWithHotSession(loaded, (taId) => tickerAll.getHistory(taId, { limit, cursor }));
  if (!historyRes.ok) {
    const dealsRes = await runWithHotSession(loaded, (taId) => tickerAll.getDealsHistory(taId, { limit, cursor }));
    return res.status(dealsRes.ok ? 200 : dealsRes.status || 502).json(dealsRes);
  }
  return res.json(historyRes);
});

// 14. Tenant-Isolated Server-Sent Events Relay for TickerAll WebSocket Live Updates (wss://api.tickerall.com/v1/stream)
router.get("/accounts/:accountId/stream", async (req, res) => {
  const accountDocId = safeDocId(req.params.accountId);
  if (!accountDocId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountDocId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });
  if (!loaded.accountMeta.tickerallAccountId) {
    return res.status(409).json({ ok: false, message: "Account is not connected to an active TickerAll session." });
  }

  res.setHeader("Content-Type", "text/event-stream");
  res.setHeader("Cache-Control", "no-cache");
  res.setHeader("Connection", "keep-alive");
  res.flushHeaders?.();

  const sendSse = (eventName, payload) => {
    res.write(`event: ${eventName}\ndata: ${JSON.stringify(payload)}\n\n`);
  };

  const closeStream = tickerAll.openAccountStream(loaded.accountMeta.tickerallAccountId, {
    onStatus: (status) => sendSse("status", { status }),
    onMessage: (evt) => sendSse("tickerall", evt),
    onError: (err) => sendSse("error", { message: err.message }),
  });

  const keepAlive = setInterval(() => {
    res.write(": ping\n\n");
  }, 25000);

  req.on("close", () => {
    clearInterval(keepAlive);
    closeStream();
  });
});

// Mount under official /api/tickerall namespace
app.use("/api/tickerall", router);

// Start HTTP server when executed directly (Cloud Run / Docker / local Node)
if (process.env.K_SERVICE || process.env.RUN_DIRECT !== "false") {
  app.listen(PORT, () => {
    console.log(`[HOMMIE_SCALPER TickerAll Backend] Listening on port ${PORT} (apiKeyConfigured=${tickerAll.isConfigured()})`);
  });
}
