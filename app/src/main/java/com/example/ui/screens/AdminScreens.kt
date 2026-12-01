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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AdminInvite
import com.example.model.AdminLog
import com.example.model.AdminRecord
import com.example.model.SignalCategory
import com.example.model.SignalDirection
import com.example.model.SignalStatus
import com.example.model.TradingSignal
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VipKey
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
import com.example.viewmodel.AdminDashboardStats
import java.text.SimpleDateFormat
import java.util.Locale

private fun String.parseDecimalSafe(): Double? = trim().replace(',', '.').toDoubleOrNull()

@Composable
fun AdminDashboardScreen(
    profile: UserProfile?,
    stats: AdminDashboardStats,
    auditLogs: List<AdminLog>,
    onBack: () -> Unit,
    onCreateSignal: () -> Unit,
    onUserManagement: () -> Unit,
    onVipKeyManagement: () -> Unit,
    onAdminManagement: () -> Unit,
    onMainAdminTransfer: () -> Unit,
    onSettings: () -> Unit
) {
    val isMainAdmin = profile?.parsedRole == UserRole.MAIN_ADMIN
    if (profile?.parsedRole?.isAdminOrAbove != true) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Administrator access required.", style = MaterialTheme.typography.titleLarge, color = CrimsonLoss)
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back") }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(
                title = "Admin Command Console",
                onBack = onBack,
                badgeText = if (isMainAdmin) "MAIN ADMIN OWNER" else "AUTHORIZED ADMIN",
                badgeColor = if (isMainAdmin) RoyalGold else CyberPurple
            )
        }

        // Statistics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Total Users", stats.totalUsers.toString(), NeonBlue, Modifier.weight(1f))
                    StatTile("FREE Users", stats.freeUsers.toString(), ElectricGreen, Modifier.weight(1f))
                    StatTile("VIP Users", stats.vipUsers.toString(), RoyalGold, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Admins", stats.totalAdmins.toString(), CyberPurple, Modifier.weight(1f))
                    StatTile("Active Signals", stats.activeSignals.toString(), ElectricGreen, Modifier.weight(1f))
                    StatTile("Completed", stats.completedSignals.toString(), NeonBlue, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Active FREE", stats.activeFreeSignals.toString(), ElectricGreen, Modifier.weight(1f))
                    StatTile("Active VIP", stats.activeVipSignals.toString(), RoyalGold, Modifier.weight(1f))
                    StatTile("VIP Keys (Exp)", "${stats.totalVipKeys} (${stats.expiredVipKeys})", AmberWarn, Modifier.weight(1f))
                }
            }
        }

        // Actions
        item {
            Text("Administrative Actions", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onCreateSignal,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_create_signal_button"),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricGreen, contentColor = DeepNavy)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create New Signal", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onUserManagement, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Default.Group, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Users")
                }
                OutlinedButton(onClick = onVipKeyManagement, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Default.Key, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("VIP Keys")
                }
            }
            if (isMainAdmin) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onAdminManagement, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Admins")
                    }
                    Button(
                        onClick = onMainAdminTransfer,
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy)
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Transfer Owner", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Global App Settings")
                }
            }
        }

        item { Text("Recent Audit Logs", style = MaterialTheme.typography.titleLarge) }
        if (auditLogs.isEmpty()) {
            item { GlassCard(modifier = Modifier.fillMaxWidth()) { Text("No audit events logged yet.", color = TextSecondary) } }
        } else {
            val recentLogs = auditLogs.take(15)
            itemsIndexed(
                items = recentLogs,
                key = { index, log -> log.id.ifBlank { "audit_$index" } },
                contentType = { _, _ -> "audit_log" }
            ) { _, log ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("${log.action} • ${log.target}", style = MaterialTheme.typography.titleMedium, color = NeonBlue)
                    Text(log.details, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("Actor: ${log.actorEmail}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
        }
        item { DeveloperFooter() }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    GlassCard(accentColor = color, modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
fun SignalEditorScreen(
    existingSignal: TradingSignal?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreate: (String, String, SignalDirection, Double, List<Double?>, Double?, String?, Int?, String?, SignalCategory) -> Unit,
    onUpdate: (TradingSignal, String, String, SignalDirection, Double, List<Double?>, List<Boolean>, Double?, String?, Int?, String?, SignalCategory, SignalStatus) -> Unit,
    onDelete: (TradingSignal) -> Unit
) {
    var coin by remember(existingSignal) { mutableStateOf(existingSignal?.coin ?: "BTC") }
    var pair by remember(existingSignal) { mutableStateOf(existingSignal?.pair ?: "BTCUSDT") }
    var direction by remember(existingSignal) { mutableStateOf(existingSignal?.parsedDirection ?: SignalDirection.LONG) }
    var entryText by remember(existingSignal) { mutableStateOf(existingSignal?.entryPrice?.toString() ?: "") }
    var tp1Text by remember(existingSignal) { mutableStateOf(existingSignal?.tp1?.toString() ?: "") }
    var tp2Text by remember(existingSignal) { mutableStateOf(existingSignal?.tp2?.toString() ?: "") }
    var tp3Text by remember(existingSignal) { mutableStateOf(existingSignal?.tp3?.toString() ?: "") }
    var tp4Text by remember(existingSignal) { mutableStateOf(existingSignal?.tp4?.toString() ?: "") }
    var tp5Text by remember(existingSignal) { mutableStateOf(existingSignal?.tp5?.toString() ?: "") }
    var tp6Text by remember(existingSignal) { mutableStateOf(existingSignal?.tp6?.toString() ?: "") }
    var tp1Hit by remember(existingSignal) { mutableStateOf(existingSignal?.tp1Hit ?: false) }
    var tp2Hit by remember(existingSignal) { mutableStateOf(existingSignal?.tp2Hit ?: false) }
    var tp3Hit by remember(existingSignal) { mutableStateOf(existingSignal?.tp3Hit ?: false) }
    var tp4Hit by remember(existingSignal) { mutableStateOf(existingSignal?.tp4Hit ?: false) }
    var tp5Hit by remember(existingSignal) { mutableStateOf(existingSignal?.tp5Hit ?: false) }
    var tp6Hit by remember(existingSignal) { mutableStateOf(existingSignal?.tp6Hit ?: false) }
    var slText by remember(existingSignal) { mutableStateOf(existingSignal?.sl?.toString() ?: "") }
    var marginText by remember(existingSignal) { mutableStateOf(existingSignal?.margin ?: "") }
    var leverageText by remember(existingSignal) { mutableStateOf(existingSignal?.leverage?.toString() ?: "") }
    var notesText by remember(existingSignal) { mutableStateOf(existingSignal?.notes ?: "") }
    var category by remember(existingSignal) { mutableStateOf(existingSignal?.parsedCategory ?: SignalCategory.FREE) }
    var status by remember(existingSignal) { mutableStateOf(existingSignal?.parsedStatus ?: SignalStatus.ACTIVE) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm && existingSignal != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Signal ${existingSignal.pair}?") },
            text = { Text("Confirm permanent removal of this signal.") },
            confirmButton = {
                Button(
                    onClick = { showDeleteConfirm = false; onDelete(existingSignal) },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonLoss)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(
                title = if (existingSignal == null) "Create Signal" else "Edit Signal",
                onBack = onBack,
                trailingContent = {
                    if (existingSignal != null) {
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Signal", tint = CrimsonLoss)
                        }
                    }
                }
            )
        }

        item {
            GlassCard(accentColor = ElectricGreen, modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = coin,
                        onValueChange = { coin = it.uppercase() },
                        label = { Text("COIN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pair,
                        onValueChange = { pair = it.uppercase() },
                        label = { Text("TRADING PAIR") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Direction (LONG / SHORT)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SignalDirection.entries.forEach { dir ->
                        FilterChip(selected = direction == dir, onClick = { direction = dir }, label = { Text(dir.name) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Visibility (FREE / VIP)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SignalCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.name) })
                    }
                }
                if (existingSignal != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Status", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SignalStatus.entries.forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.name) })
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = entryText,
                    onValueChange = { entryText = it },
                    label = { Text("Entry Price *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("signal_entry_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Take-Profit Targets (All Optional)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                TpRowInput("TP 1", tp1Text, { tp1Text = it }, tp1Hit, { tp1Hit = it }, existingSignal != null)
                TpRowInput("TP 2", tp2Text, { tp2Text = it }, tp2Hit, { tp2Hit = it }, existingSignal != null)
                TpRowInput("TP 3", tp3Text, { tp3Text = it }, tp3Hit, { tp3Hit = it }, existingSignal != null)
                TpRowInput("TP 4", tp4Text, { tp4Text = it }, tp4Hit, { tp4Hit = it }, existingSignal != null)
                TpRowInput("TP 5", tp5Text, { tp5Text = it }, tp5Hit, { tp5Hit = it }, existingSignal != null)
                TpRowInput("TP 6", tp6Text, { tp6Text = it }, tp6Hit, { tp6Hit = it }, existingSignal != null)

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = slText,
                        onValueChange = { slText = it },
                        label = { Text("SL (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = leverageText,
                        onValueChange = { leverageText = it },
                        label = { Text("Leverage (Opt)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = marginText,
                    onValueChange = { marginText = it },
                    label = { Text("MARGIN (Optional, e.g. 5% Isolated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Additional Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                val entryPrice = entryText.parseDecimalSafe() ?: 0.0
                Button(
                    onClick = {
                        val tps = listOf(
                            tp1Text.parseDecimalSafe(), tp2Text.parseDecimalSafe(), tp3Text.parseDecimalSafe(),
                            tp4Text.parseDecimalSafe(), tp5Text.parseDecimalSafe(), tp6Text.parseDecimalSafe()
                        )
                        val sl = slText.parseDecimalSafe()
                        val lev = leverageText.trim().toIntOrNull()
                        if (existingSignal == null) {
                            onCreate(coin, pair, direction, entryPrice, tps, sl, marginText, lev, notesText, category)
                        } else {
                            onUpdate(
                                existingSignal, coin, pair, direction, entryPrice, tps,
                                listOf(tp1Hit, tp2Hit, tp3Hit, tp4Hit, tp5Hit, tp6Hit),
                                sl, marginText, lev, notesText, category, status
                            )
                        }
                    },
                    enabled = !isBusy && coin.isNotBlank() && pair.length >= 3 && entryPrice > 0.0,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_signal_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricGreen, contentColor = DeepNavy)
                ) {
                    Text(if (existingSignal == null) "Publish Signal" else "Save Signal Updates", fontWeight = FontWeight.Bold)
                }
            }
        }
        item { DeveloperFooter() }
    }
}

@Composable
private fun TpRowInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    hit: Boolean,
    onHitChange: (Boolean) -> Unit,
    showHitToggle: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text("$label (Optional)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        if (showHitToggle) {
            Checkbox(checked = hit, onCheckedChange = onHitChange)
            Text("Hit", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun UserManagementScreen(
    users: List<UserProfile>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onGrantVip: (String, Int) -> Unit,
    onRevokeVip: (UserProfile) -> Unit
) {
    var searchEmail by remember { mutableStateOf("") }
    var targetEmail by remember { mutableStateOf("") }
    var daysText by remember { mutableStateOf("30") }

    val filtered = remember(users, searchEmail) {
        val query = searchEmail.trim()
        if (query.isBlank()) users else users.filter { it.email.contains(query, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(title = "User & VIP Management", onBack = onBack)
        }
        item {
            GlassCard(accentColor = RoyalGold, modifier = Modifier.fillMaxWidth()) {
                Text("Grant or Extend VIP by Email", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = targetEmail,
                    onValueChange = { targetEmail = it },
                    label = { Text("User Google Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it },
                    label = { Text("Duration (Days)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onGrantVip(targetEmail, daysText.toIntOrNull() ?: 30) },
                    enabled = !isBusy && targetEmail.contains("@"),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy)
                ) {
                    Text("Grant / Extend VIP", fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            OutlinedTextField(
                value = searchEmail,
                onValueChange = { searchEmail = it },
                placeholder = { Text("Search users by email...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        itemsIndexed(
            items = filtered,
            key = { index, user -> user.uid.ifBlank { "user_${user.email}_$index" } },
            contentType = { _, _ -> "admin_user_row" }
        ) { _, user ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.email, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NeonBadge(text = user.role, color = if (user.hasActiveVip()) RoyalGold else ElectricGreen)
                            if (user.vipRequested) NeonBadge(text = "VIP REQUESTED", color = AmberWarn)
                        }
                    }
                    if (!user.parsedRole.isAdminOrAbove) {
                        Row {
                            TextButton(onClick = { onGrantVip(user.email, 30) }) { Text("+30d", color = RoyalGold) }
                            if (user.vipActive) {
                                TextButton(onClick = { onRevokeVip(user) }) { Text("Revoke", color = CrimsonLoss) }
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
fun VipKeyManagementScreen(
    keys: List<VipKey>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onGenerateKey: (Int, Int, Int, String?) -> Unit,
    onToggleRevoke: (String, Boolean) -> Unit,
    onRenewKey: (String, Int) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var durationDays by remember { mutableStateOf("30") }
    var maxActivations by remember { mutableStateOf("1") }
    var validDays by remember { mutableStateOf("60") }
    var notes by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(title = "VIP Activation Keys", onBack = onBack)
        }
        item {
            GlassCard(accentColor = RoyalGold, modifier = Modifier.fillMaxWidth()) {
                Text("Generate New VIP Key", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationDays,
                        onValueChange = { durationDays = it },
                        label = { Text("VIP Days") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxActivations,
                        onValueChange = { maxActivations = it },
                        label = { Text("Max Uses") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = validDays,
                        onValueChange = { validDays = it },
                        label = { Text("Key Expiry Days") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onGenerateKey(
                            durationDays.toIntOrNull() ?: 30,
                            maxActivations.toIntOrNull() ?: 1,
                            validDays.toIntOrNull() ?: 60,
                            notes.takeIf { it.isNotBlank() }
                        )
                        notes = ""
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy)
                ) {
                    Icon(Icons.Default.Key, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate VIP Key", fontWeight = FontWeight.Bold)
                }
            }
        }
        itemsIndexed(
            items = keys,
            key = { index, key -> key.keyCode.ifBlank { "vip_key_$index" } },
            contentType = { _, _ -> "vip_key_row" }
        ) { _, key ->
            val active = !key.revoked && !key.expired() && key.currentActivations < key.maxActivations
            GlassCard(accentColor = if (active) ElectricGreen else CrimsonLoss, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(key.keyCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${key.durationDays}d VIP • Uses: ${key.currentActivations}/${key.maxActivations} • Expires: ${key.expiresAt?.toDate()?.let { dateFmt.format(it) } ?: "N/A"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(key.keyCode)) }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Key", tint = NeonBlue)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onToggleRevoke(key.keyCode, !key.revoked) }) {
                        Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text(if (key.revoked) "Restore" else "Revoke", color = if (key.revoked) ElectricGreen else CrimsonLoss)
                    }
                    TextButton(onClick = { onRenewKey(key.keyCode, 30) }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("Renew +30d", color = RoyalGold)
                    }
                }
            }
        }
        item { DeveloperFooter() }
    }
}

@Composable
fun AdminManagementScreen(
    profile: UserProfile?,
    admins: List<AdminRecord>,
    invites: List<AdminInvite>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onAddAdmin: (String) -> Unit,
    onRemoveAdmin: (AdminRecord) -> Unit,
    onNavigateTransfer: () -> Unit
) {
    val isMainAdmin = profile?.parsedRole == UserRole.MAIN_ADMIN
    var email by remember { mutableStateOf("") }
    var pendingRemoval by remember { mutableStateOf<AdminRecord?>(null) }

    pendingRemoval?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text("Remove Administrator?") },
            text = { Text("Revoke administrator privileges for ${target.email}?") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRemoval = null
                        onRemoveAdmin(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonLoss)
                ) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { pendingRemoval = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(title = "Administrator Governance", onBack = onBack)
        }
        if (isMainAdmin) {
            item {
                GlassCard(accentColor = CyberPurple, modifier = Modifier.fillMaxWidth()) {
                    Text("Authorize New Administrator (Main Admin Only)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Google Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onAddAdmin(email); email = "" },
                        enabled = !isBusy && email.contains("@"),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberPurple)
                    ) {
                        Text("Add Administrator", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onNavigateTransfer, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Transfer Main Admin Ownership")
                    }
                }
            }
        }
        itemsIndexed(
            items = admins,
            key = { index, admin -> admin.uid.ifBlank { "admin_${admin.email}_$index" } },
            contentType = { _, _ -> "admin_row" }
        ) { _, admin ->
            GlassCard(accentColor = if (admin.mainOwner) RoyalGold else CyberPurple, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(admin.email, style = MaterialTheme.typography.titleMedium)
                        NeonBadge(
                            text = if (admin.mainOwner) "MAIN ADMIN OWNER" else "ADMIN",
                            color = if (admin.mainOwner) RoyalGold else CyberPurple
                        )
                    }
                    if (isMainAdmin && !admin.mainOwner) {
                        IconButton(onClick = { pendingRemoval = admin }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove Admin", tint = CrimsonLoss)
                        }
                    }
                }
            }
        }
        if (invites.isNotEmpty()) {
            item { Text("Pending Verified Invites", style = MaterialTheme.typography.titleMedium) }
            itemsIndexed(
                items = invites,
                key = { index, inv -> inv.email.ifBlank { "invite_$index" } },
                contentType = { _, _ -> "admin_invite_row" }
            ) { _, inv ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(inv.email, style = MaterialTheme.typography.bodyLarge)
                    Text("Awaiting first Google Sign-In", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                }
            }
        }
        item { DeveloperFooter() }
    }
}

@Composable
fun MainAdminTransferScreen(
    profile: UserProfile?,
    admins: List<AdminRecord>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onConfirmTransfer: (AdminRecord) -> Unit
) {
    val isMainAdmin = profile?.parsedRole == UserRole.MAIN_ADMIN
    val eligibleRecipients = admins.filter { !it.mainOwner && it.uid != profile?.uid }
    var selectedAdmin by remember { mutableStateOf<AdminRecord?>(null) }
    var confirmEmailInput by remember { mutableStateOf("") }
    var acknowledgeLoss by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(title = "Main Admin Ownership Transfer", onBack = onBack)
        }

        if (!isMainAdmin) {
            item {
                GlassCard(accentColor = CrimsonLoss, modifier = Modifier.fillMaxWidth()) {
                    Text("Only the active Main Admin Owner can transfer ownership.", color = CrimsonLoss)
                }
            }
            return@LazyColumn
        }

        item {
            GlassCard(accentColor = RoyalGold, modifier = Modifier.fillMaxWidth()) {
                Text("Atomic Ownership Transfer Protocol", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "1. Recipient must already be an authorized Administrator.\n" +
                        "2. This operation executes atomically on Firestore.\n" +
                        "3. Your Main Admin status is permanently revoked immediately after transfer — two Main Admins can never exist simultaneously.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        if (eligibleRecipients.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No eligible Administrators found.", style = MaterialTheme.typography.titleMedium)
                    Text("Add an existing registered user as an Administrator first before transferring Main Admin ownership.", color = TextSecondary)
                }
            }
        } else {
            item { Text("Select Recipient Administrator", style = MaterialTheme.typography.titleMedium) }
            itemsIndexed(
                items = eligibleRecipients,
                key = { index, admin -> admin.uid.ifBlank { "recipient_${admin.email}_$index" } },
                contentType = { _, _ -> "transfer_recipient_row" }
            ) { _, admin ->
                val isSelected = selectedAdmin?.uid == admin.uid
                GlassCard(
                    accentColor = if (isSelected) ElectricGreen else CyberPurple,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { selectedAdmin = admin }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(admin.email, style = MaterialTheme.typography.titleMedium)
                            Text("UID: ${admin.uid}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        if (isSelected) NeonBadge(text = "SELECTED", color = ElectricGreen)
                    }
                }
            }

            selectedAdmin?.let { recipient ->
                item {
                    GlassCard(accentColor = CrimsonLoss, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = confirmEmailInput,
                            onValueChange = { confirmEmailInput = it },
                            label = { Text("Type ${recipient.email} to confirm") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = acknowledgeLoss, onCheckedChange = { acknowledgeLoss = it })
                            Text("I confirm I will lose Main Admin ownership immediately upon transfer.", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onConfirmTransfer(recipient) },
                            enabled = !isBusy && acknowledgeLoss && confirmEmailInput.trim().equals(recipient.email, ignoreCase = true),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonLoss),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Execute Atomic Ownership Transfer", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item { DeveloperFooter() }
    }
}
