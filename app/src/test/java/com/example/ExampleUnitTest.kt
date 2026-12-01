package com.example

import com.example.model.ProfitCalculator
import com.example.model.SignalDirection
import com.example.model.TradingSignal
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ExampleUnitTest {

    @Test
    fun `profit calculator computes LONG and SHORT spot and leveraged percentages`() {
        val longProfit = ProfitCalculator.calculate(
            direction = SignalDirection.LONG,
            entryPrice = 100.0,
            currentPrice = 110.0,
            leverage = 10
        )
        assertNotNull(longProfit)
        assertEquals(10.0, longProfit!!.unleveragedPercent, 0.0001)
        assertEquals(100.0, longProfit.leveragedRoiPercent!!, 0.0001)
        assertEquals(10, longProfit.leverageUsed)

        val shortProfit = ProfitCalculator.calculate(
            direction = SignalDirection.SHORT,
            entryPrice = 100.0,
            currentPrice = 95.0,
            leverage = null
        )
        assertNotNull(shortProfit)
        assertEquals(5.0, shortProfit!!.unleveragedPercent, 0.0001)
        assertNull(shortProfit.leveragedRoiPercent)

        val invalid = ProfitCalculator.calculate(SignalDirection.LONG, 0.0, 100.0, 5)
        assertNull(invalid)
    }

    @Test
    fun `user profile enforces VIP expiry and admin privileges`() {
        val free = UserProfile(role = UserRole.FREE.name, vipActive = false)
        assertFalse(free.hasActiveVip())

        val activeVip = UserProfile(
            role = UserRole.VIP.name,
            vipActive = true,
            vipExpiry = Timestamp(Date(System.currentTimeMillis() + 3_600_000L))
        )
        assertTrue(activeVip.hasActiveVip())

        val expiredVip = UserProfile(
            role = UserRole.VIP.name,
            vipActive = true,
            vipExpiry = Timestamp(Date(System.currentTimeMillis() - 60_000L))
        )
        assertFalse(expiredVip.hasActiveVip())

        val mainAdmin = UserProfile(role = UserRole.MAIN_ADMIN.name, vipActive = false)
        assertTrue(mainAdmin.hasActiveVip())
    }

    @Test
    fun `trading signal counts optional take profit targets accurately`() {
        val signal = TradingSignal(
            coin = "BTC",
            pair = "BTCUSDT",
            entryPrice = 60000.0,
            tp1 = 61000.0,
            tp2 = 62000.0,
            tp1Hit = true,
            tp2Hit = false,
            tp3Hit = true // ignored because tp3 is null
        )
        assertEquals(2, signal.definedTpCount())
        assertEquals(1, signal.achievedCount())
    }
}
