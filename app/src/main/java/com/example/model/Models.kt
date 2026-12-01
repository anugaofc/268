package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val MAIN_ADMIN_BOOTSTRAP_EMAIL = "anugaofficial@gmail.com"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole {
    FREE, VIP, ADMIN, MAIN_ADMIN;

    val isVipOrAbove: Boolean get() = this == VIP || this == ADMIN || this == MAIN_ADMIN
    val isAdminOrAbove: Boolean get() = this == ADMIN || this == MAIN_ADMIN

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class SignalDirection {
    LONG, SHORT;

    companion object {
        fun safeValueOf(raw: String?): SignalDirection =
            entries.firstOrNull { it.name == raw } ?: LONG
    }
}

enum class SignalCategory {
    FREE, VIP;

    companion object {
        fun safeValueOf(raw: String?): SignalCategory =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class SignalStatus {
    ACTIVE, COMPLETED, STOPPED_OUT, CANCELLED;

    companion object {
        fun safeValueOf(raw: String?): SignalStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ExchangeType {
    BINANCE, BYBIT;

    companion object {
        fun safeValueOf(raw: String?): ExchangeType =
            entries.firstOrNull { it.name == raw } ?: BINANCE
    }
}

enum class DirectionPreference {
    BOTH, LONG_ONLY, SHORT_ONLY;

    companion object {
        fun safeValueOf(raw: String?): DirectionPreference =
            entries.firstOrNull { it.name == raw } ?: BOTH
    }
}

enum class MarginMode {
    ISOLATED, CROSS;

    companion object {
        fun safeValueOf(raw: String?): MarginMode =
            entries.firstOrNull { it.name == raw } ?: ISOLATED
    }
}

enum class BotStatus {
    ARMED, PAUSED, EMERGENCY_STOPPED;

    companion object {
        fun safeValueOf(raw: String?): BotStatus =
            entries.firstOrNull { it.name == raw } ?: PAUSED
    }
}

enum class NotificationAudience {
    ALL, FREE, VIP, ADMINS;

    companion object {
        fun safeValueOf(raw: String?): NotificationAudience =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}

enum class NotificationType {
    SIGNAL_NEW, SIGNAL_UPDATE, TP_HIT, SL_UPDATE, SIGNAL_CLOSED, VIP_EXPIRY, ANNOUNCEMENT;

    companion object {
        fun safeValueOf(raw: String?): NotificationType =
            entries.firstOrNull { it.name == raw } ?: ANNOUNCEMENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val role: String = UserRole.FREE.name,
    val vipActive: Boolean = false,
    val vipExpiry: Timestamp? = null,
    val vipKeyId: String? = null,
    val vipRequested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.safeValueOf(role)

    fun hasActiveVip(): Boolean {
        if (parsedRole.isAdminOrAbove) return true
        if (!vipActive) return false
        val expiry = vipExpiry ?: return true
        return expiry.toDate().time > System.currentTimeMillis()
    }
}

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val mainOwner: Boolean = false,
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminInvite(
    @DocumentId val id: String = "",
    val email: String = "",
    val invitedByUid: String = "",
    val invitedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val mainAdminEmail: String = MAIN_ADMIN_BOOTSTRAP_EMAIL,
    val mainAdminUid: String? = null,
    val maintenanceMode: Boolean = false,
    val freeSignalsEnabled: Boolean = true,
    val vipSignalsEnabled: Boolean = true,
    val tradingBotsEnabled: Boolean = true,
    val defaultExchangeTestnet: Boolean = true,
    val announcementBanner: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TradingSignal(
    @DocumentId val id: String = "",
    val coin: String = "",
    val pair: String = "",
    val direction: String = SignalDirection.LONG.name,
    val entryPrice: Double = 0.0,
    val tp1: Double? = null,
    val tp2: Double? = null,
    val tp3: Double? = null,
    val tp4: Double? = null,
    val tp5: Double? = null,
    val tp6: Double? = null,
    val tp1Hit: Boolean = false,
    val tp2Hit: Boolean = false,
    val tp3Hit: Boolean = false,
    val tp4Hit: Boolean = false,
    val tp5Hit: Boolean = false,
    val tp6Hit: Boolean = false,
    val sl: Double? = null,
    val margin: String? = null,
    val leverage: Int? = null,
    val notes: String? = null,
    val category: String = SignalCategory.FREE.name,
    val status: String = SignalStatus.ACTIVE.name,
    val creatorId: String = "",
    val creatorEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedDirection: SignalDirection get() = SignalDirection.safeValueOf(direction)
    val parsedCategory: SignalCategory get() = SignalCategory.safeValueOf(category)
    val parsedStatus: SignalStatus get() = SignalStatus.safeValueOf(status)

    fun takeProfitLevels(): List<Triple<Int, Double?, Boolean>> = listOf(
        Triple(1, tp1, tp1Hit),
        Triple(2, tp2, tp2Hit),
        Triple(3, tp3, tp3Hit),
        Triple(4, tp4, tp4Hit),
        Triple(5, tp5, tp5Hit),
        Triple(6, tp6, tp6Hit)
    )

    fun achievedCount(): Int =
        takeProfitLevels().count { (_, value, hit) -> value != null && hit }

    fun definedTpCount(): Int =
        takeProfitLevels().count { (_, value, _) -> value != null }
}

@Keep
@IgnoreExtraProperties
data class VipKey(
    @DocumentId val id: String = "",
    val keyCode: String = "",
    val durationDays: Int = 30,
    val maxActivations: Int = 1,
    val currentActivations: Int = 0,
    val revoked: Boolean = false,
    val expiresAt: Timestamp? = null,
    val createdBy: String = "",
    val activatedByUids: List<String> = emptyList(),
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun expired(): Boolean {
        val exp = expiresAt ?: return false
        return exp.toDate().time <= System.currentTimeMillis()
    }
}

@Keep
@IgnoreExtraProperties
data class ExchangeConnection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exchange: String = ExchangeType.BINANCE.name,
    val label: String = "",
    val maskedApiKey: String = "",
    val testnet: Boolean = true,
    val tradeOnlyConfirmed: Boolean = true,
    val noWithdrawalConfirmed: Boolean = true,
    val status: String = "CONNECTED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedExchange: ExchangeType get() = ExchangeType.safeValueOf(exchange)
}

@Keep
@IgnoreExtraProperties
data class TradingBotConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exchange: String = ExchangeType.BINANCE.name,
    val pair: String = "BTCUSDT",
    val directionPreference: String = DirectionPreference.BOTH.name,
    val positionSizeUsdt: Double = 50.0,
    val leverage: Int = 5,
    val marginMode: String = MarginMode.ISOLATED.name,
    val tpTargetsCount: Int = 3,
    val stopLossPercent: Double = 2.5,
    val enabled: Boolean = false,
    val emergencyStopped: Boolean = false,
    val consentAccepted: Boolean = false,
    val testnetOnly: Boolean = true,
    val status: String = BotStatus.PAUSED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedExchange: ExchangeType get() = ExchangeType.safeValueOf(exchange)
    val parsedDirection: DirectionPreference get() = DirectionPreference.safeValueOf(directionPreference)
    val parsedMarginMode: MarginMode get() = MarginMode.safeValueOf(marginMode)
    val parsedStatus: BotStatus get() = BotStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class TradingOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val botId: String = "",
    val signalId: String? = null,
    val exchange: String = ExchangeType.BINANCE.name,
    val pair: String = "",
    val side: String = SignalDirection.LONG.name,
    val quantityUsdt: Double = 0.0,
    val leverage: Int = 1,
    val entryPrice: Double = 0.0,
    val status: String = "QUEUED_TESTNET",
    val testnet: Boolean = true,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val targetAudience: String = NotificationAudience.ALL.name,
    val type: String = NotificationType.ANNOUNCEMENT.name,
    val signalId: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val target: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class MarketTicker(
    val symbol: String,
    val lastPrice: Double,
    val change24hPercent: Double,
    val high24h: Double,
    val low24h: Double,
    val quoteVolume: Double,
    val source: String,
    val updatedAtMillis: Long,
    val sparkline: List<Double> = emptyList()
)

data class ProfitEstimate(
    val unleveragedPercent: Double,
    val leveragedRoiPercent: Double?,
    val leverageUsed: Int?
)

object ProfitCalculator {
    fun calculate(
        direction: SignalDirection,
        entryPrice: Double,
        currentPrice: Double,
        leverage: Int?
    ): ProfitEstimate? {
        if (entryPrice <= 0.0 || currentPrice <= 0.0) return null
        val pct = when (direction) {
            SignalDirection.LONG -> ((currentPrice - entryPrice) / entryPrice) * 100.0
            SignalDirection.SHORT -> ((entryPrice - currentPrice) / entryPrice) * 100.0
        }
        val lev = leverage?.takeIf { it > 1 }
        val levRoi = lev?.let { pct * it }
        return ProfitEstimate(
            unleveragedPercent = pct,
            leveragedRoiPercent = levRoi,
            leverageUsed = lev
        )
    }
}
