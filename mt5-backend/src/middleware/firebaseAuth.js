import { getAuth } from "firebase-admin/auth";

/**
 * Verifies the Firebase Auth ID Token on every MT5 backend request.
 * Ensures only authenticated Google Sign-In users can access their own MT5 accounts.
 */
export async function requireFirebaseAuth(req, res, next) {
  try {
    const authHeader = req.headers.authorization || "";
    if (!authHeader.startsWith("Bearer ")) {
      return res.status(401).json({
        ok: false,
        code: "UNAUTHENTICATED",
        message: "Missing Firebase ID token. Sign in with Google first.",
      });
    }

    const idToken = authHeader.slice("Bearer ".length).trim();
    if (!idToken) {
      return res.status(401).json({
        ok: false,
        code: "UNAUTHENTICATED",
        message: "Empty Firebase ID token.",
      });
    }

    const decoded = await getAuth().verifyIdToken(idToken, true);
    req.user = {
      uid: decoded.uid,
      email: decoded.email || "",
      name: decoded.name || "",
    };
    return next();
  } catch (err) {
    return res.status(401).json({
      ok: false,
      code: "INVALID_TOKEN",
      message: "Invalid or expired Firebase session. Please sign in again.",
    });
  }
}
