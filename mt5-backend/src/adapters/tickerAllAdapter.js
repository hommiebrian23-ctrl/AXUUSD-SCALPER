import crypto from "node:crypto";
import WebSocket from "ws";

const DEFAULT_BASE_URL = "https://api.tickerall.com";
const DEFAULT_WS_URL = "wss://api.tickerall.com/v1/stream";
const DEFAULT_TIMEOUT_MS = 25000;

/**
 * Redacts API keys or broker passwords from any error string before returning or logging.
 */
function redactSecrets(text, secrets = []) {
  let out = String(text || "");
  for (const s of secrets) {
    if (s && s.length >= 4) {
      out = out.split(s).join("[REDACTED]");
    }
  }
  out = out.replace(/cf_api_[a-zA-Z0-9_-]+/g, "[REDACTED_TICKERALL_KEY]");
  return out;
}

/**
 * Official TickerAll Universal MT5 Adapter.
 * Uses documented https://api.tickerall.com REST endpoints and wss://api.tickerall.com/v1/stream
 * with Bearer API key authentication and unique Idempotency-Key headers on every write.
 * Never invents endpoints and never simulates balances or order fills.
 */
export class TickerAllAdapter {
  constructor() {
    this.baseUrl = (process.env.TICKERALL_BASE_URL || DEFAULT_BASE_URL).trim().replace(/\/+$/, "");
    this.wsUrl = (process.env.TICKERALL_WS_URL || DEFAULT_WS_URL).trim();
  }

  getApiKey() {
    return (process.env.TICKERALL_API_KEY || "").trim();
  }

  isConfigured() {
    return this.getApiKey().length > 0;
  }

  generateIdempotencyKey(prefix = "hs", clientKey = null) {
    if (clientKey && /^[a-zA-Z0-9_:-]{8,128}$/.test(String(clientKey))) {
      return String(clientKey);
    }
    return `${prefix}_${crypto.randomUUID()}`;
  }

  async request({
    method = "GET",
    path,
    query = null,
    body = null,
    idempotencyKey = null,
    secretsToRedact = [],
  }) {
    const apiKey = this.getApiKey();
    if (!apiKey) {
      return {
        ok: false,
        status: 503,
        code: "TICKERALL_KEY_MISSING",
        message: "Server secret TICKERALL_API_KEY is not configured on the backend.",
      };
    }

    const url = new URL(`${this.baseUrl}${path}`);
    if (query && typeof query === "object") {
      for (const [k, v] of Object.entries(query)) {
        if (v !== undefined && v !== null && v !== "") {
          url.searchParams.set(k, String(v));
        }
      }
    }

    const upperMethod = method.toUpperCase();
    const isStateChanging = upperMethod === "POST" || upperMethod === "PATCH" || upperMethod === "DELETE" || upperMethod === "PUT";
    const headers = {
      Accept: "application/json",
      Authorization: `Bearer ${apiKey}`,
    };

    if (body !== null && body !== undefined) {
      headers["Content-Type"] = "application/json";
    }
    if (isStateChanging) {
      headers["Idempotency-Key"] = this.generateIdempotencyKey("hommie", idempotencyKey);
    }

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), DEFAULT_TIMEOUT_MS);

    try {
      const response = await fetch(url.toString(), {
        method: upperMethod,
        headers,
        body: body !== null && body !== undefined ? JSON.stringify(body) : undefined,
        signal: controller.signal,
      });

      const rawText = await response.text();
      let parsed = null;
      if (rawText) {
        try {
          parsed = JSON.parse(rawText);
        } catch {
          parsed = { raw: rawText.slice(0, 500) };
        }
      }

      if (!response.ok) {
        const apiErrCode = parsed?.code || parsed?.error?.code || `HTTP_${response.status}`;
        const rawMsg =
          parsed?.message ||
          parsed?.error?.message ||
          (typeof parsed?.error === "string" ? parsed.error : "") ||
          `TickerAll API returned HTTP ${response.status}`;
        return {
          ok: false,
          status: response.status,
          code: apiErrCode,
          isNotHot: response.status === 409 && String(apiErrCode).includes("NOT_HOT"),
          message: redactSecrets(rawMsg, [apiKey, ...secretsToRedact]),
          data: parsed,
        };
      }

      return {
        ok: true,
        status: response.status,
        data: parsed,
      };
    } catch (err) {
      const msg = err?.name === "AbortError" ? "TickerAll API request timed out." : err?.message || "Network error";
      return {
        ok: false,
        status: 504,
        code: "TICKERALL_NETWORK_ERROR",
        message: redactSecrets(msg, [apiKey, ...secretsToRedact]),
      };
    } finally {
      clearTimeout(timer);
    }
  }

  // --- Official Documented TickerAll REST Endpoints ---

  /**
   * POST /v1/sessions
   * Connects an MT5 (or MT4) broker account using terminalType: "MOBILE" and returns accountId.
   */
  async connectSession({ broker = "mt5", server, account, password, terminalType = "MOBILE", idempotencyKey = null }) {
    const numericAccount = Number(account);
    if (!Number.isSafeInteger(numericAccount) || numericAccount <= 0) {
      return {
        ok: false,
        status: 400,
        code: "INVALID_ACCOUNT_NUMBER",
        message: "MT5 account number must be a positive integer.",
      };
    }
    return this.request({
      method: "POST",
      path: "/v1/sessions",
      idempotencyKey,
      secretsToRedact: [password],
      body: {
        broker: String(broker || "mt5").toLowerCase() === "mt4" ? "mt4" : "mt5",
        server: String(server).trim(),
        account: numericAccount,
        password: String(password),
        terminalType: terminalType || "MOBILE",
      },
    });
  }

  /**
   * DELETE /v1/sessions/{accountId}
   * Terminates an active TickerAll broker session.
   */
  async disconnectSession(tickerallAccountId, idempotencyKey = null) {
    return this.request({
      method: "DELETE",
      path: `/v1/sessions/${encodeURIComponent(tickerallAccountId)}`,
      idempotencyKey,
    });
  }

  /**
   * DELETE /v1/accounts/{accountId}
   * Removes an account connection from TickerAll.
   */
  async deleteAccount(tickerallAccountId, idempotencyKey = null) {
    return this.request({
      method: "DELETE",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}`,
      idempotencyKey,
    });
  }

  /**
   * GET /v1/accounts
   * Lists connected accounts under the TickerAll API key (also serves as API connectivity check).
   */
  async listAccounts() {
    return this.request({
      method: "GET",
      path: "/v1/accounts",
    });
  }

  /**
   * GET /v1/accounts/{accountId}
   * Retrieves live account info, balance, equity, free margin, leverage, currency, and positions.
   */
  async getAccount(tickerallAccountId) {
    return this.request({
      method: "GET",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}`,
    });
  }

  /**
   * GET /v1/accounts/{accountId}/positions
   * Retrieves live open positions for the account.
   */
  async getOpenPositions(tickerallAccountId) {
    return this.request({
      method: "GET",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}/positions`,
    });
  }

  /**
   * GET /v1/accounts/{accountId}/symbols
   * Retrieves available native broker symbols.
   */
  async getSymbols(tickerallAccountId) {
    return this.request({
      method: "GET",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}/symbols`,
    });
  }

  /**
   * GET /v1/accounts/{accountId}/symbol-specs
   * Retrieves symbol lot rules (volumeMin/volumeMax/volumeStep) and stopsLevel.
   */
  async getSymbolSpecs(tickerallAccountId) {
    return this.request({
      method: "GET",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}/symbol-specs`,
    });
  }

  /**
   * GET /v1/accounts/{accountId}/symbols/{symbol}/quote
   * Retrieves current live Bid/Ask quote for a native broker symbol.
   */
  async getQuote(tickerallAccountId, symbol) {
    return this.request({
      method: "GET",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}/symbols/${encodeURIComponent(symbol)}/quote`,
    });
  }

  /**
   * POST /v1/accounts/{accountId}/orders
   * Executes a MARKET order with mandatory unique Idempotency-Key header.
   */
  async placeMarketOrder(
    tickerallAccountId,
    { symbol, side, volume, stopLoss = 0, takeProfit = 0, idempotencyKey = null }
  ) {
    const payload = {
      symbol: String(symbol).trim(),
      side: String(side).toUpperCase(),
      volume: Number(volume),
      type: "MARKET",
    };
    if (Number(stopLoss) > 0) payload.stopLoss = Number(stopLoss);
    if (Number(takeProfit) > 0) payload.takeProfit = Number(takeProfit);

    return this.request({
      method: "POST",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}/orders`,
      idempotencyKey,
      body: payload,
    });
  }

  /**
   * DELETE /v1/accounts/{accountId}/positions/{ticket}
   * Closes an open position (full close or partial close when volume is supplied).
   */
  async closePosition(tickerallAccountId, ticket, { volume = null, idempotencyKey = null } = {}) {
    const body = Number(volume) > 0 ? { volume: Number(volume) } : null;
    return this.request({
      method: "DELETE",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}/positions/${encodeURIComponent(ticket)}`,
      idempotencyKey,
      body,
    });
  }

  /**
   * PATCH /v1/accounts/{accountId}/positions/{ticket}
   * Modifies Stop Loss and/or Take Profit on an open position.
   */
  async modifyPosition(tickerallAccountId, ticket, { stopLoss, takeProfit, idempotencyKey = null }) {
    const body = {};
    if (stopLoss !== undefined && stopLoss !== null) body.stopLoss = Number(stopLoss);
    if (takeProfit !== undefined && takeProfit !== null) body.takeProfit = Number(takeProfit);

    return this.request({
      method: "PATCH",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}/positions/${encodeURIComponent(ticket)}`,
      idempotencyKey,
      body,
    });
  }

  /**
   * GET /v1/accounts/{accountId}/history
   * Retrieves closed position trading history with cursor pagination.
   */
  async getHistory(tickerallAccountId, { limit = 50, cursor = null } = {}) {
    return this.request({
      method: "GET",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}/history`,
      query: { limit, cursor },
    });
  }

  /**
   * GET /v1/accounts/{accountId}/deals-history
   * Retrieves granular MT5 deal history (IN/OUT, sl/tp close reason).
   */
  async getDealsHistory(tickerallAccountId, { limit = 50, cursor = null } = {}) {
    return this.request({
      method: "GET",
      path: `/v1/accounts/${encodeURIComponent(tickerallAccountId)}/deals-history`,
      query: { limit, cursor },
    });
  }

  /**
   * Opens a server-side authenticated WebSocket to wss://api.tickerall.com/v1/stream
   * and forwards ONLY events matching the caller's owned tickerallAccountId.
   * Keeps TICKERALL_API_KEY strictly on the backend.
   */
  openAccountStream(tickerallAccountId, { onMessage, onStatus, onError }) {
    const apiKey = this.getApiKey();
    if (!apiKey) {
      onError?.(new Error("TICKERALL_API_KEY is not configured."));
      return () => {};
    }

    const ws = new WebSocket(this.wsUrl, {
      headers: {
        Authorization: `Bearer ${apiKey}`,
      },
    });

    ws.on("open", () => {
      onStatus?.("connected");
    });

    ws.on("message", (raw) => {
      try {
        const event = JSON.parse(raw.toString("utf8"));
        const eventAccId = event?.accountId || event?.data?.accountId || event?.account_id;
        // Strict tenant isolation: never forward events belonging to other accounts on the shared API key
        if (!eventAccId || String(eventAccId) === String(tickerallAccountId)) {
          onMessage?.(event);
        }
      } catch {
        // Ignore non-JSON heartbeat frames
      }
    });

    ws.on("error", (err) => {
      onError?.(new Error(redactSecrets(err?.message || "WebSocket error", [apiKey])));
    });

    ws.on("close", () => {
      onStatus?.("closed");
    });

    return () => {
      try {
        ws.close();
      } catch {
        // Ignore close errors
      }
    };
  }
}
