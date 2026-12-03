package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val VALID_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

class TradingFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun sanitizeDocId(raw: String, fallbackPrefix: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return if (VALID_DOC_ID_REGEX.matches(cleaned)) cleaned else "${fallbackPrefix}_${System.currentTimeMillis()}"
    }

    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMt5Accounts(userId: String): Flow<List<Mt5AccountMetadata>> = flow {
        val path = "users/$userId/mt5_accounts"
        emitAll(
            db.collection("users").document(userId).collection("mt5_accounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Mt5AccountMetadata::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRiskSettings(userId: String): Flow<List<AccountRiskSettings>> = flow {
        val path = "users/$userId/risk_settings"
        emitAll(
            db.collection("users").document(userId).collection("risk_settings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AccountRiskSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTestRuns(userId: String): Flow<List<VerificationRun>> = flow {
        val path = "users/$userId/test_runs"
        emitAll(
            db.collection("users").document(userId).collection("test_runs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VerificationRun::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String?,
        email: String?,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val profile = UserProfileDoc(
                    userId = uid,
                    displayName = displayName,
                    email = email,
                    activeProvider = "DERIV",
                )
                ref.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        activeProvider: String? = null,
        activeMt5AccountId: String? = null,
        mt5BackendUrl: String? = null,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (activeProvider != null && (activeProvider == "DERIV" || activeProvider == "TICKERALL" || activeProvider == "MT5")) {
                updates["activeProvider"] = if (activeProvider == "MT5") "TICKERALL" else activeProvider
            }
            if (activeMt5AccountId != null) {
                updates["activeMt5AccountId"] = activeMt5AccountId.take(128)
            }
            if (mt5BackendUrl != null) {
                updates["mt5BackendUrl"] = mt5BackendUrl.trim().take(300)
            }
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(updates).await()
            } else {
                val profile = UserProfileDoc(
                    userId = uid,
                    displayName = auth.currentUser?.displayName,
                    email = auth.currentUser?.email,
                    activeProvider = if (activeProvider == "TICKERALL" || activeProvider == "MT5") "TICKERALL" else "DERIV",
                    activeMt5AccountId = activeMt5AccountId?.takeIf { it.isNotBlank() },
                    mt5BackendUrl = mt5BackendUrl?.takeIf { it.isNotBlank() },
                )
                ref.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertRiskSettings(settings: AccountRiskSettings): Result<Unit> {
        val safeKey = sanitizeDocId(settings.accountKey, "risk")
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/risk_settings/$safeKey"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("risk_settings").document(safeKey)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(settings.toUpdateMap()).await()
            } else {
                ref.set(settings.toCreateMap(uid, safeKey)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordVerificationRun(run: VerificationRun): Result<Unit> {
        val runId = sanitizeDocId("run_${System.currentTimeMillis()}", "run")
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/test_runs/$runId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("test_runs").document(runId)
            path = ref.path
            ref.set(run.toCreateMap(uid)).await()

            // Also mark testModePassed on the referenced MT5 account metadata if all MT5 tests passed
            if (run.allPassed && VALID_DOC_ID_REGEX.matches(run.accountKey)) {
                val accRef = db.collection("users").document(uid).collection("mt5_accounts").document(run.accountKey)
                val accSnap = accRef.get().await()
                if (accSnap.exists()) {
                    accRef.update(
                        mapOf(
                            "testModePassed" to true,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMt5AccountMetadata(accountId: String): Result<Unit> {
        val safeId = sanitizeDocId(accountId, "mt5")
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mt5_accounts/$safeId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("mt5_accounts").document(safeId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
