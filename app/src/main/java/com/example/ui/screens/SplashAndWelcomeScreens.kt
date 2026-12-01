package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.model.MAIN_ADMIN_BOOTSTRAP_EMAIL
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DeveloperFooter
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.FuturisticBackdrop
import com.example.ui.theme.GlassCard
import com.example.ui.theme.NeonBadge
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val transition = rememberInfiniteTransition(label = "splash_pulse")
    val pulseScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "pulse_scale"
    )

    LaunchedEffect(Unit) {
        var settled = false
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { settled = true },
            onUnauthenticated = { settled = true },
            scope = scope
        )
        delay(1300L)
        if (!settled) {
            delay(1000L)
        }
        onFinished()
    }

    FuturisticBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .scale(pulseScale)
                        .border(
                            width = 2.dp,
                            brush = Brush.sweepGradient(listOf(ElectricGreen, CyberPurple, NeonBlue, ElectricGreen)),
                            shape = CircleShape
                        )
                        .padding(6.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.brand_logo),
                        contentDescription = "Trade Riders Signals Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                NeonBadge(text = "INSTITUTIONAL CRYPTO DESK", color = ElectricGreen)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "TRADE RIDERS SIGNALS",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Real-Time Signals • Live Market Telemetry • Encrypted Bots",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = ElectricGreen,
                    strokeWidth = 2.5.dp
                )
            }
            DeveloperFooter(modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
fun WelcomeScreen(
    onContinueToLogin: () -> Unit
) {
    FuturisticBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Image(
                painter = painterResource(R.drawable.brand_logo),
                contentDescription = "Trade Riders Emblem",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.5.dp, ElectricGreen.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Trade Riders Signals",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Precision crypto market intelligence with verified role access, real-time Binance & Bybit feeds, and testnet-first automated execution.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 520.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WelcomeFeatureCard(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    title = "Live FREE & VIP Signal Desks",
                    subtitle = "Up to 6 dynamic take-profit targets, live market ROI tracking, and real-time status updates.",
                    accent = ElectricGreen
                )
                WelcomeFeatureCard(
                    icon = Icons.Default.Bolt,
                    title = "Binance & Bybit Execution Engine",
                    subtitle = "Trade-only API architecture with testnet validation, leverage guardrails, and instant emergency stop.",
                    accent = NeonBlue
                )
                WelcomeFeatureCard(
                    icon = Icons.Default.Shield,
                    title = "Server-Enforced Zero-Trust RBAC",
                    subtitle = "Google Sign-In authentication, atomic VIP key activation, and Main Admin governance.",
                    accent = CyberPurple
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onContinueToLogin,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("welcome_continue_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricGreen,
                    contentColor = DeepNavy
                )
            ) {
                Text(
                    text = "Launch Trading Terminal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            DeveloperFooter()
        }
    }
}

@Composable
private fun WelcomeFeatureCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color
) {
    GlassCard(accentColor = accent, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(3.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
fun AuthScreen(
    onBackToWelcome: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var logoTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var showAdminRecoveryDialog by remember { mutableStateOf(false) }

    fun triggerGoogleSignIn() {
        errorMessage = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
                errorMessage = "Google Sign-In was cancelled. Tap below to try again."
            }
        )
    }

    BackHandler(enabled = !isLoading) {
        if (showAdminRecoveryDialog) {
            showAdminRecoveryDialog = false
        } else {
            onBackToWelcome()
        }
    }

    if (showAdminRecoveryDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLoading) showAdminRecoveryDialog = false },
            containerColor = DarkCharcoal,
            icon = {
                Icon(
                    Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = RoyalGold,
                    modifier = Modifier.size(34.dp)
                )
            },
            title = {
                Text(
                    text = "Main Admin Recovery",
                    color = RoyalGold,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Main Admin ($MAIN_ADMIN_BOOTSTRAP_EMAIL or current transferred Main Owner) access is verified strictly by Firebase Auth and server governance rules.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "Sign in with your verified Main Admin Google account below to restore full governance and admin access immediately.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Note: If you enabled Email/Password sign-in in Firebase Console and lost your password, reset it via Firebase Console → Authentication → Users.",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonBlue
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAdminRecoveryDialog = false
                        triggerGoogleSignIn()
                    },
                    enabled = !isLoading,
                    modifier = Modifier.testTag("admin_recovery_verify_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = DeepNavy)
                ) {
                    Text("Verify with Google", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAdminRecoveryDialog = false },
                    enabled = !isLoading
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    FuturisticBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .animateContentSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(102.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = !isLoading
                        ) {
                            val now = System.currentTimeMillis()
                            val nextCount = if (now - lastTapMs > 3000L) 1 else logoTapCount + 1
                            lastTapMs = now
                            if (nextCount >= 10) {
                                logoTapCount = 0
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showAdminRecoveryDialog = true
                            } else {
                                logoTapCount = nextCount
                                if (nextCount >= 5) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                        .testTag("auth_logo_tap_target"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.brand_logo),
                        contentDescription = "Trade Riders Signals Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .border(2.dp, ElectricGreen, CircleShape)
                    )
                }
                AnimatedVisibility(visible = logoTapCount in 5..9) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(modifier = Modifier.height(8.dp))
                        NeonBadge(text = "ADMIN RECOVERY: $logoTapCount / 10", color = RoyalGold)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                NeonBadge(text = "GOOGLE IDENTITY VERIFICATION", color = NeonBlue)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Sign In to Trade Riders",
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Authenticate securely with your Google account. New accounts start as FREE tier; VIP keys and Admin roles are verified strictly on the backend.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))

                GlassCard(accentColor = ElectricGreen, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = ElectricGreen)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Three Access Tiers",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("• FREE User: Live Free Signals & Market Feed", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("• VIP Member: Unlock VIP Signals & Trading Bots via VIP Key", style = MaterialTheme.typography.bodyMedium, color = RoyalGold)
                    Text("• Admin / Main Admin: Server-authorized Signal & Key Console", style = MaterialTheme.typography.bodyMedium, color = CyberPurple)
                }

                Spacer(modifier = Modifier.height(12.dp))
                GlassCard(accentColor = NeonBlue, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Account Access & Recovery", style = MaterialTheme.typography.titleSmall, color = NeonBlue)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Google Sign-In is provisioned for instant login and registration. To add Email/Password auth, enable the Email/Password provider in Firebase Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                AnimatedVisibility(visible = errorMessage != null) {
                    Column {
                        Spacer(modifier = Modifier.height(14.dp))
                        GlassCard(accentColor = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = errorMessage ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { triggerGoogleSignIn() },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricGreen,
                        contentColor = DeepNavy
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = DeepNavy,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Sign in with Google",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onBackToWelcome,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TextSecondary.copy(alpha = 0.3f))
                ) {
                    Text("Back to Overview", color = TextSecondary)
                }
            }

            DeveloperFooter()
        }
    }
}
