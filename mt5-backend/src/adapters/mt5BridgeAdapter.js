import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const CONTRACT_PATH = path.resolve(__dirname, "../../mt5-bridge-contract.json");

const REQUIRED_OPERATIONS = [
  "connect",
  "disconnect",
  "getAccountInfo",
  "getBalanceEquity",
  "getMarketPrices",
  "getAvailableSymbols",
  "getOpenPositions",
  "placeMarketOrder",
  "closePosition",
  "modifyStopLoss",
  "modifyTakeProfit",
  "getTradingHistory",
  "checkTerminalHealth",
];

function sanitizeUrl(url) {
  return String(url || "").trim().replace(/\/+$/, "");
}

function redactSecrets(text) {
  const apiKey = process.env.MT5_BRIDGE_API_KEY || "";
  let out = String(text || "");
  if (apiKey && apiKey.length >= 6) {
    out = out.split(apiKey).join("[REDACTED_BRIDGE_KEY]");
  }
  return out.replace(/"password"\s*:\s*"[^"]*"/gi, '"password":"[REDACTED]"');
}

/**
 * Dedicated Universal MT5 Bridge Adapter.
 *
 * Security & Integrity Rules:
 * - Reads MT5_BRIDGE_URL and MT5_BRIDGE_API_KEY strictly from server environment variables.
 * - Inspects the real bridge's OpenAPI schema (/openapi.json or /swagger.json) and /health endpoint
 *   before dispatching operations so unverified/missing routes are never silently invented.
 * - Reports unsupported operations clearly as { ok: false, supported: false, code: "OPERATION_NOT_SUPPORTED" }.
 * - Never returns simulated balances, simulated market prices, or fake order executions.
 */
export class MT5BridgeAdapter {
  constructor() {
    this.contract = JSON.parse(fs.readFileSync(CONTRACT_PATH, "utf8"));
    this.capabilities = {
      discoveredAt: null,
      bridgeReachable: false,
      discoverySource: "uninitialized",
      availableRawRoutes: [],
      operations: {},
      lastError: null,
    };
    this._resetOperationsFromContract();
  }

  _resetOperationsFromContract() {
    this.capabilities.operations = {};
    for (const op of REQUIRED_OPERATIONS) {
      const def = this.contract.operations[op] || {};
      this.capabilities.operations[op] = {
        supported: Boolean(def.verified),
        method: (def.method || "GET").toUpperCase(),
        path: def.path || null,
        source: def.verified ? "contract" : "unverified",
      };
    }
  }

  getBridgeConfig() {
    const baseUrl = sanitizeUrl(process.env.MT5_BRIDGE_URL);
    const apiKey = (process.env.MT5_BRIDGE_API_KEY || "").trim();
    const authHeader = (process.env.MT5_BRIDGE_AUTH_HEADER || "X-API-Key").trim();
    const authPrefix = (process.env.MT5_BRIDGE_AUTH_PREFIX || "").trim();
    const timeoutMs = Math.max(3000, Math.min(60000, Number(process.env.MT5_BRIDGE_TIMEOUT_MS || 15000)));
    return { baseUrl, apiKey, authHeader, authPrefix, timeoutMs };
  }

  _buildHeaders(includeJson = true) {
    const { apiKey, authHeader, authPrefix } = this.getBridgeConfig();
    const headers = { Accept: "application/json" };
    if (includeJson) headers["Content-Type"] = "application/json";
    if (apiKey) {
      headers[authHeader] = authPrefix ? `${authPrefix} ${apiKey}` : apiKey;
    }
    return headers;
  }

  async _rawFetch(routePath, { method = "GET", query = null, body = null } = {}) {
    const { baseUrl, timeoutMs } = this.getBridgeConfig();
    if (!baseUrl) {
      return {
        ok: false,
        status: 503,
        code: "BRIDGE_NOT_CONFIGURED",
        message: "MT5_BRIDGE_URL is not configured on the backend server.",
      };
    }

    let url = `${baseUrl}${routePath.startsWith("/") ? routePath : `/${routePath}`}`;
    if (query && typeof query === "object") {
      const params = new URLSearchParams();
      for (const [k, v] of Object.entries(query)) {
        if (v !== undefined && v !== null && v !== "") params.set(k, String(v));
      }
      const qs = params.toString();
      if (qs) url += `${url.includes("?") ? "&" : "?"}${qs}`;
    }

    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
      const response = await fetch(url, {
        method,
        headers: this._buildHeaders(body !== null),
        body: body !== null ? JSON.stringify(body) : undefined,
        signal: controller.signal,
      });

      const contentType = response.headers.get("content-type") || "";
      const payload = contentType.includes("application/json")
        ? await response.json().catch(() => ({}))
        : await response.text().catch(() => "");

      if (!response.ok) {
        const msg =
          (typeof payload === "object" && (payload.detail || payload.message || payload.error)) ||
          (typeof payload === "string" && payload.slice(0, 240)) ||
          `Bridge returned HTTP ${response.status}`;
        return {
          ok: false,
          status: response.status,
          code: response.status === 404 ? "BRIDGE_ROUTE_NOT_FOUND" : "BRIDGE_HTTP_ERROR",
          message: redactSecrets(msg),
          data: typeof payload === "object" ? payload : null,
        };
      }

      return { ok: true, status: response.status, data: payload };
    } catch (err) {
      const isTimeout = err?.name === "AbortError";
      return {
        ok: false,
        status: isTimeout ? 504 : 502,
        code: isTimeout ? "BRIDGE_TIMEOUT" : "BRIDGE_UNREACHABLE",
        message: isTimeout
          ? `Universal MT5 Bridge timed out after ${timeoutMs}ms.`
          : "Unable to reach the configured Universal MT5 Bridge. Verify MT5_BRIDGE_URL and terminal status.",
      };
    } finally {
      clearTimeout(timer);
    }
  }

  /**
   * Inspects the real self-hosted Universal MT5 Bridge at MT5_BRIDGE_URL to discover
   * its actual OpenAPI endpoints and health status before dispatching operations.
   */
  async discoverBridgeCapabilities() {
    this._resetOperationsFromContract();
    const { baseUrl } = this.getBridgeConfig();
    if (!baseUrl) {
      this.capabilities.bridgeReachable = false;
      this.capabilities.discoveredAt = new Date().toISOString();
      this.capabilities.discoverySource = "unconfigured";
      this.capabilities.lastError = "MT5_BRIDGE_URL environment variable is not set on the backend server.";
      return this.capabilities;
    }

    const discoveredRoutes = new Map(); // normalizedPath -> Set<METHOD>
    let openApiFound = false;

    if (this.contract.autoDiscoverOpenApi !== false) {
      for (const specPath of this.contract.openApiPaths || ["/openapi.json", "/swagger.json"]) {
        const res = await this._rawFetch(specPath, { method: "GET" });
        if (res.ok && res.data && typeof res.data === "object" && res.data.paths) {
          openApiFound = true;
          for (const [routePath, methodsObj] of Object.entries(res.data.paths)) {
            if (!methodsObj || typeof methodsObj !== "object") continue;
            const mSet = new Set(
              Object.keys(methodsObj)
                .filter((m) => ["get", "post", "put", "patch", "delete"].includes(m.toLowerCase()))
                .map((m) => m.toUpperCase())
            );
            discoveredRoutes.set(routePath, mSet);
          }
          break;
        }
      }
    }

    if (openApiFound) {
      this.capabilities.bridgeReachable = true;
      this.capabilities.discoverySource = "openapi";
      this.capabilities.lastError = null;
      this.capabilities.availableRawRoutes = Array.from(discoveredRoutes.entries()).map(([p, set]) => ({
        path: p,
        methods: Array.from(set),
      }));

      for (const op of REQUIRED_OPERATIONS) {
        const def = this.contract.operations[op] || {};
        const candidates = def.candidatePaths || (def.path ? [def.path] : []);
        const expectedMethod = (def.method || "GET").toUpperCase();
        let matched = null;

        for (const candidate of candidates) {
          const methods = discoveredRoutes.get(candidate);
          if (methods && methods.size > 0) {
            matched = {
              path: candidate,
              method: methods.has(expectedMethod) ? expectedMethod : Array.from(methods)[0],
            };
            break;
          }
        }

        if (matched) {
          this.capabilities.operations[op] = {
            supported: true,
            method: matched.method,
            path: matched.path,
            source: "openapi-discovered",
          };
        } else if (!def.verified) {
          this.capabilities.operations[op] = {
            supported: false,
            method: expectedMethod,
            path: null,
            source: "not-in-bridge-openapi",
          };
        }
      }
    } else {
      // Fallback: check terminal health endpoint only (never invent unverified trade routes)
      const healthCandidates = this.contract.operations.checkTerminalHealth?.candidatePaths || ["/health"];
      let reachable = false;
      let lastErr = "Bridge did not expose /openapi.json and health probe failed.";

      for (const hp of healthCandidates) {
        const probe = await this._rawFetch(hp, { method: "GET" });
        if (probe.ok) {
          reachable = true;
          lastErr = null;
          this.capabilities.operations.checkTerminalHealth = {
            supported: true,
            method: "GET",
            path: hp,
            source: "health-probe",
          };
          break;
        } else {
          lastErr = probe.message;
        }
      }

      this.capabilities.bridgeReachable = reachable;
      this.capabilities.discoverySource = reachable ? "health-only" : "unreachable";
      this.capabilities.lastError = reachable
        ? "Bridge is reachable, but /openapi.json was not exposed. Mark verified routes in mt5-bridge-contract.json to enable trading endpoints."
        : lastErr;
    }

    this.capabilities.discoveredAt = new Date().toISOString();
    return this.capabilities;
  }

  async _invokeOperation(operationName, { pathParams = {}, query = null, body = null } = {}) {
    if (!this.capabilities.discoveredAt) {
      await this.discoverBridgeCapabilities();
    }

    const op = this.capabilities.operations[operationName];
    if (!op || !op.supported || !op.path) {
      return {
        ok: false,
        supported: false,
        status: 501,
        code: "OPERATION_NOT_SUPPORTED",
        operation: operationName,
        message: `Operation '${operationName}' is not verified on the connected Universal MT5 Bridge. Verify your bridge routes in mt5-bridge-contract.json or expose /openapi.json on MT5_BRIDGE_URL.`,
      };
    }

    let resolvedPath = op.path;
    for (const [k, v] of Object.entries(pathParams)) {
      resolvedPath = resolvedPath.replace(`{${k}}`, encodeURIComponent(String(v)));
    }

    const result = await this._rawFetch(resolvedPath, {
      method: op.method,
      query,
      body: op.method === "GET" ? null : body,
    });

    if (!result.ok && result.code === "BRIDGE_ROUTE_NOT_FOUND") {
      return {
        ok: false,
        supported: false,
        status: 501,
        code: "OPERATION_NOT_SUPPORTED",
        operation: operationName,
        message: `Bridge returned 404 for '${operationName}' (${op.method} ${resolvedPath}). Update mt5-bridge-contract.json to match your bridge repository.`,
      };
    }

    return {
      ...result,
      supported: true,
      operation: operationName,
    };
  }

  // --- 13 STANDARDIZED INTERNAL MT5 BRIDGE OPERATIONS ---

  async checkTerminalHealth() {
    return this._invokeOperation("checkTerminalHealth");
  }

  async connect({ login, password, server, brokerName, environment }) {
    return this._invokeOperation("connect", {
      body: {
        login: Number.isFinite(Number(login)) ? Number(login) : String(login),
        password: String(password),
        server: String(server),
        broker: brokerName || "",
        environment: environment || "DEMO",
      },
    });
  }

  async disconnect({ login, server } = {}) {
    return this._invokeOperation("disconnect", {
      body: { login, server },
    });
  }

  async getAccountInfo({ login } = {}) {
    return this._invokeOperation("getAccountInfo", {
      query: login ? { login } : null,
    });
  }

  async getBalanceEquity({ login } = {}) {
    const res = await this._invokeOperation("getBalanceEquity", {
      query: login ? { login } : null,
    });
    if (!res.ok) return res;
    const d = res.data || {};
    return {
      ...res,
      data: {
        balance: Number(d.balance ?? d.account?.balance ?? 0),
        equity: Number(d.equity ?? d.account?.equity ?? d.balance ?? 0),
        freeMargin: Number(d.margin_free ?? d.free_margin ?? d.freeMargin ?? 0),
        margin: Number(d.margin ?? 0),
        dailyPnl: Number(d.daily_pnl ?? d.dailyPnl ?? d.profit ?? 0),
        currency: d.currency || "USD",
      },
    };
  }

  async getMarketPrices({ symbol }) {
    return this._invokeOperation("getMarketPrices", {
      pathParams: { symbol },
      query: { symbol },
    });
  }

  async getAvailableSymbols() {
    return this._invokeOperation("getAvailableSymbols");
  }

  async getOpenPositions({ login, symbol } = {}) {
    return this._invokeOperation("getOpenPositions", {
      query: { login, symbol },
    });
  }

  async placeMarketOrder({ symbol, side, volume, stopLoss, takeProfit, comment, magic }) {
    return this._invokeOperation("placeMarketOrder", {
      body: {
        symbol,
        action: side,
        side,
        type: side,
        volume: Number(volume),
        sl: stopLoss ? Number(stopLoss) : 0,
        tp: takeProfit ? Number(takeProfit) : 0,
        comment: comment || "HOMMIE_SCALPER_MT5",
        magic: magic || 202605,
      },
    });
  }

  async closePosition({ ticket, symbol, volume }) {
    return this._invokeOperation("closePosition", {
      pathParams: { ticket },
      body: {
        ticket,
        position_id: ticket,
        symbol,
        volume: volume ? Number(volume) : undefined,
      },
    });
  }

  async modifyStopLoss({ ticket, symbol, stopLoss, takeProfit }) {
    return this._invokeOperation("modifyStopLoss", {
      pathParams: { ticket },
      body: {
        ticket,
        position_id: ticket,
        symbol,
        sl: Number(stopLoss),
        ...(takeProfit !== undefined ? { tp: Number(takeProfit) } : {}),
      },
    });
  }

  async modifyTakeProfit({ ticket, symbol, takeProfit, stopLoss }) {
    return this._invokeOperation("modifyTakeProfit", {
      pathParams: { ticket },
      body: {
        ticket,
        position_id: ticket,
        symbol,
        tp: Number(takeProfit),
        ...(stopLoss !== undefined ? { sl: Number(stopLoss) } : {}),
      },
    });
  }

  async getTradingHistory({ days = 7, limit = 50 } = {}) {
    return this._invokeOperation("getTradingHistory", {
      query: { days, limit },
    });
  }
}
