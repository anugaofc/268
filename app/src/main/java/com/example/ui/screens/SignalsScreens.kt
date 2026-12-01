package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MarketTicker
import com.example.model.ProfitCalculator
import com.example.model.SignalCategory
import com.example.model.SignalDirection
import com.example.model.SignalStatus
import com.example.model.TradingBotConfig
import com.example.model.TradingSignal
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CrimsonLoss
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DeveloperFooter
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.EmptyStatePanel
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LiveSparklineChart
import com.example.ui.theme.NeonBadge
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.ScreenTopBar
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TakeProfitProgressStrip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

enum class SignalsDeskMode {
    FREE_ONLY, VIP_ONLY, HISTORY
}

@Composable
fun SignalsFeedScreen(
    mode: SignalsDeskMode,
    profile: UserProfile?,
    signalsState: UiState<List<TradingSignal>>,
    marketState: UiState<Map<String, MarketTicker>>,
    onOpenSignalDetails: (String) -> Unit,
    onCreateSignal: () -> Unit,
    onNavigateVipActivation: () -> Unit,
    onNavigateVipUpgrade: () -> Unit,
    onNavigateHistory: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val isAdmin = profile?.parsedRole?.isAdminOrAbove == true
    val hasVip = profile?.hasActiveVip() == true
    val tickers = (marketState as? UiState.Success)?.data.orEmpty()
    var filterStatus by remember { mutableStateOf<SignalStatus?>(null) }
    var filterDirection by remember { mutableStateOf<SignalDirection?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val itemsList = remember(signalsState, mode, filterStatus, filterDirection, searchQuery) {
        val data = (signalsState as? UiState.Success)?.data.orEmpty()
        data.filter { sig ->
            val matchesMode = when (mode) {
                SignalsDeskMode.FREE_ONLY -> sig.parsedCategory == SignalCategory.FREE && sig.parsedStatus == SignalStatus.ACTIVE
                SignalsDeskMode.VIP_ONLY -> sig.parsedCategory == SignalCategory.VIP && sig.parsedStatus == SignalStatus.ACTIVE
                SignalsDeskMode.HISTORY -> sig.parsedStatus != SignalStatus.ACTIVE &&
                    (filterStatus == null || sig.parsedStatus == filterStatus)
            }
            val matchesDir = filterDirection == null || sig.parsedDirection == filterDirection
            val matchesSearch = searchQuery.isBlank() ||
                sig.pair.contains(searchQuery.trim(), ignoreCase = true) ||
                sig.coin.contains(searchQuery.trim(), ignoreCase = true)
            matchesMode && matchesDir && matchesSearch
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (isAdmin && mode != SignalsDeskMode.HISTORY) {
                FloatingActionButton(
                    onClick = onCreateSignal,
                    containerColor = ElectricGreen,
                    contentColor = DeepNavy,
                    modifier = Modifier.testTag("fab_create_signal")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create Signal")
                }
            }
        }
    ) { padding ->
        if (mode == SignalsDeskMode.VIP_ONLY && !hasVip) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassCard(accentColor = RoyalGold, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("VIP Signals Locked", style = MaterialTheme.typography.headlineMedium, color = RoyalGold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "VIP signals are protected by server-side Firestore rules. Activate a valid VIP key or request an upgrade from an administrator.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onNavigateVipActivation,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("vip_locked_activate_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy)
                            ) {
                                Icon(Icons.Default.Key, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Activate Key", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onNavigateVipUpgrade,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Upgrade Options")
                            }
                        }
                    }
                }
                item { DeveloperFooter() }
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val title = when (mode) {
                    SignalsDeskMode.FREE_ONLY -> "FREE Signals Desk"
                    SignalsDeskMode.VIP_ONLY -> "VIP Signals Desk"
                    SignalsDeskMode.HISTORY -> "Signal History"
                }
                if (mode == SignalsDeskMode.HISTORY && onBack != null) {
                    ScreenTopBar(
                        title = title,
                        subtitle = "Closed & archived trading setups",
                        onBack = onBack
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "Real-time Firestore sync + live Binance/Bybit prices",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = onNavigateHistory, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.History, contentDescription = "Signal History", tint = NeonBlue)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search coin or pair (e.g. BTC, SOL)...") },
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterDirection == null,
                        onClick = { filterDirection = null },
                        label = { Text("All Sides") }
                    )
                    FilterChip(
                        selected = filterDirection == SignalDirection.LONG,
                        onClick = { filterDirection = SignalDirection.LONG },
                        label = { Text("LONG ▲") }
                    )
                    FilterChip(
                        selected = filterDirection == SignalDirection.SHORT,
                        onClick = { filterDirection = SignalDirection.SHORT },
                        label = { Text("SHORT ▼") }
                    )
                    if (mode == SignalsDeskMode.HISTORY) {
                        FilterChip(
                            selected = filterStatus == null,
                            onClick = { filterStatus = null },
                            label = { Text("All Closed") }
                        )
                        FilterChip(
                            selected = filterStatus == SignalStatus.COMPLETED,
                            onClick = { filterStatus = SignalStatus.COMPLETED },
                            label = { Text("Completed") }
                        )
                        FilterChip(
                            selected = filterStatus == SignalStatus.STOPPED_OUT,
                            onClick = { filterStatus = SignalStatus.STOPPED_OUT },
                            label = { Text("Stopped Out") }
                        )
                    }
                }
            }

            when (signalsState) {
                is UiState.Loading -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = ElectricGreen)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Loading live signals...", color = TextSecondary)
                            }
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        GlassCard(accentColor = CrimsonLoss, modifier = Modifier.fillMaxWidth()) {
                            Text("Unable to load signals", style = MaterialTheme.typography.titleMedium, color = CrimsonLoss)
                            Text(signalsState.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
                is UiState.Success -> {
                    if (itemsList.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.AutoMirrored.Filled.ShowChart,
                                title = "No Matching Signals",
                                subtitle = "No setups match the active filters right now. Check back shortly or review Signal History.",
                                accentColor = if (mode == SignalsDeskMode.VIP_ONLY) RoyalGold else ElectricGreen
                            )
                        }
                    } else {
                        items(itemsList, key = { it.id.ifBlank { it.hashCode() } }, contentType = { "signal_card" }) { sig ->
                            SignalSummaryCard(
                                signal = sig,
                                liveTicker = tickers[sig.pair],
                                onClick = { onOpenSignalDetails(sig.id) }
                            )
                        }
                    }
                }
            }

            item { DeveloperFooter() }
        }
    }
}

@Composable
fun SignalDetailsScreen(
    signal: TradingSignal?,
    liveTicker: MarketTicker?,
    profile: UserProfile?,
    armedBots: List<TradingBotConfig>,
    onBack: () -> Unit,
    onEditSignal: (String) -> Unit,
    onToggleTpHit: (TradingSignal, Int, Boolean) -> Unit,
    onUpdateStatus: (TradingSignal, SignalStatus) -> Unit,
    onDeleteSignal: (TradingSignal) -> Unit,
    onQueueOnBot: (TradingBotConfig, TradingSignal) -> Unit
) {
    val isAdmin = profile?.parsedRole?.isAdminOrAbove == true
    val hasVip = profile?.hasActiveVip() == true
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (signal == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Signal no longer available.", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back") }
        }
        return
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Signal ${signal.pair}?") },
            text = { Text("This action permanently removes the signal from Firestore and logs the deletion.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSignal(signal)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonLoss)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    val isLong = signal.parsedDirection == SignalDirection.LONG
    val dirColor = if (isLong) ElectricGreen else CrimsonLoss
    val profit = liveTicker?.let {
        ProfitCalculator.calculate(signal.parsedDirection, signal.entryPrice, it.lastPrice, signal.leverage)
    }
    val dateFmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(
                title = "${signal.coin} • ${signal.pair}",
                subtitle = "Updated ${signal.updatedAt?.toDate()?.let { dateFmt.format(it) } ?: "just now"}",
                onBack = onBack,
                trailingContent = {
                    if (isAdmin) {
                        IconButton(
                            onClick = { onEditSignal(signal.id) },
                            modifier = Modifier.size(48.dp).testTag("edit_signal_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Signal", tint = NeonBlue)
                        }
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.size(48.dp).testTag("delete_signal_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Signal", tint = CrimsonLoss)
                        }
                    }
                }
            )
        }

        // Price & ROI Card
        item {
            GlassCard(accentColor = dirColor, modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonBadge(text = if (isLong) "▲ LONG" else "▼ SHORT", color = dirColor)
                    NeonBadge(
                        text = signal.category,
                        color = if (signal.parsedCategory == SignalCategory.VIP) RoyalGold else NeonBlue
                    )
                    NeonBadge(text = signal.status, color = CyberPurple)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("ENTRY PRICE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(formatPrice(signal.entryPrice), style = MaterialTheme.typography.headlineMedium)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("LIVE PRICE (${liveTicker?.source ?: "Offline"})", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(
                            text = liveTicker?.let { formatPrice(it.lastPrice) } ?: "Unavailable",
                            style = MaterialTheme.typography.headlineMedium,
                            color = NeonBlue
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("EST. SPOT MOVEMENT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        val moveStr = profit?.let {
                            val sign = if (it.unleveragedPercent >= 0) "+" else ""
                            "$sign${String.format(Locale.US, "%.2f", it.unleveragedPercent)}%"
                        } ?: "--"
                        Text(
                            text = moveStr,
                            style = MaterialTheme.typography.titleLarge,
                            color = if ((profit?.unleveragedPercent ?: 0.0) >= 0) ElectricGreen else CrimsonLoss
                        )
                    }
                    if (profit?.leveragedRoiPercent != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("LEVERAGED ROI (${profit.leverageUsed}x)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            val sign = if (profit.leveragedRoiPercent >= 0) "+" else ""
                            Text(
                                text = "$sign${String.format(Locale.US, "%.2f", profit.leveragedRoiPercent)}%",
                                style = MaterialTheme.typography.titleLarge,
                                color = RoyalGold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Estimated market price movement only — not realized P/L. Trading fees, funding rates, slippage, and liquidation risk are not included.",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberWarn
                )
                if (liveTicker != null && liveTicker.sparkline.size >= 2) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LiveSparklineChart(
                        points = liveTicker.sparkline,
                        lineColor = dirColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    )
                }
            }
        }

        // TP1..TP6 + SL + Margin Card
        item {
            GlassCard(accentColor = ElectricGreen, modifier = Modifier.fillMaxWidth()) {
                Text("Take-Profit Targets & Risk Parameters", style = MaterialTheme.typography.titleMedium)
                if (signal.definedTpCount() > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TakeProfitProgressStrip(signal = signal)
                }
                Spacer(modifier = Modifier.height(10.dp))
                val tps = signal.takeProfitLevels()
                val defined = tps.filter { it.second != null }
                if (defined.isEmpty()) {
                    Text("No take-profit targets set yet (optional).", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                } else {
                    defined.forEach { (idx, price, hit) ->
                        price?.let { safePrice ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (hit) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (hit) ElectricGreen else TextMuted
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("TP $idx: ${formatPrice(safePrice)}", style = MaterialTheme.typography.titleMedium)
                                }
                                if (isAdmin) {
                                    TextButton(onClick = { onToggleTpHit(signal, idx, !hit) }) {
                                        Text(if (hit) "Unmark" else "Mark Hit", color = ElectricGreen)
                                    }
                                } else if (hit) {
                                    NeonBadge(text = "ACHIEVED", color = ElectricGreen)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Stop Loss (SL): ${signal.sl?.let { formatPrice(it) } ?: "Not set"}", color = CrimsonLoss, style = MaterialTheme.typography.bodyMedium)
                    Text("Margin: ${signal.margin ?: "Not specified"}", color = RoyalGold, style = MaterialTheme.typography.bodyMedium)
                }
                if (!signal.notes.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Analyst Notes", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(signal.notes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }

        // VIP / Bot Quick Execution
        if (hasVip && armedBots.isNotEmpty() && signal.parsedStatus == SignalStatus.ACTIVE) {
            item {
                GlassCard(accentColor = NeonBlue, modifier = Modifier.fillMaxWidth()) {
                    Text("Execute via Authorized Trading Bot", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Queues a validated order on your armed testnet bot configuration.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    armedBots.forEach { bot ->
                        Button(
                            onClick = { onQueueOnBot(bot, signal) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = DeepNavy)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Queue on ${bot.exchange} (${bot.pair} • ${bot.leverage}x)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Admin Quick Status Controls
        if (isAdmin) {
            item {
                GlassCard(accentColor = CyberPurple, modifier = Modifier.fillMaxWidth()) {
                    Text("Admin Status Controls", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SignalStatus.entries.forEach { st ->
                            FilterChip(
                                selected = signal.parsedStatus == st,
                                onClick = { onUpdateStatus(signal, st) },
                                label = { Text(st.name) }
                            )
                        }
                    }
                }
            }
        }

        item { DeveloperFooter() }
    }
}
