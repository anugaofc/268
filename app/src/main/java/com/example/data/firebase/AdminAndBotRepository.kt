package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.model.AdminInvite
import com.example.model.AdminLog
import com.example.model.AdminRecord
import com.example.model.AppSettings
import com.example.model.BotStatus
import com.example.model.DirectionPreference
import com.example.model.ExchangeConnection
import com.example.model.ExchangeType
import com.example.model.MarginMode
import com.example.model.SignalDirection
import com.example.model.TradingBotConfig
import com.example.model.TradingOrder
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VipKey
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Date

class AdminAndBotRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- VIP Key Activation & Management ---

    suspend fun redeemVipKey(rawKey: String): Result<Timestamp> {
        val keyCode = rawKey.trim().uppercase()
        val path = "vip_keys/$keyCode"
        return try {
            val uid = requireUserId()
            require(keyCode.length in 6..64 && keyCode.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "Invalid VIP key format."
            }
            val keySnap = db.collection("vip_keys").document(keyCode).get().await()
            if (!keySnap.exists()) {
                return Result.failure(IllegalArgumentException("VIP activation key not found."))
            }
            val vipKey = keySnap.toObject(VipKey::class.java)
                ?: return Result.failure(IllegalStateException("Malformed VIP key record."))
            if (vipKey.revoked) {
                return Result.failure(IllegalStateException("This VIP key has been revoked."))
            }
            if (vipKey.expired()) {
                return Result.failure(IllegalStateException("This VIP key has expired."))
            }
            if (vipKey.currentActivations >= vipKey.maxActivations) {
                return Result.failure(IllegalStateException("This VIP key has reached its maximum activations."))
            }
            if (uid in vipKey.activatedByUids) {
                return Result.failure(IllegalStateException("You have already redeemed this VIP key."))
            }

            val expiryMillis = System.currentTimeMillis() + vipKey.durationDays * 86_400_000L
            val vipExpiry = Timestamp(Date(expiryMillis))
            val updatedUids = vipKey.activatedByUids + uid

            val batch = db.batch()
            batch.update(
                db.collection("vip_keys").document(keyCode),
                mapOf(
                    "currentActivations" to (vipKey.currentActivations + 1),
                    "activatedByUids" to updatedUids,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "role" to UserRole.VIP.name,
                    "vipActive" to true,
                    "vipExpiry" to vipExpiry,
                    "vipKeyId" to keyCode,
                    "vipRequested" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(vipExpiry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeVipKeys(): Flow<List<VipKey>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("vip_keys").limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VipKey::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(unwrapped, OperationType.LIST, "vip_keys")
                    throw error
                }
        )
    }

    suspend fun generateVipKey(
        durationDays: Int,
        maxActivations: Int,
        validForDays: Int,
        notes: String?,
        actorEmail: String
    ): Result<String> {
        val code = generateRandomKeyCode()
        val path = "vip_keys/$code"
        return try {
            val uid = requireUserId()
            require(durationDays in 1..3650) { "Duration must be 1..3650 days." }
            require(maxActivations in 1..1000) { "Max activations must be 1..1000." }
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + validForDays.coerceIn(1, 3650) * 86_400_000L))

            val payload = mutableMapOf<String, Any?>(
                "keyCode" to code,
                "durationDays" to durationDays,
                "maxActivations" to maxActivations,
                "currentActivations" to 0,
                "revoked" to false,
                "expiresAt" to expiresAt,
                "createdBy" to uid,
                "activatedByUids" to emptyList<String>(),
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(db.collection("vip_keys").document(code), payload)
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "GENERATE_VIP_KEY",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to code,
                    "details" to "Generated VIP key (${durationDays}d, max $maxActivations activations)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setVipKeyRevoked(keyCode: String, revoked: Boolean, actorEmail: String): Result<Unit> {
        val path = "vip_keys/$keyCode"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("vip_keys").document(keyCode),
                mapOf(
                    "revoked" to revoked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to if (revoked) "REVOKE_VIP_KEY" else "RESTORE_VIP_KEY",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to keyCode,
                    "details" to "Set revoked=$revoked",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renewVipKey(keyCode: String, addDays: Int, actorEmail: String): Result<Unit> {
        val path = "vip_keys/$keyCode"
        return try {
            val uid = requireUserId()
            val newExpiry = Timestamp(Date(System.currentTimeMillis() + addDays.coerceIn(1, 3650) * 86_400_000L))
            val batch = db.batch()
            batch.update(
                db.collection("vip_keys").document(keyCode),
                mapOf(
                    "revoked" to false,
                    "expiresAt" to newExpiry,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "RENEW_VIP_KEY",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to keyCode,
                    "details" to "Renewed key for $addDays days",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Admin User Management & Governance ---

    fun observeUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").limit(250)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(unwrapped, OperationType.LIST, "users")
                    throw error
                }
        )
    }

    fun observeAdmins(): Flow<List<AdminRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admins").limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.mainOwner }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(unwrapped, OperationType.LIST, "admins")
                    throw error
                }
        )
    }

    fun observeAdminInvites(): Flow<List<AdminInvite>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admin_invites").limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(unwrapped, OperationType.LIST, "admin_invites")
                    throw error
                }
        )
    }

    fun observeAdminLogs(): Flow<List<AdminLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admin_logs").limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(unwrapped, OperationType.LIST, "admin_logs")
                    throw error
                }
        )
    }

    suspend fun grantOrExtendVipByEmail(
        email: String,
        days: Int,
        actorEmail: String
    ): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        val path = "users"
        return try {
            val uid = requireUserId()
            require(cleanEmail.contains("@")) { "Enter a valid user email." }
            val querySnap = db.collection("users").whereEqualTo("email", cleanEmail).limit(1).get().await()
            val targetDoc = querySnap.documents.firstOrNull()
                ?: return Result.failure(IllegalStateException("No registered user found with email $cleanEmail."))
            val targetUser = targetDoc.toObject(UserProfile::class.java)
                ?: return Result.failure(IllegalStateException("Malformed user document."))
            if (targetUser.parsedRole.isAdminOrAbove) {
                return Result.failure(IllegalStateException("Admins already have full VIP access."))
            }

            val baseTime = maxOf(
                System.currentTimeMillis(),
                targetUser.vipExpiry?.toDate()?.time ?: 0L
            )
            val newExpiry = Timestamp(Date(baseTime + days.coerceIn(1, 3650) * 86_400_000L))

            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetDoc.id),
                mapOf(
                    "role" to UserRole.VIP.name,
                    "vipActive" to true,
                    "vipExpiry" to newExpiry,
                    "vipRequested" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "GRANT_VIP",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to cleanEmail,
                    "details" to "Granted/extended VIP for $days days",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeVipAccess(targetUser: UserProfile, actorEmail: String): Result<Unit> {
        val path = "users/${targetUser.uid}"
        return try {
            val uid = requireUserId()
            if (targetUser.parsedRole.isAdminOrAbove) {
                return Result.failure(IllegalStateException("Cannot revoke VIP on an admin account."))
            }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUser.uid),
                mapOf(
                    "role" to UserRole.FREE.name,
                    "vipActive" to false,
                    "vipExpiry" to FieldValue.delete(),
                    "vipKeyId" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "REVOKE_VIP",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to targetUser.email,
                    "details" to "Revoked VIP access",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addAdminByEmail(email: String, actorEmail: String): Result<String> {
        val cleanEmail = email.trim().lowercase()
        val path = "admins"
        return try {
            val uid = requireUserId()
            require(cleanEmail.contains("@") && cleanEmail.contains(".")) { "Valid email required." }

            val userQuery = db.collection("users").whereEqualTo("email", cleanEmail).limit(1).get().await()
            val targetDoc = userQuery.documents.firstOrNull()
            val batch = db.batch()

            val message: String
            if (targetDoc != null) {
                val targetUser = targetDoc.toObject(UserProfile::class.java)
                val targetUid = targetDoc.id
                batch.set(
                    db.collection("admins").document(targetUid),
                    mapOf(
                        "uid" to targetUid,
                        "email" to cleanEmail,
                        "displayName" to (targetUser?.displayName?.ifBlank { cleanEmail } ?: cleanEmail),
                        "mainOwner" to false,
                        "addedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(targetUid),
                    mapOf(
                        "role" to UserRole.ADMIN.name,
                        "vipActive" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                message = "Promoted $cleanEmail to Administrator."
            } else {
                batch.set(
                    db.collection("admin_invites").document(cleanEmail),
                    mapOf(
                        "email" to cleanEmail,
                        "invitedByUid" to uid,
                        "invitedByEmail" to actorEmail.trim().lowercase(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                message = "Created verified admin invite for $cleanEmail (activates upon Google Sign-In)."
            }

            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "ADD_ADMIN",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to cleanEmail,
                    "details" to message,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdmin(admin: AdminRecord, actorEmail: String): Result<Unit> {
        val path = "admins/${admin.uid}"
        return try {
            val uid = requireUserId()
            check(!admin.mainOwner) { "Cannot remove the active Main Admin. Transfer ownership first." }
            check(admin.uid != uid) { "Cannot remove your own active admin record." }

            val batch = db.batch()
            batch.delete(db.collection("admins").document(admin.uid))
            batch.update(
                db.collection("users").document(admin.uid),
                mapOf(
                    "role" to UserRole.FREE.name,
                    "vipActive" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "REMOVE_ADMIN",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to admin.email,
                    "details" to "Removed administrator privileges",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun transferMainAdminOwnership(
        recipientAdmin: AdminRecord,
        actorEmail: String
    ): Result<Unit> {
        val path = "app_settings/governance"
        return try {
            val uid = requireUserId()
            check(recipientAdmin.uid != uid) { "Recipient is already the current owner." }
            check(!recipientAdmin.mainOwner) { "Recipient is already marked as Main Admin." }

            val batch = db.batch()
            batch.update(
                db.collection("app_settings").document("governance"),
                mapOf(
                    "mainAdminEmail" to recipientAdmin.email.trim().lowercase(),
                    "mainAdminUid" to recipientAdmin.uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("admins").document(recipientAdmin.uid),
                mapOf(
                    "mainOwner" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("admins").document(uid),
                mapOf(
                    "mainOwner" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(recipientAdmin.uid),
                mapOf(
                    "role" to UserRole.MAIN_ADMIN.name,
                    "vipActive" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "role" to UserRole.ADMIN.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "TRANSFER_MAIN_ADMIN",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to recipientAdmin.email,
                    "details" to "Atomic Main Admin ownership transferred from $actorEmail to ${recipientAdmin.email}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppSettings(
        current: AppSettings,
        maintenanceMode: Boolean,
        freeSignalsEnabled: Boolean,
        vipSignalsEnabled: Boolean,
        tradingBotsEnabled: Boolean,
        defaultExchangeTestnet: Boolean,
        announcementBanner: String,
        actorEmail: String
    ): Result<Unit> {
        val path = "app_settings/governance"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "mainAdminEmail" to current.mainAdminEmail,
                "mainAdminUid" to (current.mainAdminUid ?: uid),
                "maintenanceMode" to maintenanceMode,
                "freeSignalsEnabled" to freeSignalsEnabled,
                "vipSignalsEnabled" to vipSignalsEnabled,
                "tradingBotsEnabled" to tradingBotsEnabled,
                "defaultExchangeTestnet" to defaultExchangeTestnet,
                "announcementBanner" to announcementBanner.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(db.collection("app_settings").document("governance"), payload)
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "UPDATE_APP_SETTINGS",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to "governance",
                    "details" to "Updated maintenance=$maintenanceMode, bots=$tradingBotsEnabled, testnet=$defaultExchangeTestnet",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Exchange Connections, Trading Bots & Orders (User-Scoped) ---
    // SECURITY: Never store API secrets on device or in SharedPreferences or plaintext Firestore!

    fun observeExchangeConnections(userId: String): Flow<List<ExchangeConnection>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch." }
        val path = "users/$uid/exchange_connections"
        emitAll(
            db.collection("users").document(uid).collection("exchange_connections")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExchangeConnection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(unwrapped, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun registerExchangeConnection(
        exchange: ExchangeType,
        label: String,
        apiKeyInput: String,
        apiSecretInput: String,
        testnet: Boolean,
        tradeOnlyConfirmed: Boolean,
        noWithdrawalConfirmed: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/exchange_connections"
        return try {
            val activeUid = requireUserId()
            require(label.isNotBlank()) { "Connection label is required." }
            require(apiKeyInput.trim().length >= 8) { "API key looks too short." }
            require(apiSecretInput.trim().length >= 8) { "API secret is required for backend verification." }
            require(tradeOnlyConfirmed && noWithdrawalConfirmed) {
                "Trade-only and no-withdrawal safety confirmations are mandatory."
            }

            // Mask API key before storing metadata; apiSecretInput is intentionally NOT persisted on device or in Firestore.
            val cleanKey = apiKeyInput.trim()
            val masked = "${cleanKey.take(4)}••••${cleanKey.takeLast(4)}"

            val docRef = db.collection("users").document(activeUid)
                .collection("exchange_connections").document()
            docRef.set(
                mapOf(
                    "userId" to activeUid,
                    "exchange" to exchange.name,
                    "label" to label.trim().take(60),
                    "maskedApiKey" to masked,
                    "testnet" to testnet,
                    "tradeOnlyConfirmed" to true,
                    "noWithdrawalConfirmed" to true,
                    "status" to "CONNECTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun disconnectExchange(connectionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/exchange_connections/$connectionId"
        return try {
            val activeUid = requireUserId()
            db.collection("users").document(activeUid)
                .collection("exchange_connections").document(connectionId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeBots(userId: String): Flow<List<TradingBotConfig>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch." }
        val path = "users/$uid/trading_bots"
        emitAll(
            db.collection("users").document(uid).collection("trading_bots")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TradingBotConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(unwrapped, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveTradingBot(
        existingId: String?,
        exchange: ExchangeType,
        pair: String,
        directionPreference: DirectionPreference,
        positionSizeUsdt: Double,
        leverage: Int,
        marginMode: MarginMode,
        tpTargetsCount: Int,
        stopLossPercent: Double,
        enabled: Boolean,
        consentAccepted: Boolean,
        testnetOnly: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/trading_bots"
        return try {
            val activeUid = requireUserId()
            val cleanPair = pair.trim().uppercase().take(30)
            require(cleanPair.length >= 3) { "Valid trading pair required." }
            require(positionSizeUsdt > 0.0 && positionSizeUsdt <= 1_000_000.0) { "Position size out of range." }
            require(leverage in 1..125) { "Leverage must be 1x..125x." }
            require(tpTargetsCount in 1..6) { "TP targets must be 1..6." }
            require(stopLossPercent > 0.0 && stopLossPercent <= 100.0) { "Stop-loss % must be 0..100." }
            if (enabled) require(consentAccepted) { "Explicit user consent is required to arm automated trading." }

            val docRef = if (existingId.isNullOrBlank()) {
                db.collection("users").document(activeUid).collection("trading_bots").document()
            } else {
                db.collection("users").document(activeUid).collection("trading_bots").document(existingId)
            }
            val status = if (enabled) BotStatus.ARMED.name else BotStatus.PAUSED.name
            if (existingId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to activeUid,
                        "exchange" to exchange.name,
                        "pair" to cleanPair,
                        "directionPreference" to directionPreference.name,
                        "positionSizeUsdt" to positionSizeUsdt,
                        "leverage" to leverage,
                        "marginMode" to marginMode.name,
                        "tpTargetsCount" to tpTargetsCount,
                        "stopLossPercent" to stopLossPercent,
                        "enabled" to enabled,
                        "emergencyStopped" to false,
                        "consentAccepted" to consentAccepted,
                        "testnetOnly" to testnetOnly,
                        "status" to status,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "exchange" to exchange.name,
                        "pair" to cleanPair,
                        "directionPreference" to directionPreference.name,
                        "positionSizeUsdt" to positionSizeUsdt,
                        "leverage" to leverage,
                        "marginMode" to marginMode.name,
                        "tpTargetsCount" to tpTargetsCount,
                        "stopLossPercent" to stopLossPercent,
                        "enabled" to enabled,
                        "emergencyStopped" to false,
                        "consentAccepted" to consentAccepted,
                        "testnetOnly" to testnetOnly,
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun emergencyStopAllBots(bots: List<TradingBotConfig>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/trading_bots"
        return try {
            val activeUid = requireUserId()
            val batch = db.batch()
            bots.forEach { bot ->
                batch.update(
                    db.collection("users").document(activeUid).collection("trading_bots").document(bot.id),
                    mapOf(
                        "enabled" to false,
                        "emergencyStopped" to true,
                        "status" to BotStatus.EMERGENCY_STOPPED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeTradingOrders(userId: String): Flow<List<TradingOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch." }
        val path = "users/$uid/trading_orders"
        emitAll(
            db.collection("users").document(uid).collection("trading_orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TradingOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) handleFirestoreError(unwrapped, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun submitTestnetExecutionOrder(
        bot: TradingBotConfig,
        signalId: String?,
        side: SignalDirection,
        entryPrice: Double
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/trading_orders"
        return try {
            val activeUid = requireUserId()
            require(bot.enabled && bot.consentAccepted && !bot.emergencyStopped) {
                "Bot must be armed with explicit user consent."
            }
            require(entryPrice > 0.0) { "Entry price must be positive." }
            val docRef = db.collection("users").document(activeUid).collection("trading_orders").document()
            docRef.set(
                mapOf(
                    "userId" to activeUid,
                    "botId" to bot.id,
                    "signalId" to signalId?.takeIf { it.isNotBlank() },
                    "exchange" to bot.exchange,
                    "pair" to bot.pair,
                    "side" to side.name,
                    "quantityUsdt" to bot.positionSizeUsdt,
                    "leverage" to bot.leverage,
                    "entryPrice" to entryPrice,
                    "status" to "QUEUED_TESTNET",
                    "testnet" to bot.testnetOnly,
                    "note" to "Authorized execution request queued for backend exchange runner",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun generateRandomKeyCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        fun block(len: Int) = (1..len).map { chars[random.nextInt(chars.length)] }.joinToString("")
        return "TRS-VIP-${block(4)}-${block(4)}"
    }
}
