# HOMMIE_SCALPER / AXUUSD_SCALPER — Secure MT5 Bridge Backend

This standalone Node.js backend service isolates all **Universal MT5 Bridge** credentials, API keys, and broker trading passwords away from the Web browser and Android APK.

## Security Guarantees
- **Zero Frontend Secrets:** `MT5_BRIDGE_URL`, `MT5_BRIDGE_API_KEY`, and `CREDENTIALS_ENCRYPTION_KEY` live strictly in backend server environment variables.
- **Firebase Auth Ownership:** Every `/api/mt5/*` route requires a verified Firebase ID Token (`Authorization: Bearer <idToken>`) and enforces strict per-user `uid` ownership.
- **Encrypted Credential Vault:** MT5 broker passwords are encrypted at rest with **AES-256-GCM** using Additional Authenticated Data bound to `(uid, accountId)` and stored in `/mt5_credential_vault`, which `firestore.rules` permanently denies to all client SDKs.
- **Zero Invented Endpoints / Zero Simulated Trading:** On startup (and via `GET /api/mt5/bridge/capabilities?refresh=1`), `MT5BridgeAdapter` inspects your self-hosted Universal MT5 Bridge's `/openapi.json` and `/health` routes. Any unsupported operation returns `OPERATION_NOT_SUPPORTED` instead of fake balances, prices, or executions.

## Quick Local Run
```bash
cd mt5-backend
cp .env.example .env
# Fill MT5_BRIDGE_URL, MT5_BRIDGE_API_KEY, and generate a 32-byte hex key:
# node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"
npm install
npm start
```

## Deploy to Google Cloud Run (Recommended)
```bash
cd mt5-backend
gcloud run deploy hommie-mt5-backend \
  --source . \
  --region europe-west2 \
  --allow-unauthenticated \
  --set-env-vars "FIREBASE_PROJECT_ID=gen-lang-client-0081603647,FIRESTORE_DATABASE_ID=ai-studio-android-axuusdsc-c3221d53-0bbe-494f-b442-67553041c242,MT5_BRIDGE_URL=https://YOUR_BRIDGE_URL,MT5_BRIDGE_AUTH_HEADER=X-API-Key,ALLOWED_ORIGINS=https://hommiebrian23-ctrl.github.io" \
  --set-secrets "MT5_BRIDGE_API_KEY=MT5_BRIDGE_API_KEY:latest,CREDENTIALS_ENCRYPTION_KEY=CREDENTIALS_ENCRYPTION_KEY:latest"
```
> Note: `--allow-unauthenticated` on Cloud Run only allows HTTPS traffic to reach Express; every `/api/mt5/*` endpoint enforces Firebase ID token authentication via `requireFirebaseAuth`.

## Mapping Your Universal MT5 Bridge Routes
1. If your self-hosted Universal MT5 Bridge is built with FastAPI/OpenAPI, `MT5BridgeAdapter` automatically discovers matching routes from `/openapi.json`.
2. If your bridge uses custom route paths without `/openapi.json`, edit `mt5-bridge-contract.json`, set the exact `method` and `path` for each supported operation, and set `"verified": true`.
3. Copy your deployed HTTPS backend URL (e.g. `https://hommie-mt5-backend-xxxx.run.app`) into the **MT5 Backend Proxy URL** field inside the AXUUSD_SCALPER app (no API keys are ever entered in the app).
