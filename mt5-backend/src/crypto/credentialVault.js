import crypto from "node:crypto";

const ALGO = "aes-256-gcm";
const IV_BYTES = 12;
const KEY_VERSION = 1;

function loadMasterKey() {
  const raw = (process.env.CREDENTIALS_ENCRYPTION_KEY || "").trim();
  if (!/^[0-9a-fA-F]{64}$/.test(raw)) {
    throw new Error(
      "CREDENTIALS_ENCRYPTION_KEY must be set to a 64-character hex string (32 bytes) for AES-256-GCM credential encryption."
    );
  }
  return Buffer.from(raw, "hex");
}

/**
 * Encrypts MT5 broker credentials at rest with AES-256-GCM.
 * Additional Authenticated Data (AAD) binds the ciphertext strictly to (userId, accountId),
 * preventing cross-user or cross-account ciphertext substitution.
 */
export function encryptBrokerSecret({ userId, accountId, login, password, server }) {
  if (!userId || !accountId || !login || !password || !server) {
    throw new Error("Missing required fields for credential encryption.");
  }
  const key = loadMasterKey();
  const iv = crypto.randomBytes(IV_BYTES);
  const aad = Buffer.from(`hommie-mt5:v${KEY_VERSION}:${userId}:${accountId}`, "utf8");

  const cipher = crypto.createCipheriv(ALGO, key, iv);
  cipher.setAAD(aad);

  const plaintext = JSON.stringify({
    login: String(login),
    password: String(password),
    server: String(server),
  });

  const encrypted = Buffer.concat([cipher.update(plaintext, "utf8"), cipher.final()]);
  const authTag = cipher.getAuthTag();

  return {
    userId,
    accountId,
    ciphertext: encrypted.toString("base64"),
    iv: iv.toString("base64"),
    authTag: authTag.toString("base64"),
    keyVersion: KEY_VERSION,
  };
}

/**
 * Decrypts MT5 broker credentials strictly in server memory for bridge execution.
 * Never log or serialize the returned password into HTTP responses.
 */
export function decryptBrokerSecret(vaultRecord, expectedUserId, expectedAccountId) {
  if (!vaultRecord || vaultRecord.userId !== expectedUserId || vaultRecord.accountId !== expectedAccountId) {
    throw new Error("Credential vault ownership verification failed.");
  }
  const key = loadMasterKey();
  const iv = Buffer.from(vaultRecord.iv, "base64");
  const authTag = Buffer.from(vaultRecord.authTag, "base64");
  const ciphertext = Buffer.from(vaultRecord.ciphertext, "base64");
  const version = vaultRecord.keyVersion || KEY_VERSION;
  const aad = Buffer.from(`hommie-mt5:v${version}:${expectedUserId}:${expectedAccountId}`, "utf8");

  const decipher = crypto.createDecipheriv(ALGO, key, iv);
  decipher.setAAD(aad);
  decipher.setAuthTag(authTag);

  const decrypted = Buffer.concat([decipher.update(ciphertext), decipher.final()]).toString("utf8");
  return JSON.parse(decrypted);
}

export function maskAccountNumber(accountNumber) {
  const clean = String(accountNumber || "").trim();
  if (clean.length <= 4) {
    return `••••${clean}`;
  }
  return `••••${clean.slice(-4)}`;
}
