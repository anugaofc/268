package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.MAIN_ADMIN_BOOTSTRAP_EMAIL
import com.example.model.NotificationAudience
import com.example.model.NotificationType
import com.example.model.SignalCategory
import com.example.model.SignalDirection
import com.example.model.SignalStatus
import com.example.model.TradingSignal
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TradeRidersRepository(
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

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        if (uid != userId) throw IllegalStateException("Mismatched user session.")
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAppSettings(): Flow<AppSettings> = flow {
        requireUserId()
        val path = "app_settings/governance"
        emitAll(
            db.collection("app_settings").document("governance")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        AppSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: AppSettings()
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser != null) {
                        handleFirestoreError(unwrapped, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileAndGovernance(
        uid: String,
        email: String,
        displayName: String,
        photoUrl: String?
    ): Result<Unit> {
        val userPath = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Session mismatch." }

            val cleanEmail = email.ifBlank { auth.currentUser?.email.orEmpty() }.trim().lowercase()
            require(cleanEmail.length in 3..128 && cleanEmail.contains("@")) {
                "Verified account email is missing from authentication token."
            }
            val safeName = displayName.ifBlank { auth.currentUser?.displayName.orEmpty() }
                .trim().ifBlank { cleanEmail.substringBefore("@") }.ifBlank { "Trader" }.take(80)
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()

            if (!userSnap.exists()) {
                val createPayload = mapOf(
                    "uid" to uid,
                    "email" to cleanEmail,
                    "displayName" to safeName,
                    "photoUrl" to photoUrl?.take(500),
                    "role" to UserRole.FREE.name,
                    "vipActive" to false,
                    "vipRequested" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(createPayload).await()
            }

            // Bootstrap governance & Main Admin if this verified user is the Main Admin
            val govRef = db.collection("app_settings").document("governance")
            val govSnap = try {
                govRef.get().await()
            } catch (_: Exception) {
                null
            }

            val isBootstrapOwner = cleanEmail == MAIN_ADMIN_BOOTSTRAP_EMAIL &&
                auth.currentUser?.isEmailVerified == true

            if (govSnap != null && !govSnap.exists() && isBootstrapOwner) {
                val govPayload = mapOf(
                    "mainAdminEmail" to MAIN_ADMIN_BOOTSTRAP_EMAIL,
                    "mainAdminUid" to uid,
                    "maintenanceMode" to false,
                    "freeSignalsEnabled" to true,
                    "vipSignalsEnabled" to true,
                    "tradingBotsEnabled" to true,
                    "defaultExchangeTestnet" to true,
                    "announcementBanner" to "Trade Riders Signals — Live Institutional Desk Active",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                govRef.set(govPayload).await()
            }

            val adminRef = db.collection("admins").document(uid)
            val adminSnap = try {
                adminRef.get().await()
            } catch (_: Exception) {
                null
            }

            val effectiveGovEmail = govSnap?.getString("mainAdminEmail") ?: MAIN_ADMIN_BOOTSTRAP_EMAIL
            val effectiveGovUid = govSnap?.getString("mainAdminUid")
            val isCurrentMainAdmin = (effectiveGovUid == uid) ||
                (effectiveGovUid == null && cleanEmail == effectiveGovEmail && auth.currentUser?.isEmailVerified == true)

            if (isCurrentMainAdmin && adminSnap != null && !adminSnap.exists()) {
                adminRef.set(
                    mapOf(
                        "uid" to uid,
                        "email" to cleanEmail,
                        "displayName" to safeName,
                        "mainOwner" to true,
                        "addedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Check if user has a pending admin invite by email
            val canQueryInvite = !cleanEmail.contains("/") && !cleanEmail.contains(" ")
            val inviteRef = if (canQueryInvite) db.collection("admin_invites").document(cleanEmail) else null
            val inviteSnap = try {
                inviteRef?.get()?.await()
            } catch (_: Exception) {
                null
            }
            if (inviteRef != null && inviteSnap != null && inviteSnap.exists() && adminSnap != null && !adminSnap.exists()) {
                val batch = db.batch()
                batch.set(
                    adminRef,
                    mapOf(
                        "uid" to uid,
                        "email" to cleanEmail,
                        "displayName" to safeName,
                        "mainOwner" to false,
                        "addedBy" to (inviteSnap.getString("invitedByUid") ?: "main_admin"),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.delete(inviteRef)
                batch.commit().await()
            }

            // Sync user's role field to MAIN_ADMIN or ADMIN if verified in admins/{uid}
            val latestAdminSnap = try {
                adminRef.get().await()
            } catch (_: Exception) {
                null
            }
            val latestUserSnap = userRef.get().await()
            val currentRole = latestUserSnap.getString("role") ?: UserRole.FREE.name
            if (isCurrentMainAdmin && currentRole != UserRole.MAIN_ADMIN.name) {
                userRef.update(
                    mapOf(
                        "role" to UserRole.MAIN_ADMIN.name,
                        "vipActive" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (latestAdminSnap != null && latestAdminSnap.exists() &&
                !isCurrentMainAdmin && currentRole != UserRole.ADMIN.name
            ) {
                userRef.update(
                    mapOf(
                        "role" to UserRole.ADMIN.name,
                        "vipActive" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun requestVipAccess(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session mismatch." }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "vipRequested" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session mismatch." }
            db.collection("users").document(uid).delete().await()
            auth.currentUser?.delete()?.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeSignals(hasVipAccess: Boolean): Flow<List<TradingSignal>> = flow {
        val uid = requireUserId()
        val path = "signals"
        val query: Query = if (hasVipAccess) {
            db.collection("signals").limit(100)
        } else {
            db.collection("signals").whereEqualTo("category", SignalCategory.FREE.name).limit(100)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TradingSignal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createSignal(
        coin: String,
        pair: String,
        direction: SignalDirection,
        entryPrice: Double,
        tps: List<Double?>,
        sl: Double?,
        margin: String?,
        leverage: Int?,
        notes: String?,
        category: SignalCategory,
        creatorEmail: String
    ): Result<String> {
        val path = "signals"
        return try {
            val uid = requireUserId()
            val cleanCoin = coin.trim().uppercase().take(20)
            val cleanPair = pair.trim().uppercase().take(30)
            require(cleanCoin.isNotEmpty() && cleanPair.length >= 3) { "Coin and trading pair are required." }
            require(entryPrice > 0.0) { "Entry price must be greater than 0." }

            val docRef = db.collection("signals").document()
            val payload = mutableMapOf<String, Any?>(
                "coin" to cleanCoin,
                "pair" to cleanPair,
                "direction" to direction.name,
                "entryPrice" to entryPrice,
                "tp1" to tps.getOrNull(0)?.takeIf { it > 0 },
                "tp2" to tps.getOrNull(1)?.takeIf { it > 0 },
                "tp3" to tps.getOrNull(2)?.takeIf { it > 0 },
                "tp4" to tps.getOrNull(3)?.takeIf { it > 0 },
                "tp5" to tps.getOrNull(4)?.takeIf { it > 0 },
                "tp6" to tps.getOrNull(5)?.takeIf { it > 0 },
                "tp1Hit" to false,
                "tp2Hit" to false,
                "tp3Hit" to false,
                "tp4Hit" to false,
                "tp5Hit" to false,
                "tp6Hit" to false,
                "sl" to sl?.takeIf { it > 0 },
                "margin" to margin?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
                "leverage" to leverage?.takeIf { it in 1..125 },
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
                "category" to category.name,
                "status" to SignalStatus.ACTIVE.name,
                "creatorId" to uid,
                "creatorEmail" to creatorEmail.trim().lowercase(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(docRef, payload)

            val notifRef = db.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "title" to "New ${category.name} Signal: $cleanPair ${direction.name}",
                    "body" to "Entry: $entryPrice${if (sl != null) " • SL: $sl" else ""}",
                    "targetAudience" to if (category == SignalCategory.VIP) NotificationAudience.VIP.name else NotificationAudience.ALL.name,
                    "type" to NotificationType.SIGNAL_NEW.name,
                    "signalId" to docRef.id,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            val logRef = db.collection("admin_logs").document()
            batch.set(
                logRef,
                mapOf(
                    "action" to "CREATE_SIGNAL",
                    "actorUid" to uid,
                    "actorEmail" to creatorEmail.trim().lowercase(),
                    "target" to "${docRef.id} ($cleanPair)",
                    "details" to "Created ${category.name} ${direction.name} signal at $entryPrice",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSignal(
        signal: TradingSignal,
        coin: String,
        pair: String,
        direction: SignalDirection,
        entryPrice: Double,
        tps: List<Double?>,
        tpHits: List<Boolean>,
        sl: Double?,
        margin: String?,
        leverage: Int?,
        notes: String?,
        category: SignalCategory,
        status: SignalStatus,
        actorEmail: String
    ): Result<Unit> {
        val path = "signals/${signal.id}"
        return try {
            val uid = requireUserId()
            require(signal.id.isNotBlank()) { "Signal ID missing." }
            require(entryPrice > 0.0) { "Entry price must be greater than 0." }

            val updates = mutableMapOf<String, Any?>(
                "coin" to coin.trim().uppercase().take(20),
                "pair" to pair.trim().uppercase().take(30),
                "direction" to direction.name,
                "entryPrice" to entryPrice,
                "tp1" to (tps.getOrNull(0)?.takeIf { it > 0 } ?: FieldValue.delete()),
                "tp2" to (tps.getOrNull(1)?.takeIf { it > 0 } ?: FieldValue.delete()),
                "tp3" to (tps.getOrNull(2)?.takeIf { it > 0 } ?: FieldValue.delete()),
                "tp4" to (tps.getOrNull(3)?.takeIf { it > 0 } ?: FieldValue.delete()),
                "tp5" to (tps.getOrNull(4)?.takeIf { it > 0 } ?: FieldValue.delete()),
                "tp6" to (tps.getOrNull(5)?.takeIf { it > 0 } ?: FieldValue.delete()),
                "tp1Hit" to (tpHits.getOrNull(0) ?: false),
                "tp2Hit" to (tpHits.getOrNull(1) ?: false),
                "tp3Hit" to (tpHits.getOrNull(2) ?: false),
                "tp4Hit" to (tpHits.getOrNull(3) ?: false),
                "tp5Hit" to (tpHits.getOrNull(4) ?: false),
                "tp6Hit" to (tpHits.getOrNull(5) ?: false),
                "sl" to (sl?.takeIf { it > 0 } ?: FieldValue.delete()),
                "margin" to (margin?.trim()?.takeIf { it.isNotEmpty() }?.take(60) ?: FieldValue.delete()),
                "leverage" to (leverage?.takeIf { it in 1..125 } ?: FieldValue.delete()),
                "notes" to (notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000) ?: FieldValue.delete()),
                "category" to category.name,
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.update(db.collection("signals").document(signal.id), updates)

            val notifRef = db.collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "title" to "Signal Updated: ${pair.trim().uppercase()} (${status.name})",
                    "body" to "${category.name} ${direction.name} • Entry $entryPrice",
                    "targetAudience" to if (category == SignalCategory.VIP) NotificationAudience.VIP.name else NotificationAudience.ALL.name,
                    "type" to NotificationType.SIGNAL_UPDATE.name,
                    "signalId" to signal.id,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val logRef = db.collection("admin_logs").document()
            batch.set(
                logRef,
                mapOf(
                    "action" to "UPDATE_SIGNAL",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to "${signal.id} (${pair.trim().uppercase()})",
                    "details" to "Updated signal status=${status.name}, category=${category.name}",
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

    suspend fun toggleTpHit(
        signal: TradingSignal,
        tpIndex: Int,
        achieved: Boolean,
        actorEmail: String
    ): Result<Unit> {
        val path = "signals/${signal.id}"
        return try {
            val uid = requireUserId()
            require(tpIndex in 1..6) { "Invalid TP index." }
            val fieldName = "tp${tpIndex}Hit"
            val batch = db.batch()
            batch.update(
                db.collection("signals").document(signal.id),
                mapOf(
                    fieldName to achieved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (achieved) {
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "title" to "TP $tpIndex Achieved: ${signal.pair}",
                        "body" to "${signal.direction} signal reached Target $tpIndex!",
                        "targetAudience" to if (signal.parsedCategory == SignalCategory.VIP) NotificationAudience.VIP.name else NotificationAudience.ALL.name,
                        "type" to NotificationType.TP_HIT.name,
                        "signalId" to signal.id,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "MARK_TP_$tpIndex",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to "${signal.id} (${signal.pair})",
                    "details" to "Marked TP$tpIndex achieved=$achieved",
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

    suspend fun updateSignalStatus(
        signal: TradingSignal,
        newStatus: SignalStatus,
        actorEmail: String
    ): Result<Unit> {
        val path = "signals/${signal.id}"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("signals").document(signal.id),
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "title" to "Signal ${newStatus.name}: ${signal.pair}",
                    "body" to "${signal.category} ${signal.direction} signal status changed to ${newStatus.name}.",
                    "targetAudience" to if (signal.parsedCategory == SignalCategory.VIP) NotificationAudience.VIP.name else NotificationAudience.ALL.name,
                    "type" to NotificationType.SIGNAL_CLOSED.name,
                    "signalId" to signal.id,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "UPDATE_SIGNAL_STATUS",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to "${signal.id} (${signal.pair})",
                    "details" to "Changed status to ${newStatus.name}",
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

    suspend fun deleteSignal(signalId: String, pairLabel: String, actorEmail: String): Result<Unit> {
        val path = "signals/$signalId"
        return try {
            val uid = requireUserId()
            require(signalId.isNotBlank()) { "Signal ID cannot be blank." }
            val batch = db.batch()
            batch.delete(db.collection("signals").document(signalId))
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "DELETE_SIGNAL",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to "$signalId ($pairLabel)",
                    "details" to "Deleted signal permanently",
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

    fun observeNotifications(role: UserRole, hasVipAccess: Boolean): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        val path = "notifications"
        val query: Query = when {
            role.isAdminOrAbove -> db.collection("notifications").limit(100)
            hasVipAccess -> db.collection("notifications")
                .whereIn("targetAudience", listOf(NotificationAudience.ALL.name, NotificationAudience.VIP.name))
                .limit(100)
            else -> db.collection("notifications")
                .whereIn("targetAudience", listOf(NotificationAudience.ALL.name, NotificationAudience.FREE.name))
                .limit(100)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun broadcastAnnouncement(
        title: String,
        body: String,
        audience: NotificationAudience,
        actorEmail: String
    ): Result<Unit> {
        val path = "notifications"
        return try {
            val uid = requireUserId()
            require(title.isNotBlank() && body.isNotBlank()) { "Title and message are required." }
            val batch = db.batch()
            val ref = db.collection("notifications").document()
            batch.set(
                ref,
                mapOf(
                    "title" to title.trim().take(120),
                    "body" to body.trim().take(500),
                    "targetAudience" to audience.name,
                    "type" to NotificationType.ANNOUNCEMENT.name,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admin_logs").document(),
                mapOf(
                    "action" to "BROADCAST_NOTIFICATION",
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().lowercase(),
                    "target" to audience.name,
                    "details" to title.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
