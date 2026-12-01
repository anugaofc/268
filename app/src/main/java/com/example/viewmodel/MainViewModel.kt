package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AdminAndBotRepository
import com.example.data.firebase.TradeRidersRepository
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.remote.MarketDataRepository
import com.example.model.AdminInvite
import com.example.model.AdminLog
import com.example.model.AdminRecord
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.DirectionPreference
import com.example.model.ExchangeConnection
import com.example.model.ExchangeType
import com.example.model.MarginMode
import com.example.model.MarketTicker
import com.example.model.NotificationAudience
import com.example.model.SignalCategory
import com.example.model.SignalDirection
import com.example.model.SignalStatus
import com.example.model.TradingBotConfig
import com.example.model.TradingOrder
import com.example.model.TradingSignal
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VipKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminDashboardStats(
    val totalUsers: Int = 0,
    val freeUsers: Int = 0,
    val vipUsers: Int = 0,
    val totalAdmins: Int = 0,
    val activeSignals: Int = 0,
    val completedSignals: Int = 0,
    val activeFreeSignals: Int = 0,
    val activeVipSignals: Int = 0,
    val totalVipKeys: Int = 0,
    val expiredVipKeys: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val coreRepo: TradeRidersRepository,
    private val adminBotRepo: AdminAndBotRepository,
    private val marketRepo: MarketDataRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String,
    val currentUserPhotoUrl: String?
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    private val _reduceAnimations = MutableStateFlow(false)
    val reduceAnimations: StateFlow<Boolean> = _reduceAnimations.asStateFlow()

    private val _liveAutoRefresh = MutableStateFlow(true)
    val liveAutoRefresh: StateFlow<Boolean> = _liveAutoRefresh.asStateFlow()

    private val _marketState = MutableStateFlow<UiState<Map<String, MarketTicker>>>(UiState.Loading)
    val marketState: StateFlow<UiState<Map<String, MarketTicker>>> = _marketState.asStateFlow()

    private val _lastMarketSyncMs = MutableStateFlow<Long?>(null)
    val lastMarketSyncMs: StateFlow<Long?> = _lastMarketSyncMs.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        coreRepo.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing user profile", root)
                emit(UiState.Error(root.message ?: "Failed to load user profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val appSettings: StateFlow<AppSettings> =
        coreRepo.observeAppSettings()
            .catch { error ->
                unwrapFirestoreError(error)
                emit(AppSettings())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    private val roleAccessFlow = userProfileState
        .map { state ->
            val profile = (state as? UiState.Success)?.data
            Pair(profile?.parsedRole ?: UserRole.FREE, profile?.hasActiveVip() == true)
        }
        .distinctUntilChanged()

    val signalsState: StateFlow<UiState<List<TradingSignal>>> =
        roleAccessFlow
            .flatMapLatest { (_, hasVip) ->
                coreRepo.observeSignals(hasVip)
                    .map<List<TradingSignal>, UiState<List<TradingSignal>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapFirestoreError(error)
                        emit(UiState.Error(root.message ?: "Failed to observe signals"))
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        roleAccessFlow
            .flatMapLatest { (role, hasVip) ->
                coreRepo.observeNotifications(role, hasVip)
                    .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapFirestoreError(error)
                        emit(UiState.Error(root.message ?: "Failed to load notifications"))
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val exchangeConnections: StateFlow<List<ExchangeConnection>> =
        adminBotRepo.observeExchangeConnections(currentUserId)
            .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tradingBots: StateFlow<List<TradingBotConfig>> =
        adminBotRepo.observeBots(currentUserId)
            .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tradingOrders: StateFlow<List<TradingOrder>> =
        adminBotRepo.observeTradingOrders(currentUserId)
            .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminUsers: StateFlow<List<UserProfile>> =
        roleAccessFlow
            .flatMapLatest { (role, _) ->
                if (role.isAdminOrAbove) {
                    adminBotRepo.observeUsers().catch { err -> unwrapFirestoreError(err); emit(emptyList()) }
                } else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminRecords: StateFlow<List<AdminRecord>> =
        roleAccessFlow
            .flatMapLatest { (role, _) ->
                if (role.isAdminOrAbove) {
                    adminBotRepo.observeAdmins().catch { err -> unwrapFirestoreError(err); emit(emptyList()) }
                } else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminInvites: StateFlow<List<AdminInvite>> =
        roleAccessFlow
            .flatMapLatest { (role, _) ->
                if (role.isAdminOrAbove) {
                    adminBotRepo.observeAdminInvites().catch { err -> unwrapFirestoreError(err); emit(emptyList()) }
                } else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val vipKeys: StateFlow<List<VipKey>> =
        roleAccessFlow
            .flatMapLatest { (role, _) ->
                if (role.isAdminOrAbove) {
                    adminBotRepo.observeVipKeys().catch { err -> unwrapFirestoreError(err); emit(emptyList()) }
                } else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminLogs: StateFlow<List<AdminLog>> =
        roleAccessFlow
            .flatMapLatest { (role, _) ->
                if (role.isAdminOrAbove) {
                    adminBotRepo.observeAdminLogs().catch { err -> unwrapFirestoreError(err); emit(emptyList()) }
                } else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminStats: StateFlow<AdminDashboardStats> =
        combine(adminUsers, adminRecords, signalsState, vipKeys) { users, admins, sigState, keys ->
            val signals = (sigState as? UiState.Success)?.data.orEmpty()
            AdminDashboardStats(
                totalUsers = users.size,
                freeUsers = users.count { it.parsedRole == UserRole.FREE && !it.hasActiveVip() },
                vipUsers = users.count { it.parsedRole == UserRole.VIP || it.hasActiveVip() },
                totalAdmins = admins.size,
                activeSignals = signals.count { it.parsedStatus == SignalStatus.ACTIVE },
                completedSignals = signals.count { it.parsedStatus == SignalStatus.COMPLETED },
                activeFreeSignals = signals.count {
                    it.parsedStatus == SignalStatus.ACTIVE && it.parsedCategory == SignalCategory.FREE
                },
                activeVipSignals = signals.count {
                    it.parsedStatus == SignalStatus.ACTIVE && it.parsedCategory == SignalCategory.VIP
                },
                totalVipKeys = keys.size,
                expiredVipKeys = keys.count { it.expired() || it.revoked }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminDashboardStats())

    init {
        viewModelScope.launch {
            coreRepo.ensureUserProfileAndGovernance(
                uid = currentUserId,
                email = currentUserEmail,
                displayName = currentUserName,
                photoUrl = currentUserPhotoUrl
            ).onFailure {
                _feedbackMessage.value = it.message ?: "Account initialization failed."
            }
        }
        startLiveMarketPolling()
    }

    private fun startLiveMarketPolling() {
        viewModelScope.launch {
            flow {
                while (true) {
                    emit(Unit)
                    delay(10_000L)
                }
            }.collect {
                if (_liveAutoRefresh.value) {
                    refreshLiveMarkets(silent = _marketState.value is UiState.Success)
                }
            }
        }
    }

    fun refreshLiveMarkets(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _marketState.value = UiState.Loading
            }
            val signalPairs = (signalsState.value as? UiState.Success)?.data
                ?.map { it.pair }
                ?.toSet()
                .orEmpty()
            marketRepo.fetchLiveTickers(signalPairs)
                .onSuccess { map ->
                    _marketState.value = UiState.Success(map)
                    _lastMarketSyncMs.value = System.currentTimeMillis()
                }
                .onFailure { err ->
                    if (_marketState.value !is UiState.Success) {
                        _marketState.value = UiState.Error(
                            err.localizedMessage ?: "Unable to connect to Binance/Bybit public market API."
                        )
                    }
                }
        }
    }

    fun clearFeedback() { _feedbackMessage.value = null }
    fun showMessage(message: String) { _feedbackMessage.value = message }
    fun setReduceAnimations(reduce: Boolean) { _reduceAnimations.value = reduce }
    fun setLiveAutoRefresh(enabled: Boolean) { _liveAutoRefresh.value = enabled }

    fun requestVipUpgrade() = launchAction("VIP upgrade request submitted.") {
        coreRepo.requestVipAccess(currentUserId)
    }

    fun redeemVipKey(keyCode: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isActionBusy.value = true
            adminBotRepo.redeemVipKey(keyCode)
                .onSuccess { expiry ->
                    _feedbackMessage.value = "VIP activated until ${expiry.toDate()}"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "VIP key activation failed." }
            _isActionBusy.value = false
        }
    }

    fun createSignal(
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
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            coreRepo.createSignal(
                coin, pair, direction, entryPrice, tps, sl, margin, leverage, notes, category, currentUserEmail
            ).onSuccess {
                _feedbackMessage.value = "Signal published to ${category.name} desk."
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Failed to create signal."
            }
            _isActionBusy.value = false
        }
    }

    fun updateSignal(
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
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            coreRepo.updateSignal(
                signal, coin, pair, direction, entryPrice, tps, tpHits, sl, margin, leverage, notes, category, status, currentUserEmail
            ).onSuccess {
                _feedbackMessage.value = "Signal updated in real time."
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Failed to update signal."
            }
            _isActionBusy.value = false
        }
    }

    fun toggleTpHit(signal: TradingSignal, tpIndex: Int, hit: Boolean) =
        launchAction("TP$tpIndex updated.") {
            coreRepo.toggleTpHit(signal, tpIndex, hit, currentUserEmail)
        }

    fun updateSignalStatus(signal: TradingSignal, status: SignalStatus) =
        launchAction("Signal marked ${status.name}.") {
            coreRepo.updateSignalStatus(signal, status, currentUserEmail)
        }

    fun deleteSignal(signal: TradingSignal, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isActionBusy.value = true
            coreRepo.deleteSignal(signal.id, signal.pair, currentUserEmail)
                .onSuccess {
                    _feedbackMessage.value = "Signal deleted."
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Delete failed." }
            _isActionBusy.value = false
        }
    }

    fun generateVipKey(durationDays: Int, maxActivations: Int, validDays: Int, notes: String?) {
        viewModelScope.launch {
            _isActionBusy.value = true
            adminBotRepo.generateVipKey(durationDays, maxActivations, validDays, notes, currentUserEmail)
                .onSuccess { code -> _feedbackMessage.value = "Generated VIP key: $code" }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to generate key." }
            _isActionBusy.value = false
        }
    }

    fun setVipKeyRevoked(keyCode: String, revoked: Boolean) =
        launchAction(if (revoked) "Key revoked." else "Key restored.") {
            adminBotRepo.setVipKeyRevoked(keyCode, revoked, currentUserEmail)
        }

    fun renewVipKey(keyCode: String, addDays: Int) =
        launchAction("Key renewed for $addDays days.") {
            adminBotRepo.renewVipKey(keyCode, addDays, currentUserEmail)
        }

    fun grantVipByEmail(email: String, days: Int) =
        launchAction("VIP granted to $email for $days days.") {
            adminBotRepo.grantOrExtendVipByEmail(email, days, currentUserEmail)
        }

    fun revokeUserVip(user: UserProfile) =
        launchAction("VIP revoked for ${user.email}.") {
            adminBotRepo.revokeVipAccess(user, currentUserEmail)
        }

    fun addAdminByEmail(email: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            adminBotRepo.addAdminByEmail(email, currentUserEmail)
                .onSuccess { msg -> _feedbackMessage.value = msg }
                .onFailure { _feedbackMessage.value = it.message ?: "Failed to add administrator." }
            _isActionBusy.value = false
        }
    }

    fun removeAdmin(admin: AdminRecord) =
        launchAction("Administrator ${admin.email} removed.") {
            adminBotRepo.removeAdmin(admin, currentUserEmail)
        }

    fun transferMainAdmin(recipient: AdminRecord, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isActionBusy.value = true
            adminBotRepo.transferMainAdminOwnership(recipient, currentUserEmail)
                .onSuccess {
                    _feedbackMessage.value = "Main Admin ownership transferred to ${recipient.email}."
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "Ownership transfer failed." }
            _isActionBusy.value = false
        }
    }

    fun updateAppSettings(
        maintenanceMode: Boolean,
        freeSignalsEnabled: Boolean,
        vipSignalsEnabled: Boolean,
        tradingBotsEnabled: Boolean,
        defaultExchangeTestnet: Boolean,
        announcementBanner: String
    ) = launchAction("Global settings saved.") {
        adminBotRepo.updateAppSettings(
            appSettings.value,
            maintenanceMode,
            freeSignalsEnabled,
            vipSignalsEnabled,
            tradingBotsEnabled,
            defaultExchangeTestnet,
            announcementBanner,
            currentUserEmail
        )
    }

    fun broadcastNotification(title: String, body: String, audience: NotificationAudience) =
        launchAction("Notification sent to ${audience.name}.") {
            coreRepo.broadcastAnnouncement(title, body, audience, currentUserEmail)
        }

    fun connectExchange(
        exchange: ExchangeType,
        label: String,
        apiKey: String,
        apiSecret: String,
        testnet: Boolean,
        tradeOnlyConfirmed: Boolean,
        noWithdrawalConfirmed: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            adminBotRepo.registerExchangeConnection(
                exchange, label, apiKey, apiSecret, testnet, tradeOnlyConfirmed, noWithdrawalConfirmed
            ).onSuccess {
                _feedbackMessage.value = "${exchange.name} connection verified (secret never stored on device)."
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Failed to connect exchange."
            }
            _isActionBusy.value = false
        }
    }

    fun disconnectExchange(connectionId: String) =
        launchAction("Exchange disconnected & revoked.") {
            adminBotRepo.disconnectExchange(connectionId)
        }

    fun saveBot(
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
        testnetOnly: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            adminBotRepo.saveTradingBot(
                existingId, exchange, pair, directionPreference, positionSizeUsdt,
                leverage, marginMode, tpTargetsCount, stopLossPercent, enabled, consentAccepted, testnetOnly
            ).onSuccess {
                _feedbackMessage.value = "Trading bot configuration saved."
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.message ?: "Failed to save bot config."
            }
            _isActionBusy.value = false
        }
    }

    fun emergencyStopBots() = launchAction("EMERGENCY STOP: All bots disarmed.") {
        adminBotRepo.emergencyStopAllBots(tradingBots.value)
    }

    fun queueSignalOnBot(bot: TradingBotConfig, signal: TradingSignal) =
        launchAction("Testnet order queued for ${signal.pair}.") {
            adminBotRepo.submitTestnetExecutionOrder(
                bot = bot,
                signalId = signal.id,
                side = signal.parsedDirection,
                entryPrice = signal.entryPrice
            )
        }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            _isActionBusy.value = true
            coreRepo.deleteOwnProfile(currentUserId)
                .onSuccess { onComplete() }
                .onFailure { _feedbackMessage.value = it.message ?: "Account deletion failed (re-login may be required)." }
            _isActionBusy.value = false
        }
    }

    private fun launchAction(successMessage: String, block: suspend () -> Result<Any?>) {
        viewModelScope.launch {
            _isActionBusy.value = true
            try {
                block()
                    .onSuccess { _feedbackMessage.value = successMessage }
                    .onFailure { _feedbackMessage.value = it.message ?: "Operation failed." }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isActionBusy.value = false
            }
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
