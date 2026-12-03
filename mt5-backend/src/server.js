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
import { MT5BridgeAdapter } from "./adapters/mt5BridgeAdapter.js";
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
const mt5Adapter = new MT5BridgeAdapter();

const app = express();
app.use(helmet());
app.use(express.json({ limit: "64kb" }));

const allowedOrigins = (process.env.ALLOWED_ORIGINS || "https://hommiebrian23-ctrl.github.io")
  .split(",")
  .map((s) => s.trim())
  .filter(Boolean);

app.use(
  cors({
    origin(origin, cb) {
      // Allow Android WebView local asset requests (origin null/file) and allowlisted HTTPS origins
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

function safeAccountId(rawId) {
  const cleaned = String(rawId || "").replace(/[^a-zA-Z0-9_-]/g, "");
  return cleaned.length >= 1 && cleaned.length <= 128 ? cleaned : null;
}

function vaultDocId(uid, accountId) {
  return `${uid}__${accountId}`;
}

async function loadOwnedAccountAndSecret(uid, accountId) {
  const accountSnap = await db.collection("users").doc(uid).collection("mt5_accounts").doc(accountId).get();
  if (!accountSnap.exists) {
    return { error: { status: 404, code: "ACCOUNT_NOT_FOUND", message: "MT5 account not found for this user." } };
  }
  const accountMeta = { id: accountSnap.id, ...accountSnap.data() };
  if (accountMeta.userId !== uid) {
    return { error: { status: 403, code: "FORBIDDEN", message: "Account ownership check failed." } };
  }

  const vaultSnap = await db.collection("mt5_credential_vault").doc(vaultDocId(uid, accountId)).get();
  if (!vaultSnap.exists) {
    return { error: { status: 404, code: "VAULT_MISSING", message: "Encrypted broker credentials not found." } };
  }
  const secret = decryptBrokerSecret(vaultSnap.data(), uid, accountId);

  const riskSnap = await db.collection("users").doc(uid).collection("risk_settings").doc(accountId).get();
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

  return { accountMeta, secret, riskSettings };
}

// Public non-sensitive server health endpoint (never leaks bridge keys or user data)
app.get("/health", async (_req, res) => {
  res.json({
    ok: true,
    service: "hommie-scalper-mt5-backend",
    bridgeConfigured: Boolean(mt5Adapter.getBridgeConfig().baseUrl),
    timestamp: new Date().toISOString(),
  });
});

// All MT5 routes require verified Firebase Auth ID token
app.use("/api/mt5", requireFirebaseAuth);

// Inspect live Universal MT5 Bridge capabilities & terminal health
app.get("/api/mt5/bridge/capabilities", async (req, res) => {
  const forceRefresh = req.query.refresh === "1";
  const caps = forceRefresh || !mt5Adapter.capabilities.discoveredAt
    ? await mt5Adapter.discoverBridgeCapabilities()
    : mt5Adapter.capabilities;
  const health = caps.bridgeReachable ? await mt5Adapter.checkTerminalHealth() : null;
  res.json({
    ok: caps.bridgeReachable,
    capabilities: {
      discoveredAt: caps.discoveredAt,
      bridgeReachable: caps.bridgeReachable,
      discoverySource: caps.discoverySource,
      lastError: caps.lastError,
      operations: caps.operations,
    },
    terminalHealth: health?.ok ? health.data : null,
  });
});

// List authenticated user's MT5 accounts (metadata only — NEVER passwords)
app.get("/api/mt5/accounts", async (req, res) => {
  try {
    const snap = await db.collection("users").doc(req.user.uid).collection("mt5_accounts").get();
    const accounts = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    res.json({ ok: true, accounts });
  } catch (err) {
    res.status(500).json({ ok: false, code: "FIRESTORE_ERROR", message: "Failed to load MT5 accounts." });
  }
});

// Add + encrypt + validate a new MT5 broker account through the self-hosted Universal MT5 Bridge
app.post("/api/mt5/accounts/connect", async (req, res) => {
  try {
    const uid = req.user.uid;
    const brokerName = String(req.body?.brokerName || "").trim();
    const accountNumber = String(req.body?.accountNumber || "").trim();
    const password = String(req.body?.password || "");
    const server = String(req.body?.server || "").trim();
    const environment = String(req.body?.environment || "DEMO").toUpperCase() === "LIVE" ? "LIVE" : "DEMO";

    if (brokerName.length < 2 || brokerName.length > 80) {
      return res.status(400).json({ ok: false, code: "INVALID_INPUT", message: "Broker name must be 2–80 characters." });
    }
    if (!/^[a-zA-Z0-9_-]{4,24}$/.test(accountNumber)) {
      return res.status(400).json({ ok: false, code: "INVALID_INPUT", message: "Enter a valid MT5 account number." });
    }
    if (!password || password.length < 2 || password.length > 128) {
      return res.status(400).json({ ok: false, code: "INVALID_INPUT", message: "Trading password is required." });
    }
    if (server.length < 2 || server.length > 120) {
      return res.status(400).json({ ok: false, code: "INVALID_INPUT", message: "Broker server is required." });
    }

    // Validate live connection against the Universal MT5 Bridge BEFORE saving
    const connectResult = await mt5Adapter.connect({
      login: accountNumber,
      password,
      server,
      brokerName,
      environment,
    });

    const accountId =
      safeAccountId(req.body?.accountId) ||
      `mt5_${crypto.createHash("sha256").update(`${uid}:${brokerName}:${server}:${accountNumber}`).digest("hex").slice(0, 16)}`;

    // Encrypt broker credentials at rest bound to (uid, accountId)
    const encryptedVaultRecord = encryptBrokerSecret({
      userId: uid,
      accountId,
      login: accountNumber,
      password,
      server,
    });

    const masked = maskAccountNumber(accountNumber);
    const last4 = accountNumber.slice(-4);
    const status = connectResult.ok ? "CONNECTED" : "ERROR";

    const accountDocRef = db.collection("users").doc(uid).collection("mt5_accounts").doc(accountId);
    const existingSnap = await accountDocRef.get();
    const now = FieldValue.serverTimestamp();

    const metadataPayload = {
      userId: uid,
      brokerName,
      accountNumberMasked: masked,
      accountNumberLast4: last4,
      server,
      environment,
      connectionStatus: status,
      ...(connectResult.ok ? {} : { lastError: String(connectResult.message || "Bridge validation failed").slice(0, 300) }),
      testModePassed: existingSnap.exists ? Boolean(existingSnap.data()?.testModePassed) : false,
      createdAt: existingSnap.exists ? existingSnap.data().createdAt : now,
      updatedAt: now,
    };

    // Write encrypted vault + non-secret metadata atomically
    const batch = db.batch();
    batch.set(db.collection("mt5_credential_vault").doc(vaultDocId(uid, accountId)), {
      ...encryptedVaultRecord,
      updatedAt: now,
    });
    batch.set(accountDocRef, metadataPayload, { merge: false });
    await batch.commit();

    if (!connectResult.ok) {
      return res.status(connectResult.status || 502).json({
        ok: false,
        supported: connectResult.supported !== false,
        code: connectResult.code || "BRIDGE_CONNECT_FAILED",
        message: connectResult.message,
        account: { id: accountId, ...metadataPayload, createdAt: undefined, updatedAt: undefined },
      });
    }

    return res.json({
      ok: true,
      account: { id: accountId, ...metadataPayload, createdAt: undefined, updatedAt: undefined },
      bridgeResponse: connectResult.data,
    });
  } catch (err) {
    return res.status(500).json({
      ok: false,
      code: "CONNECT_ERROR",
      message: err?.message?.includes("CREDENTIALS_ENCRYPTION_KEY")
        ? "Backend encryption key is not configured. Set CREDENTIALS_ENCRYPTION_KEY on the backend server."
        : "Failed to save and validate MT5 account.",
    });
  }
});

// Reconnect an already-saved encrypted MT5 account without re-sending password from frontend
app.post("/api/mt5/accounts/:accountId/reconnect", async (req, res) => {
  const accountId = safeAccountId(req.params.accountId);
  if (!accountId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const result = await mt5Adapter.connect({
    login: loaded.secret.login,
    password: loaded.secret.password,
    server: loaded.secret.server,
    brokerName: loaded.accountMeta.brokerName,
    environment: loaded.accountMeta.environment,
  });

  await db
    .collection("users")
    .doc(req.user.uid)
    .collection("mt5_accounts")
    .doc(accountId)
    .update({
      connectionStatus: result.ok ? "CONNECTED" : "ERROR",
      ...(result.ok ? { lastError: FieldValue.delete() } : { lastError: String(result.message || "Reconnect failed").slice(0, 300) }),
      updatedAt: FieldValue.serverTimestamp(),
    });

  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// Disconnect an MT5 account through the bridge
app.post("/api/mt5/accounts/:accountId/disconnect", async (req, res) => {
  const accountId = safeAccountId(req.params.accountId);
  if (!accountId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const result = await mt5Adapter.disconnect({
    login: loaded.secret.login,
    server: loaded.secret.server,
  });

  await db
    .collection("users")
    .doc(req.user.uid)
    .collection("mt5_accounts")
    .doc(accountId)
    .update({
      connectionStatus: "DISCONNECTED",
      updatedAt: FieldValue.serverTimestamp(),
    });

  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// Delete an MT5 account metadata + encrypted vault entry
app.delete("/api/mt5/accounts/:accountId", async (req, res) => {
  const accountId = safeAccountId(req.params.accountId);
  if (!accountId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const batch = db.batch();
  batch.delete(db.collection("users").doc(req.user.uid).collection("mt5_accounts").doc(accountId));
  batch.delete(db.collection("mt5_credential_vault").doc(vaultDocId(req.user.uid, accountId)));
  await batch.commit();
  return res.json({ ok: true });
});

// Account info + balance/equity + open positions dashboard snapshot
app.get("/api/mt5/accounts/:accountId/dashboard", async (req, res) => {
  const accountId = safeAccountId(req.params.accountId);
  if (!accountId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const [health, accountInfo, balanceEquity, positions] = await Promise.all([
    mt5Adapter.checkTerminalHealth(),
    mt5Adapter.getAccountInfo({ login: loaded.secret.login }),
    mt5Adapter.getBalanceEquity({ login: loaded.secret.login }),
    mt5Adapter.getOpenPositions({ login: loaded.secret.login }),
  ]);

  res.json({
    ok: Boolean(health.ok || accountInfo.ok || balanceEquity.ok),
    account: loaded.accountMeta,
    health,
    accountInfo,
    balanceEquity,
    positions,
  });
});

// Available broker symbols
app.get("/api/mt5/accounts/:accountId/symbols", async (req, res) => {
  const accountId = safeAccountId(req.params.accountId);
  if (!accountId) return res.status(400).json({ ok: false, message: "Invalid accountId." });
  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const result = await mt5Adapter.getAvailableSymbols();
  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// Live market price for a symbol
app.get("/api/mt5/accounts/:accountId/prices/:symbol", async (req, res) => {
  const accountId = safeAccountId(req.params.accountId);
  const symbol = String(req.params.symbol || "").trim();
  if (!accountId || !symbol) return res.status(400).json({ ok: false, message: "Invalid accountId or symbol." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const result = await mt5Adapter.getMarketPrices({ symbol });
  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// Place validated MT5 market order (enforces lot bounds, stop-distance, risk limits, Emergency Stop & Live Test Mode gate)
app.post("/api/mt5/accounts/:accountId/orders", async (req, res) => {
  const accountId = safeAccountId(req.params.accountId);
  if (!accountId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const symbol = String(req.body?.symbol || "").trim();
  const side = String(req.body?.side || "").toUpperCase();
  const volume = Number(req.body?.volume);
  const stopLoss = req.body?.stopLoss ? Number(req.body.stopLoss) : 0;
  const takeProfit = req.body?.takeProfit ? Number(req.body.takeProfit) : 0;

  const [symbolsRes, tickRes, positionsRes, balanceRes] = await Promise.all([
    mt5Adapter.getAvailableSymbols(),
    mt5Adapter.getMarketPrices({ symbol }),
    mt5Adapter.getOpenPositions({ login: loaded.secret.login }),
    mt5Adapter.getBalanceEquity({ login: loaded.secret.login }),
  ]);

  const symbolList = Array.isArray(symbolsRes.data)
    ? symbolsRes.data
    : Array.isArray(symbolsRes.data?.symbols)
      ? symbolsRes.data.symbols
      : [];
  const symbolSpec = symbolList.find(
    (s) => (typeof s === "string" ? s : s.name || s.symbol)?.toUpperCase() === symbol.toUpperCase()
  );

  if (symbolsRes.ok && symbolList.length > 0 && !symbolSpec) {
    return res.status(400).json({
      ok: false,
      code: "SYMBOL_UNAVAILABLE",
      message: `Symbol '${symbol}' is not available on broker ${loaded.accountMeta.brokerName}.`,
    });
  }

  const openList = Array.isArray(positionsRes.data)
    ? positionsRes.data
    : Array.isArray(positionsRes.data?.positions)
      ? positionsRes.data.positions
      : [];

  const validation = validateMt5Order({
    accountMeta: loaded.accountMeta,
    riskSettings: loaded.riskSettings,
    order: { symbol, side, volume, stopLoss, takeProfit },
    symbolSpec: typeof symbolSpec === "object" ? symbolSpec : null,
    liveTick: tickRes.ok ? tickRes.data : null,
    openPositionsCount: openList.length,
    dailyPnl: balanceRes.ok ? Number(balanceRes.data?.dailyPnl || 0) : 0,
  });

  if (!validation.valid) {
    return res.status(400).json({
      ok: false,
      code: "ORDER_VALIDATION_FAILED",
      message: validation.errors.join(" "),
      errors: validation.errors,
    });
  }

  const result = await mt5Adapter.placeMarketOrder({
    symbol,
    side,
    volume,
    stopLoss,
    takeProfit,
  });
  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// Close an open MT5 position
app.post("/api/mt5/accounts/:accountId/positions/:ticket/close", async (req, res) => {
  const accountId = safeAccountId(req.params.accountId);
  const ticket = String(req.params.ticket || "").trim();
  if (!accountId || !ticket) return res.status(400).json({ ok: false, message: "Invalid accountId or ticket." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const result = await mt5Adapter.closePosition({
    ticket,
    symbol: req.body?.symbol,
    volume: req.body?.volume,
  });
  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// Modify Stop Loss or Take Profit on an open MT5 position
app.post("/api/mt5/accounts/:accountId/positions/:ticket/modify", async (req, res) => {
  const accountId = safeAccountId(req.params.accountId);
  const ticket = String(req.params.ticket || "").trim();
  if (!accountId || !ticket) return res.status(400).json({ ok: false, message: "Invalid accountId or ticket." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const hasSl = req.body?.stopLoss !== undefined && req.body?.stopLoss !== null;
  const hasTp = req.body?.takeProfit !== undefined && req.body?.takeProfit !== null;
  if (!hasSl && !hasTp) {
    return res.status(400).json({ ok: false, message: "Provide stopLoss and/or takeProfit." });
  }

  const result = hasSl
    ? await mt5Adapter.modifyStopLoss({
        ticket,
        symbol: req.body?.symbol,
        stopLoss: Number(req.body.stopLoss),
        takeProfit: hasTp ? Number(req.body.takeProfit) : undefined,
      })
    : await mt5Adapter.modifyTakeProfit({
        ticket,
        symbol: req.body?.symbol,
        takeProfit: Number(req.body.takeProfit),
      });

  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

// Trading history
app.get("/api/mt5/accounts/:accountId/history", async (req, res) => {
  const accountId = safeAccountId(req.params.accountId);
  if (!accountId) return res.status(400).json({ ok: false, message: "Invalid accountId." });

  const loaded = await loadOwnedAccountAndSecret(req.user.uid, accountId);
  if (loaded.error) return res.status(loaded.error.status).json({ ok: false, ...loaded.error });

  const result = await mt5Adapter.getTradingHistory({
    days: Number(req.query.days || 7),
    limit: Number(req.query.limit || 50),
  });
  return res.status(result.ok ? 200 : result.status || 502).json(result);
});

app.listen(PORT, () => {
  console.log(`[HOMMIE_SCALPER MT5 Backend] Listening on port ${PORT}`);
  mt5Adapter.discoverBridgeCapabilities().then((caps) => {
    console.log(
      `[MT5BridgeAdapter] Discovery complete: reachable=${caps.bridgeReachable}, source=${caps.discoverySource}`
    );
  });
});
