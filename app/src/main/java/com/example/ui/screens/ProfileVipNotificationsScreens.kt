package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.NotificationAudience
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
import com.example.ui.theme.NeonBadge
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.ScreenTopBar
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun UserProfileScreen(
    profile: UserProfile?,
    onNavigateVipUpgrade: () -> Unit,
    onNavigateVipActivation: () -> Unit,
    onNavigateSignalHistory: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val role = profile?.parsedRole ?: UserRole.FREE
    val hasVip = profile?.hasActiveVip() == true
    val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account Permanently?") },
            text = { Text("Your profile document and Firebase session will be deleted permanently. This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonLoss)
                ) { Text("Delete Account") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(accentColor = if (hasVip) RoyalGold else ElectricGreen, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.brand_logo),
                        contentDescription = "Profile Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(2.dp, if (hasVip) RoyalGold else ElectricGreen, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(profile?.displayName ?: "Trader", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(profile?.email ?: "", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        NeonBadge(text = role.name, color = if (role.isAdminOrAbove) CyberPurple else if (hasVip) RoyalGold else ElectricGreen)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = when {
                        role.isAdminOrAbove -> "Administrator Privileges Active"
                        hasVip -> "VIP Active until: ${profile.vipExpiry?.toDate()?.let { dateFmt.format(it) } ?: "Unlimited"}"
                        else -> "Account Tier: FREE (Upgrade with a VIP Activation Key)"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        if (!hasVip) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onNavigateVipActivation,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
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
                        Text("Upgrade Info")
                    }
                }
            }
        }

        if (role.isAdminOrAbove) {
            item {
                Button(
                    onClick = onNavigateAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPurple)
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Admin Console", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onNavigateSignalHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.History, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Signal History")
            }
        }

        item {
            OutlinedButton(
                onClick = onNavigateSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Application Settings")
            }
        }

        item {
            Button(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("logout_button"),
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue.copy(alpha = 0.2f), contentColor = NeonBlue),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", fontWeight = FontWeight.SemiBold)
            }
        }

        item {
            TextButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null, tint = CrimsonLoss)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Account", color = CrimsonLoss)
            }
        }

        item { DeveloperFooter() }
    }
}

@Composable
fun VipUpgradeScreen(
    profile: UserProfile?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onRequestVip: () -> Unit,
    onGoToActivation: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(title = "Upgrade to VIP Access", onBack = onBack)
        }
        item {
            GlassCard(accentColor = RoyalGold, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = RoyalGold)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Trade Riders VIP Desk", style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                listOf(
                    "All high-conviction VIP LONG/SHORT signals",
                    "Real-time TP1–TP6 target hit notifications",
                    "Binance & Bybit automated bot configuration",
                    "Complete VIP signal history & ROI tracking"
                ).forEach { benefit ->
                    Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ElectricGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(benefit, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onGoToActivation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy)
                ) {
                    Icon(Icons.Default.Key, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("I Have a VIP Activation Key", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRequestVip,
                    enabled = !isBusy && profile?.vipRequested != true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        if (profile?.vipRequested == true) "VIP Request Pending Admin Review"
                        else "Request VIP Access from Admin"
                    )
                }
            }
        }
        item { DeveloperFooter() }
    }
}

@Composable
fun VipActivationScreen(
    isBusy: Boolean,
    onBack: () -> Unit,
    onActivateKey: (String) -> Unit
) {
    var keyCode by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(title = "VIP Key Activation", onBack = onBack)
        }
        item {
            GlassCard(accentColor = RoyalGold, modifier = Modifier.fillMaxWidth()) {
                Text("Enter Your Unique VIP Key", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Keys are validated atomically on the server for expiration, revocation status, and activation limits.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = keyCode,
                    onValueChange = { keyCode = it.uppercase() },
                    label = { Text("VIP Key (e.g. TRS-VIP-XXXX-XXXX)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vip_key_input")
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { onActivateKey(keyCode) },
                    enabled = !isBusy && keyCode.trim().length >= 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("activate_vip_submit_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy)
                ) {
                    Icon(Icons.Default.Key, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verify & Activate VIP", fontWeight = FontWeight.Bold)
                }
            }
        }
        item { DeveloperFooter() }
    }
}

@Composable
fun NotificationsScreen(
    profile: UserProfile?,
    notificationsState: UiState<List<AppNotification>>,
    onBack: () -> Unit,
    onBroadcast: (String, String, NotificationAudience) -> Unit
) {
    val isAdmin = profile?.parsedRole?.isAdminOrAbove == true
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf(NotificationAudience.ALL) }
    val dateFmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(title = "Notifications & Alerts", onBack = onBack)
        }

        if (isAdmin) {
            item {
                GlassCard(accentColor = CyberPurple, modifier = Modifier.fillMaxWidth()) {
                    Text("Broadcast Announcement", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Alert Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Message") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NotificationAudience.entries.forEach { aud ->
                            FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text(aud.name) })
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onBroadcast(title, body, audience)
                            title = ""
                            body = ""
                        },
                        enabled = title.isNotBlank() && body.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Notification")
                    }
                }
            }
        }

        when (notificationsState) {
            is UiState.Loading -> {
                item { GlassCard(modifier = Modifier.fillMaxWidth()) { Text("Loading alerts...", color = TextSecondary) } }
            }
            is UiState.Error -> {
                item {
                    GlassCard(accentColor = CrimsonLoss, modifier = Modifier.fillMaxWidth()) {
                        Text(notificationsState.message, color = CrimsonLoss)
                    }
                }
            }
            is UiState.Success -> {
                if (notificationsState.data.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Default.Notifications,
                            title = "No Alerts Yet",
                            subtitle = "Signal alerts, target hits, and VIP announcements will appear here automatically.",
                            accentColor = NeonBlue
                        )
                    }
                } else {
                    itemsIndexed(
                        items = notificationsState.data,
                        key = { index, notif -> notif.id.ifBlank { "notif_$index" } },
                        contentType = { _, _ -> "notification_card" }
                    ) { _, notif ->
                        GlassCard(
                            accentColor = if (notif.targetAudience == "VIP") RoyalGold else NeonBlue,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                NeonBadge(text = notif.type, color = NeonBlue)
                                NeonBadge(text = notif.targetAudience, color = if (notif.targetAudience == "VIP") RoyalGold else ElectricGreen)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(notif.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(notif.body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                notif.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
        item { DeveloperFooter() }
    }
}

@Composable
fun AppSettingsScreen(
    profile: UserProfile?,
    appSettings: AppSettings,
    liveAutoRefresh: Boolean,
    reduceAnimations: Boolean,
    onToggleAutoRefresh: (Boolean) -> Unit,
    onToggleReduceAnimations: (Boolean) -> Unit,
    onSaveGlobalSettings: (Boolean, Boolean, Boolean, Boolean, Boolean, String) -> Unit,
    onBack: () -> Unit
) {
    val isMainAdmin = profile?.parsedRole == UserRole.MAIN_ADMIN
    var maintenanceMode by remember(appSettings) { mutableStateOf(appSettings.maintenanceMode) }
    var freeEnabled by remember(appSettings) { mutableStateOf(appSettings.freeSignalsEnabled) }
    var vipEnabled by remember(appSettings) { mutableStateOf(appSettings.vipSignalsEnabled) }
    var botsEnabled by remember(appSettings) { mutableStateOf(appSettings.tradingBotsEnabled) }
    var defaultTestnet by remember(appSettings) { mutableStateOf(appSettings.defaultExchangeTestnet) }
    var banner by remember(appSettings) { mutableStateOf(appSettings.announcementBanner) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTopBar(title = "Application Settings", onBack = onBack)
        }

        item {
            GlassCard(accentColor = ElectricGreen, modifier = Modifier.fillMaxWidth()) {
                Text("Performance & Telemetry", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-Refresh Live Market Prices", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = liveAutoRefresh, onCheckedChange = onToggleAutoRefresh)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Battery Saver (Reduced Animations)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reduceAnimations, onCheckedChange = onToggleReduceAnimations)
                }
            }
        }

        if (isMainAdmin) {
            item {
                GlassCard(accentColor = RoyalGold, modifier = Modifier.fillMaxWidth()) {
                    Text("Main Admin Global Governance", style = MaterialTheme.typography.titleMedium, color = RoyalGold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Maintenance Mode")
                        Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("FREE Signals Desk Enabled")
                        Switch(checked = freeEnabled, onCheckedChange = { freeEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("VIP Signals Desk Enabled")
                        Switch(checked = vipEnabled, onCheckedChange = { vipEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Trading Bots Enabled")
                        Switch(checked = botsEnabled, onCheckedChange = { botsEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Default Exchange Testnet Mode")
                        Switch(checked = defaultTestnet, onCheckedChange = { defaultTestnet = it })
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = banner,
                        onValueChange = { banner = it },
                        label = { Text("Global Announcement Banner") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onSaveGlobalSettings(maintenanceMode, freeEnabled, vipEnabled, botsEnabled, defaultTestnet, banner)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy)
                    ) {
                        Text("Save Global Settings", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Build & Verification Info", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Package: com.anugaofc.fastxtrade", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("Main Owner: ${appSettings.mainAdminEmail}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("Release distribution is verified via Google Play App Signing when published to Play Console.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            }
        }

        item { DeveloperFooter() }
    }
}
