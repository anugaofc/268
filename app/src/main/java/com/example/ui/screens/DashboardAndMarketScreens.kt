package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppSettings
import com.example.model.MarketTicker
import com.example.model.ProfitCalculator
import com.example.model.SignalCategory
import com.example.model.SignalDirection
import com.example.model.SignalStatus
import com.example.model.TradingSignal
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.theme.CrimsonLoss
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DeveloperFooter
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.EmptyStatePanel
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LivePulseDot
import com.example.ui.theme.LiveSparklineChart
import com.example.ui.theme.MarketRangeBar
import com.example.ui.theme.NeonBadge
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.ScreenTopBar
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TakeProfitProgressStrip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MarketFilter { ALL, GAINERS, LOSERS }

@Composable
fun MainDashboardScreen(
    profile: UserProfile?,
    appSettings: AppSettings,
    signalsState: UiState<List<TradingSignal>>,
    marketState: UiState<Map<String, MarketTicker>>,
    unreadNotificationsCount: Int,
    reduceAnimations: Boolean,
    onNavigateFreeSignals: () -> Unit,
    onNavigateVipSignals: () -> Unit,
    onNavigateVipActivation: () -> Unit,
    onNavigateVipUpgrade: () -> Unit,
    onNavigateMarkets: () -> Unit,
    onNavigateBots: () -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onOpenSignalDetails: (String) -> Unit,
    onRefreshMarkets: () -> Unit
) {
    val role = profile?.parsedRole ?: UserRole.FREE
    val hasVip = profile?.hasActiveVip() == true
    val signals = (signalsState as? UiState.Success)?.data.orEmpty()
    val activeSignals = remember(signals) { signals.filter { it.parsedStatus == SignalStatus.ACTIVE } }
    val previewSignals = remember(activeSignals) { activeSignals.take(5) }
    val tickers = (marketState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.brand_logo),
                        contentDescription = "Trade Riders",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, ElectricGreen, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TRADE RIDERS",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LivePulseDot(reduceAnimations = reduceAnimations)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = profile?.displayName?.ifBlank { profile.email } ?: "Connecting...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateNotifications,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dashboard_notifications_button")
                    ) {
                        Box {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = NeonBlue)
                            if (unreadNotificationsCount > 0) {
                                Text(
                                    text = unreadNotificationsCount.coerceAtMost(99).toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricGreen,
                                    modifier = Modifier.align(Alignment.TopEnd)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onNavigateSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dashboard_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = TextSecondary)
                    }
                }
            }
        }

        if (appSettings.maintenanceMode) {
            item {
                GlassCard(accentColor = CrimsonLoss, modifier = Modifier.fillMaxWidth()) {
                    Text("MAINTENANCE MODE ACTIVE", style = MaterialTheme.typography.titleMedium, color = CrimsonLoss)
                    Text(
                        "Administrators are currently updating backend trading desks. Existing signals remain readable.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        if (appSettings.announcementBanner.isNotBlank()) {
            item {
                GlassCard(accentColor = NeonBlue, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = NeonBlue)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = appSettings.announcementBanner,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Account Tier Hero Card
        item {
            val tierColor = when {
                role == UserRole.MAIN_ADMIN -> RoyalGold
                role == UserRole.ADMIN -> CyberPurple
                hasVip -> RoyalGold
                else -> ElectricGreen
            }
            GlassCard(accentColor = tierColor, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        NeonBadge(
                            text = when (role) {
                                UserRole.MAIN_ADMIN -> "MAIN ADMIN OWNER"
                                UserRole.ADMIN -> "ADMINISTRATOR"
                                UserRole.VIP -> "VIP ACCESS ACTIVE"
                                UserRole.FREE -> if (hasVip) "VIP ACCESS ACTIVE" else "FREE ACCESS TIER"
                            },
                            color = tierColor
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${activeSignals.size} Active Signals Live",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = if (hasVip) "Full access to VIP signals & Binance/Bybit bots"
                            else "Activate a VIP key to unlock VIP signals & automated bots",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Icon(
                        imageVector = if (role.isAdminOrAbove) Icons.Default.AdminPanelSettings else Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = tierColor,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "FREE: ${activeSignals.count { it.parsedCategory == SignalCategory.FREE }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricGreen
                    )
                    Text(
                        text = "VIP: ${activeSignals.count { it.parsedCategory == SignalCategory.VIP }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold
                    )
                    Text(
                        text = "PAIRS: ${tickers.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonBlue
                    )
                }
                if (!hasVip) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onNavigateVipActivation,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_activate_vip_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Activate VIP Key", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onNavigateVipUpgrade,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberPurple, contentColor = MaterialTheme.colorScheme.onPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Upgrade Info", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Live Market Ribbon
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Crypto Markets", style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRefreshMarkets, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Prices", tint = ElectricGreen)
                    }
                    Button(
                        onClick = onNavigateMarkets,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonBlue.copy(alpha = 0.16f), contentColor = NeonBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("All Pairs")
                    }
                }
            }

            when (marketState) {
                is UiState.Loading -> {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ElectricGreen, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Connecting to Binance & Bybit public market feeds...", color = TextSecondary)
                        }
                    }
                }
                is UiState.Error -> {
                    GlassCard(accentColor = CrimsonLoss, modifier = Modifier.fillMaxWidth()) {
                        Text("Market feed offline: ${marketState.message}", color = CrimsonLoss, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is UiState.Success -> {
                    val featured = remember(tickers) {
                        listOf("BTCUSDT", "ETHUSDT", "SOLUSDT", "BNBUSDT").mapNotNull { tickers[it] }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(featured, key = { it.symbol }, contentType = { "featured_ticker" }) { ticker ->
                            val isPositive = ticker.change24hPercent >= 0
                            val color = if (isPositive) ElectricGreen else CrimsonLoss
                            GlassCard(
                                accentColor = color,
                                modifier = Modifier.width(184.dp),
                                onClick = onNavigateMarkets
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(ticker.symbol, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    NeonBadge(
                                        text = "${if (isPositive) "+" else ""}${String.format(Locale.US, "%.2f", ticker.change24hPercent)}%",
                                        color = color
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = formatPrice(ticker.lastPrice),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = color
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                MarketRangeBar(
                                    low = ticker.low24h,
                                    high = ticker.high24h,
                                    current = ticker.lastPrice,
                                    accentColor = color
                                )
                                if (ticker.sparkline.size >= 2) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LiveSparklineChart(
                                        points = ticker.sparkline,
                                        lineColor = color,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Desk Grid
        item {
            Text("Trading Command Center", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickDeskCard(
                    title = "FREE Signals",
                    subtitle = "${activeSignals.count { it.parsedCategory == SignalCategory.FREE }} active",
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    accent = ElectricGreen,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateFreeSignals
                )
                QuickDeskCard(
                    title = "VIP Signals",
                    subtitle = if (hasVip) "${activeSignals.count { it.parsedCategory == SignalCategory.VIP }} active" else "VIP Locked",
                    icon = Icons.Default.Star,
                    accent = RoyalGold,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateVipSignals
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickDeskCard(
                    title = "Trading Bots",
                    subtitle = "Binance & Bybit",
                    icon = Icons.Default.Bolt,
                    accent = NeonBlue,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateBots
                )
                if (role.isAdminOrAbove) {
                    QuickDeskCard(
                        title = "Admin Console",
                        subtitle = if (role == UserRole.MAIN_ADMIN) "Main Owner" else "Admin Desk",
                        icon = Icons.Default.AdminPanelSettings,
                        accent = CyberPurple,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAdmin
                    )
                } else {
                    QuickDeskCard(
                        title = "Live Markets",
                        subtitle = "${tickers.size} pairs",
                        icon = Icons.AutoMirrored.Filled.ShowChart,
                        accent = CyberPurple,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateMarkets
                    )
                }
            }
        }

        // Recent Active Signals Preview
        item {
            Text("Latest Active Signals", style = MaterialTheme.typography.titleLarge)
        }
        if (activeSignals.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    title = "No Active Signals Yet",
                    subtitle = "When administrators publish FREE or VIP signals, they synchronize here in real time.",
                    accentColor = ElectricGreen
                )
            }
        } else {
            items(previewSignals, key = { it.id.ifBlank { it.hashCode() } }, contentType = { "signal_card" }) { signal ->
                SignalSummaryCard(
                    signal = signal,
                    liveTicker = tickers[signal.pair],
                    onClick = { onOpenSignalDetails(signal.id) }
                )
            }
        }

        item { DeveloperFooter() }
    }
}

@Composable
private fun QuickDeskCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(accentColor = accent, modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            NeonBadge(text = "OPEN", color = accent)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

@Composable
fun LiveMarketScreen(
    marketState: UiState<Map<String, MarketTicker>>,
    lastSyncMs: Long?,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(MarketFilter.ALL) }
    val filteredTickers = remember(marketState, searchQuery, filter) {
        val values = (marketState as? UiState.Success)?.data?.values ?: emptyList()
        values
            .filter { searchQuery.isBlank() || it.symbol.contains(searchQuery.trim(), ignoreCase = true) }
            .filter {
                when (filter) {
                    MarketFilter.ALL -> true
                    MarketFilter.GAINERS -> it.change24hPercent >= 0.0
                    MarketFilter.LOSERS -> it.change24hPercent < 0.0
                }
            }
            .sortedByDescending { it.quoteVolume }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val syncLabel = lastSyncMs?.let {
                "Synced ${SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(it))}"
            } ?: "Awaiting market sync..."
            ScreenTopBar(
                title = "Live Market Feed",
                subtitle = syncLabel,
                onBack = onBack,
                trailingContent = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("market_refresh_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Market Prices", tint = ElectricGreen)
                    }
                }
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter pair (e.g. BTC, ETH, SOL)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricGreen,
                    unfocusedBorderColor = SurfaceBorder
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter == MarketFilter.ALL,
                    onClick = { filter = MarketFilter.ALL },
                    label = { Text("All Pairs") }
                )
                FilterChip(
                    selected = filter == MarketFilter.GAINERS,
                    onClick = { filter = MarketFilter.GAINERS },
                    label = { Text("24h Gainers") }
                )
                FilterChip(
                    selected = filter == MarketFilter.LOSERS,
                    onClick = { filter = MarketFilter.LOSERS },
                    label = { Text("24h Pullbacks") }
                )
            }
        }

        when (marketState) {
            is UiState.Loading -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = ElectricGreen)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Fetching real-time Binance & Bybit quotes...", color = TextSecondary)
                        }
                    }
                }
            }
            is UiState.Error -> {
                item {
                    GlassCard(accentColor = CrimsonLoss, modifier = Modifier.fillMaxWidth()) {
                        Text("Connection Error", style = MaterialTheme.typography.titleMedium, color = CrimsonLoss)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(marketState.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(onClick = onRefresh) { Text("Retry Live Feed") }
                    }
                }
            }
            is UiState.Success -> {
                if (filteredTickers.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Default.Search,
                            title = "No Matching Pairs",
                            subtitle = "Adjust your pair filter or tap refresh to re-sync Binance & Bybit tickers.",
                            accentColor = NeonBlue
                        )
                    }
                } else {
                    items(filteredTickers, key = { it.symbol }, contentType = { "market_ticker" }) { ticker ->
                        val positive = ticker.change24hPercent >= 0
                        val color = if (positive) ElectricGreen else CrimsonLoss
                        GlassCard(accentColor = color, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(ticker.symbol, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        NeonBadge(text = ticker.source, color = NeonBlue)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "24h H: ${formatPrice(ticker.high24h)}  •  L: ${formatPrice(ticker.low24h)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatPrice(ticker.lastPrice),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = color
                                    )
                                    Text(
                                        text = "${if (positive) "+" else ""}${String.format(Locale.US, "%.2f", ticker.change24hPercent)}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = color
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            MarketRangeBar(
                                low = ticker.low24h,
                                high = ticker.high24h,
                                current = ticker.lastPrice,
                                accentColor = color
                            )
                            if (ticker.sparkline.size >= 2) {
                                Spacer(modifier = Modifier.height(10.dp))
                                LiveSparklineChart(
                                    points = ticker.sparkline,
                                    lineColor = color,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        item { DeveloperFooter() }
    }
}

@Composable
fun SignalSummaryCard(
    signal: TradingSignal,
    liveTicker: MarketTicker?,
    onClick: () -> Unit
) {
    val isLong = signal.parsedDirection == SignalDirection.LONG
    val dirColor = if (isLong) ElectricGreen else CrimsonLoss
    val profit = liveTicker?.let {
        ProfitCalculator.calculate(signal.parsedDirection, signal.entryPrice, it.lastPrice, signal.leverage)
    }

    GlassCard(
        accentColor = if (signal.parsedCategory == SignalCategory.VIP) RoyalGold else dirColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("signal_card_${signal.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(signal.pair, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                NeonBadge(text = if (isLong) "▲ LONG" else "▼ SHORT", color = dirColor)
                Spacer(modifier = Modifier.width(6.dp))
                NeonBadge(
                    text = signal.category,
                    color = if (signal.parsedCategory == SignalCategory.VIP) RoyalGold else NeonBlue
                )
            }
            NeonBadge(
                text = signal.status,
                color = when (signal.parsedStatus) {
                    SignalStatus.ACTIVE -> ElectricGreen
                    SignalStatus.COMPLETED -> NeonBlue
                    SignalStatus.STOPPED_OUT -> CrimsonLoss
                    SignalStatus.CANCELLED -> TextMuted
                }
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Entry Price", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(formatPrice(signal.entryPrice), style = MaterialTheme.typography.titleMedium)
            }
            Column {
                Text("Live Market", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    text = liveTicker?.let { formatPrice(it.lastPrice) } ?: "Unavailable",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonBlue
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Est. Move", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                val pctText = profit?.let {
                    val sign = if (it.unleveragedPercent >= 0) "+" else ""
                    "$sign${String.format(Locale.US, "%.2f", it.unleveragedPercent)}%"
                } ?: "--"
                val pctColor = if ((profit?.unleveragedPercent ?: 0.0) >= 0) ElectricGreen else CrimsonLoss
                Text(pctText, style = MaterialTheme.typography.titleMedium, color = pctColor, fontWeight = FontWeight.Bold)
            }
        }
        if (signal.definedTpCount() > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            TakeProfitProgressStrip(signal = signal)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "TP Achieved: ${signal.achievedCount()}/${signal.definedTpCount().coerceAtLeast(1)}  •  SL: ${signal.sl?.let { formatPrice(it) } ?: "Optional"}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            signal.margin?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = RoyalGold)
            }
        }
    }
}

fun formatPrice(value: Double): String {
    if (!value.isFinite() || value <= 0.0) return "$0.00"
    return when {
        value >= 1000.0 -> String.format(Locale.US, "$%,.2f", value)
        value >= 1.0 -> String.format(Locale.US, "$%.4f", value)
        else -> String.format(Locale.US, "$%.6f", value)
    }
}
