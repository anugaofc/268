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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.BotStatus
import com.example.model.DirectionPreference
import com.example.model.ExchangeConnection
import com.example.model.ExchangeType
import com.example.model.MarginMode
import com.example.model.TradingBotConfig
import com.example.model.TradingOrder
import com.example.model.UserProfile
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CrimsonLoss
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DeveloperFooter
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.GlassCard
import com.example.ui.theme.NeonBadge
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.ScreenTopBar
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun TradingBotDashboardScreen(
    profile: UserProfile?,
    connections: List<ExchangeConnection>,
    bots: List<TradingBotConfig>,
    orders: List<TradingOrder>,
    onConnectBinance: () -> Unit,
    onConnectBybit: () -> Unit,
    onConfigureBot: (String?) -> Unit,
    onViewHistory: () -> Unit,
    onEmergencyStop: () -> Unit,
    onNavigateVipActivation: () -> Unit
) {
    val hasVip = profile?.hasActiveVip() == true
    if (!hasVip) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(accentColor = RoyalGold, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = RoyalGold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("VIP Trading Bots Locked", style = MaterialTheme.typography.headlineMedium, color = RoyalGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Automated Binance & Bybit bot orchestration requires active VIP membership.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onNavigateVipActivation,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy)
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Activate VIP Key", fontWeight = FontWeight.Bold)
                    }
                }
            }
            item { DeveloperFooter() }
        }
        return
    }

    val binanceConnected = connections.any { it.parsedExchange == ExchangeType.BINANCE }
    val bybitConnected = connections.any { it.parsedExchange == ExchangeType.BYBIT }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Trading Bot Engine", style = MaterialTheme.typography.headlineMedium)
                    Text("Binance & Bybit • Testnet-First Guardrails", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                IconButton(onClick = onViewHistory) {
                    Icon(Icons.Default.History, contentDescription = "Trading History", tint = NeonBlue)
                }
            }
        }

        // Emergency Stop
        item {
            GlassCard(accentColor = CrimsonLoss, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Emergency Shutdown", style = MaterialTheme.typography.titleMedium, color = CrimsonLoss)
                        Text(
                            "Immediately disarms all automated execution bots.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = onEmergencyStop,
                        modifier = Modifier.testTag("emergency_stop_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonLoss)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("STOP ALL")
                    }
                }
            }
        }

        // Exchange Connection Cards
        item {
            Text("Exchange API Connections", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(
                    accentColor = if (binanceConnected) ElectricGreen else RoyalGold,
                    modifier = Modifier.weight(1f),
                    onClick = onConnectBinance
                ) {
                    Text("BINANCE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    NeonBadge(
                        text = if (binanceConnected) "CONNECTED" else "NOT LINKED",
                        color = if (binanceConnected) ElectricGreen else TextMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Tap to manage API", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                GlassCard(
                    accentColor = if (bybitConnected) ElectricGreen else NeonBlue,
                    modifier = Modifier.weight(1f),
                    onClick = onConnectBybit
                ) {
                    Text("BYBIT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    NeonBadge(
                        text = if (bybitConnected) "CONNECTED" else "NOT LINKED",
                        color = if (bybitConnected) ElectricGreen else TextMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Tap to manage API", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        // Bot Configurations
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bot Configurations (${bots.size})", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { onConfigureBot(null) },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricGreen, contentColor = DeepNavy),
                    modifier = Modifier.testTag("new_bot_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Bot", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (bots.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No trading bots configured yet.", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Connect Binance or Bybit Testnet, then create a bot with explicit position, leverage, and stop-loss limits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        } else {
            itemsIndexed(
                items = bots,
                key = { index, bot -> bot.id.ifBlank { "bot_$index" } },
                contentType = { _, _ -> "trading_bot_card" }
            ) { _, bot ->
                val statusColor = when (bot.parsedStatus) {
                    BotStatus.ARMED -> ElectricGreen
                    BotStatus.PAUSED -> NeonBlue
                    BotStatus.EMERGENCY_STOPPED -> CrimsonLoss
                }
                GlassCard(accentColor = statusColor, modifier = Modifier.fillMaxWidth(), onClick = { onConfigureBot(bot.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${bot.exchange} • ${bot.pair}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${bot.directionPreference} • ${bot.positionSizeUsdt} USDT • ${bot.leverage}x ${bot.marginMode}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        NeonBadge(text = bot.status, color = statusColor)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "TP Targets: ${bot.tpTargetsCount} • SL: ${bot.stopLossPercent}% • Testnet: ${if (bot.testnetOnly) "YES" else "LIVE"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onViewHistory,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.History, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("View Order & Execution History (${orders.size})")
            }
        }

        item { DeveloperFooter() }
    }
}

@Composable
fun ExchangeConnectionScreen(
    exchange: ExchangeType,
    connections: List<ExchangeConnection>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onConnect: (
        exchange: ExchangeType,
        label: String,
        apiKey: String,
        apiSecret: String,
        testnet: Boolean,
        tradeOnly: Boolean,
        noWithdrawal: Boolean
    ) -> Unit,
    onDisconnect: (String) -> Unit
) {
    var label by remember { mutableStateOf("${exchange.name} Testnet Desk") }
    var apiKey by remember { mutableStateOf("") }
    var apiSecret by remember { mutableStateOf("") }
    var testnet by remember { mutableStateOf(true) }
    var tradeOnlyConfirmed by remember { mutableStateOf(false) }
    var noWithdrawalConfirmed by remember { mutableStateOf(false) }

    val matching = remember(connections, exchange) {
        connections.filter { it.parsedExchange == exchange }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(title = "${exchange.name} API Connection", onBack = onBack)
        }

        item {
            GlassCard(accentColor = AmberWarn, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = AmberWarn)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Zero-Trust API Credential Policy", style = MaterialTheme.typography.titleMedium, color = AmberWarn)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "• Trade-only API keys only. NEVER enable withdrawal permissions.\n" +
                        "• Secrets are NEVER stored in SharedPreferences, local files, or crash logs.\n" +
                        "• Initial bot verification runs in Testnet/Sandbox mode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        item {
            GlassCard(accentColor = NeonBlue, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Connection Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("${exchange.name} API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiSecret,
                    onValueChange = { apiSecret = it },
                    label = { Text("${exchange.name} API Secret (Never saved on device)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Use Testnet / Sandbox Mode", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = testnet, onCheckedChange = { testnet = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = tradeOnlyConfirmed, onCheckedChange = { tradeOnlyConfirmed = it })
                    Text("I confirm this key has Trade-Only permissions", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = noWithdrawalConfirmed, onCheckedChange = { noWithdrawalConfirmed = it })
                    Text("I confirm Withdrawals are disabled on this key", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onConnect(exchange, label, apiKey, apiSecret, testnet, tradeOnlyConfirmed, noWithdrawalConfirmed)
                        apiKey = ""
                        apiSecret = ""
                    },
                    enabled = !isBusy && label.isNotBlank() && apiKey.length >= 8 && apiSecret.length >= 8 && tradeOnlyConfirmed && noWithdrawalConfirmed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricGreen, contentColor = DeepNavy)
                ) {
                    Text("Verify & Connect ${exchange.name}", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (matching.isNotEmpty()) {
            item { Text("Active Connections", style = MaterialTheme.typography.titleMedium) }
            itemsIndexed(
                items = matching,
                key = { index, conn -> conn.id.ifBlank { "conn_$index" } },
                contentType = { _, _ -> "exchange_connection_card" }
            ) { _, conn ->
                GlassCard(accentColor = ElectricGreen, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(conn.label, style = MaterialTheme.typography.titleMedium)
                            Text("Key: ${conn.maskedApiKey} • ${if (conn.testnet) "TESTNET" else "MAINNET"}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        IconButton(onClick = { onDisconnect(conn.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Disconnect & Revoke", tint = CrimsonLoss)
                        }
                    }
                }
            }
        }

        item { DeveloperFooter() }
    }
}

@Composable
fun TradingBotConfigScreen(
    existingBot: TradingBotConfig?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    var exchange by remember(existingBot) { mutableStateOf(existingBot?.parsedExchange ?: ExchangeType.BINANCE) }
    var pair by remember(existingBot) { mutableStateOf(existingBot?.pair ?: "BTCUSDT") }
    var dirPref by remember(existingBot) { mutableStateOf(existingBot?.parsedDirection ?: DirectionPreference.BOTH) }
    var sizeText by remember(existingBot) { mutableStateOf((existingBot?.positionSizeUsdt ?: 50.0).toString()) }
    var leverage by remember(existingBot) { mutableFloatStateOf((existingBot?.leverage ?: 5).toFloat()) }
    var marginMode by remember(existingBot) { mutableStateOf(existingBot?.parsedMarginMode ?: MarginMode.ISOLATED) }
    var tpCount by remember(existingBot) { mutableIntStateOf(existingBot?.tpTargetsCount ?: 3) }
    var slText by remember(existingBot) { mutableStateOf((existingBot?.stopLossPercent ?: 2.5).toString()) }
    var testnetOnly by remember(existingBot) { mutableStateOf(existingBot?.testnetOnly ?: true) }
    var consentAccepted by remember(existingBot) { mutableStateOf(existingBot?.consentAccepted ?: false) }
    var enabled by remember(existingBot) { mutableStateOf(existingBot?.enabled ?: false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(
                title = if (existingBot == null) "Configure Trading Bot" else "Edit Bot (${existingBot.pair})",
                onBack = onBack
            )
        }

        item {
            GlassCard(accentColor = CyberPurple, modifier = Modifier.fillMaxWidth()) {
                Text("Exchange", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExchangeType.entries.forEach { ex ->
                        FilterChip(selected = exchange == ex, onClick = { exchange = ex }, label = { Text(ex.name) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = pair,
                    onValueChange = { pair = it.uppercase() },
                    label = { Text("Trading Pair (e.g. BTCUSDT)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Direction Preference", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DirectionPreference.entries.forEach { dpPref ->
                        FilterChip(selected = dirPref == dpPref, onClick = { dirPref = dpPref }, label = { Text(dpPref.name) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = sizeText,
                    onValueChange = { sizeText = it },
                    label = { Text("Position Size (USDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Leverage: ${leverage.roundToInt()}x (Exchange Limits Apply)", style = MaterialTheme.typography.bodyMedium)
                Slider(value = leverage, onValueChange = { leverage = it }, valueRange = 1f..50f)

                Text("Margin Mode", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MarginMode.entries.forEach { mode ->
                        FilterChip(selected = marginMode == mode, onClick = { marginMode = mode }, label = { Text(mode.name) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Take-Profit Targets Count: $tpCount", style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..6).forEach { count ->
                        FilterChip(selected = tpCount == count, onClick = { tpCount = count }, label = { Text("TP$count") })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = slText,
                    onValueChange = { slText = it },
                    label = { Text("Stop-Loss %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Testnet / Sandbox Enforcement", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = testnetOnly, onCheckedChange = { testnetOnly = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = consentAccepted, onCheckedChange = { consentAccepted = it })
                    Text(
                        "I authorize automated order requests under these exact limits and accept market/liquidation risks.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Arm Bot for Signal Execution", style = MaterialTheme.typography.titleMedium, color = ElectricGreen)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Spacer(modifier = Modifier.height(12.dp))
                val posSize = sizeText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
                val slPct = slText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        onSave(
                            existingBot?.id, exchange, pair, dirPref, posSize,
                            leverage.roundToInt(), marginMode, tpCount, slPct,
                            enabled, consentAccepted, testnetOnly
                        )
                    },
                    enabled = !isBusy && pair.length >= 3 && posSize > 0 && slPct > 0 && (!enabled || consentAccepted),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricGreen, contentColor = DeepNavy)
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Bot Configuration", fontWeight = FontWeight.Bold)
                }
            }
        }

        item { DeveloperFooter() }
    }
}

@Composable
fun TradingHistoryScreen(
    orders: List<TradingOrder>,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(title = "Trading Execution History", onBack = onBack)
        }
        if (orders.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No bot executions yet.", style = MaterialTheme.typography.titleMedium)
                    Text("Queued orders from armed bots will appear here.", color = TextSecondary)
                }
            }
        } else {
            itemsIndexed(
                items = orders,
                key = { index, order -> order.id.ifBlank { "order_$index" } },
                contentType = { _, _ -> "trading_order_card" }
            ) { _, order ->
                GlassCard(accentColor = NeonBlue, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${order.exchange} • ${order.pair} ${order.side}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        NeonBadge(text = order.status, color = if (order.testnet) RoyalGold else ElectricGreen)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Size: ${order.quantityUsdt} USDT • Leverage: ${order.leverage}x • Entry: ${formatPrice(order.entryPrice)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    order.note?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
        }
        item { DeveloperFooter() }
    }
}
