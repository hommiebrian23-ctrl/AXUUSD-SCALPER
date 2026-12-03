# HOMMIE_SCALPER — TickerAll Universal MT5 Secure Backend

This server-side Node.js service powers **Option 2: TickerAll — Universal MT5** for HOMMIE_SCALPER across Android and Web (GitHub Pages).

## Security Architecture
- **`TICKERALL_API_KEY` stays strictly server-side** (Google Cloud Run Secret Manager or Firebase Functions Secrets). It is **never** sent to the browser, GitHub Pages, local storage, or the Android APK.
- **Per-user Firebase Auth isolation:** Every `/api/tickerall/*` call verifies a Firebase Auth ID token (`Authorization: Bearer <firebaseIdToken>`) and enforces strict ownership on `users/{uid}/mt5_accounts/{accountId}`.
- **Encrypted broker credentials at rest:** MT5 trading passwords are encrypted with AES-256-GCM using `CREDENTIALS_ENCRYPTION_KEY` (bound via AAD to `uid:accountId`) inside the server-only `mt5_credential_vault` collection (`allow read, write: if false;` in `firestore.rules`).
- **One TickerAll API key, multiple broker accounts:** Supports JustMarkets, Exness, XM, Valetax, IC Markets, and any compatible MT5 broker under one `TICKERALL_API_KEY`, storing each account's unique TickerAll `accountId` returned by `POST /v1/sessions` (`terminalType: "MOBILE"`).
- **Duplicate order protection:** Every state-changing TickerAll call (`POST`, `PATCH`, `DELETE`) attaches a unique `Idempotency-Key` header.

## Official TickerAll Endpoints Used (`https://api.tickerall.com`)
| Action | Official TickerAll Endpoint |
| --- | --- |
| Connect MT5 session (`terminalType: "MOBILE"`) | `POST /v1/sessions` |
| Disconnect session | `DELETE /v1/sessions/{accountId}` |
| Remove account | `DELETE /v1/accounts/{accountId}` |
| List pool accounts / health check | `GET /v1/accounts` |
| Account info, balance, equity, free margin | `GET /v1/accounts/{accountId}` |
| Open positions | `GET /v1/accounts/{accountId}/positions` |
| Available symbols & lot/stop specs | `GET /v1/accounts/{accountId}/symbols` & `/symbol-specs` |
| Live Bid / Ask quote | `GET /v1/accounts/{accountId}/symbols/{symbol}/quote` |
| Place Market order (`Idempotency-Key`) | `POST /v1/accounts/{accountId}/orders` |
| Close position (full / partial) | `DELETE /v1/accounts/{accountId}/positions/{ticket}` |
| Modify Stop Loss / Take Profit | `PATCH /v1/accounts/{accountId}/positions/{ticket}` |
| Trading & deal history | `GET /v1/accounts/{accountId}/history` & `/deals-history` |
| Live real-time stream (server-relayed SSE) | `wss://api.tickerall.com/v1/stream` |

## Deploy to Google Cloud Run (Recommended)

1. Generate a 32-byte AES-256 encryption key:
   ```bash
   node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"
   ```

2. Store secrets in Google Secret Manager (never commit `.env` to Git):
   ```bash
   printf '%s' 'YOUR_TICKERALL_API_KEY' | gcloud secrets create TICKERALL_API_KEY --data-file=-
   printf '%s' 'YOUR_64_HEX_AES_KEY'   | gcloud secrets create CREDENTIALS_ENCRYPTION_KEY --data-file=-
   ```

3. Deploy to Cloud Run from the `mt5-backend/` folder:
   ```bash
   gcloud run deploy hommie-tickerall-backend \
     --source . \
     --region europe-west2 \
     --allow-unauthenticated \
     --set-secrets="TICKERALL_API_KEY=TICKERALL_API_KEY:latest,CREDENTIALS_ENCRYPTION_KEY=CREDENTIALS_ENCRYPTION_KEY:latest" \
     --set-env-vars="FIREBASE_PROJECT_ID=gen-lang-client-0081603647,FIRESTORE_DATABASE_ID=ai-studio-android-axuusdsc-c3221d53-0bbe-494f-b442-67553041c242,ALLOWED_ORIGINS=https://hommiebrian23-ctrl.github.io"
   ```

4. Copy the deployed HTTPS Cloud Run URL (e.g. `https://hommie-tickerall-backend-xxxx.run.app`) and paste it into **Option 2: TickerAll Universal MT5 → Secure Backend URL** inside the app.
