package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.AdminAndBotRepository
import com.example.data.firebase.TradeRidersRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.reauthenticateWithGoogle
import com.example.data.firebase.signOutUser
import com.example.data.remote.MarketDataRepository
import com.example.model.ExchangeType
import com.example.model.UiState
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminManagementScreen
import com.example.ui.screens.AppSettingsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExchangeConnectionScreen
import com.example.ui.screens.LiveMarketScreen
import com.example.ui.screens.MainAdminTransferScreen
import com.example.ui.screens.MainDashboardScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.SignalDetailsScreen
import com.example.ui.screens.SignalEditorScreen
import com.example.ui.screens.SignalsDeskMode
import com.example.ui.screens.SignalsFeedScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TradingBotConfigScreen
import com.example.ui.screens.TradingBotDashboardScreen
import com.example.ui.screens.TradingHistoryScreen
import com.example.ui.screens.UserManagementScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.screens.VipActivationScreen
import com.example.ui.screens.VipKeyManagementScreen
import com.example.ui.screens.VipUpgradeScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.FuturisticBackdrop
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TradeRidersTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val DASHBOARD = "dashboard"
    const val FREE_SIGNALS = "free_signals"
    const val VIP_SIGNALS = "vip_signals"
    const val SIGNAL_DETAILS = "signal_details/{signalId}"
    const val SIGNAL_HISTORY = "signal_history"
    const val LIVE_MARKET = "live_market"
    const val BOTS_DASHBOARD = "bots_dashboard"
    const val CONNECT_BINANCE = "connect_binance"
    const val CONNECT_BYBIT = "connect_bybit"
    const val BOT_CONFIG = "bot_config/{botId}"
    const val TRADING_HISTORY = "trading_history"
    const val PROFILE = "profile"
    const val VIP_UPGRADE = "vip_upgrade"
    const val VIP_ACTIVATION = "vip_activation"
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val CREATE_SIGNAL = "create_signal"
    const val EDIT_SIGNAL = "edit_signal/{signalId}"
    const val USER_MANAGEMENT = "user_management"
    const val VIP_KEY_MANAGEMENT = "vip_key_management"
    const val ADMIN_MANAGEMENT = "admin_management"
    const val MAIN_ADMIN_TRANSFER = "main_admin_transfer"
    const val SETTINGS = "settings"
    const val NOTIFICATIONS = "notifications"
}

private enum class UnauthStage {
    SPLASH, WELCOME, LOGIN
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            TradeRidersTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var unauthStage by remember { mutableStateOf(UnauthStage.SPLASH) }

    val user = currentUser
    if (user == null) {
        AnimatedContent(
            targetState = unauthStage,
            transitionSpec = {
                fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(180))
            },
            label = "unauth_stage_transition"
        ) { stage ->
            when (stage) {
                UnauthStage.SPLASH -> SplashScreen(
                    onFinished = { unauthStage = UnauthStage.WELCOME }
                )
                UnauthStage.WELCOME -> WelcomeScreen(
                    onContinueToLogin = { unauthStage = UnauthStage.LOGIN }
                )
                UnauthStage.LOGIN -> AuthScreen(
                    onBackToWelcome = { unauthStage = UnauthStage.WELCOME },
                    onAuthSuccess = {}
                )
            }
        }
    } else {
        key(user.uid) {
            AuthenticatedTerminal(
                uid = user.uid,
                email = user.email ?: "",
                displayName = user.displayName ?: "",
                photoUrl = user.photoUrl?.toString(),
                onSignedOut = { unauthStage = UnauthStage.LOGIN }
            )
        }
    }
}

@Composable
private fun AuthenticatedTerminal(
    uid: String,
    email: String,
    displayName: String,
    photoUrl: String?,
    onSignedOut: () -> Unit
) {
    val viewModel: MainViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    coreRepo = TradeRidersRepository(db),
                    adminBotRepo = AdminAndBotRepository(db),
                    marketRepo = MarketDataRepository(),
                    currentUserId = uid,
                    currentUserEmail = email,
                    currentUserName = displayName,
                    currentUserPhotoUrl = photoUrl
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val profile = (userProfileState as? UiState.Success)?.data
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val signalsState by viewModel.signalsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val marketState by viewModel.marketState.collectAsStateWithLifecycle()
    val lastSyncMs by viewModel.lastMarketSyncMs.collectAsStateWithLifecycle()
    val connections by viewModel.exchangeConnections.collectAsStateWithLifecycle()
    val bots by viewModel.tradingBots.collectAsStateWithLifecycle()
    val orders by viewModel.tradingOrders.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminRecords by viewModel.adminRecords.collectAsStateWithLifecycle()
    val adminInvites by viewModel.adminInvites.collectAsStateWithLifecycle()
    val vipKeys by viewModel.vipKeys.collectAsStateWithLifecycle()
    val adminLogs by viewModel.adminLogs.collectAsStateWithLifecycle()
    val adminStats by viewModel.adminStats.collectAsStateWithLifecycle()
    val isBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()
    val reduceAnimations by viewModel.reduceAnimations.collectAsStateWithLifecycle()
    val liveAutoRefresh by viewModel.liveAutoRefresh.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val tabs = remember {
        listOf(
            BottomNavTab(Routes.DASHBOARD, "Home", Icons.Default.Dashboard),
            BottomNavTab(Routes.FREE_SIGNALS, "Free", Icons.AutoMirrored.Filled.ShowChart),
            BottomNavTab(Routes.VIP_SIGNALS, "VIP", Icons.Default.Star),
            BottomNavTab(Routes.BOTS_DASHBOARD, "Bots", Icons.Default.Bolt),
            BottomNavTab(Routes.PROFILE, "Profile", Icons.Default.Person)
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showPrimaryNav = currentRoute in tabs.map { it.route }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun safeNavigate(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    FuturisticBackdrop(reduceAnimations = reduceAnimations) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showPrimaryNav && !useRail) {
                        NavigationBar(
                            containerColor = DarkCharcoal.copy(alpha = 0.96f),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricGreen,
                                        selectedTextColor = ElectricGreen,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                        indicatorColor = ElectricGreen.copy(alpha = 0.14f)
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(innerPadding)
                ) {
                    if (showPrimaryNav && useRail) {
                        NavigationRail(
                            containerColor = DarkCharcoal.copy(alpha = 0.96f),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            tabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentRoute == tab.route,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ElectricGreen,
                                        selectedTextColor = ElectricGreen,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                        indicatorColor = ElectricGreen.copy(alpha = 0.14f)
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .let { if (!showPrimaryNav || useRail) it.navigationBarsPadding() else it }
                            .imePadding()
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.DASHBOARD,
                            enterTransition = {
                                fadeIn(animationSpec = tween(220)) +
                                    slideInHorizontally(animationSpec = tween(220)) { it / 16 }
                            },
                            exitTransition = {
                                fadeOut(animationSpec = tween(180))
                            },
                            popEnterTransition = {
                                fadeIn(animationSpec = tween(220))
                            },
                            popExitTransition = {
                                fadeOut(animationSpec = tween(180)) +
                                    slideOutHorizontally(animationSpec = tween(180)) { it / 16 }
                            }
                        ) {
                            composable(Routes.DASHBOARD) {
                                MainDashboardScreen(
                                    profile = profile,
                                    appSettings = appSettings,
                                    signalsState = signalsState,
                                    marketState = marketState,
                                    unreadNotificationsCount = (notificationsState as? UiState.Success)?.data?.size ?: 0,
                                    reduceAnimations = reduceAnimations,
                                    onNavigateFreeSignals = { navigateTopTab(Routes.FREE_SIGNALS) },
                                    onNavigateVipSignals = { navigateTopTab(Routes.VIP_SIGNALS) },
                                    onNavigateVipActivation = { safeNavigate(Routes.VIP_ACTIVATION) },
                                    onNavigateVipUpgrade = { safeNavigate(Routes.VIP_UPGRADE) },
                                    onNavigateMarkets = { safeNavigate(Routes.LIVE_MARKET) },
                                    onNavigateBots = { navigateTopTab(Routes.BOTS_DASHBOARD) },
                                    onNavigateNotifications = { safeNavigate(Routes.NOTIFICATIONS) },
                                    onNavigateSettings = { safeNavigate(Routes.SETTINGS) },
                                    onNavigateAdmin = { safeNavigate(Routes.ADMIN_DASHBOARD) },
                                    onOpenSignalDetails = { id ->
                                        if (id.isNotBlank()) safeNavigate("signal_details/$id")
                                    },
                                    onRefreshMarkets = { viewModel.refreshLiveMarkets() }
                                )
                            }

                            composable(Routes.FREE_SIGNALS) {
                                SignalsFeedScreen(
                                    mode = SignalsDeskMode.FREE_ONLY,
                                    profile = profile,
                                    signalsState = signalsState,
                                    marketState = marketState,
                                    onOpenSignalDetails = { id ->
                                        if (id.isNotBlank()) safeNavigate("signal_details/$id")
                                    },
                                    onCreateSignal = { safeNavigate(Routes.CREATE_SIGNAL) },
                                    onNavigateVipActivation = { safeNavigate(Routes.VIP_ACTIVATION) },
                                    onNavigateVipUpgrade = { safeNavigate(Routes.VIP_UPGRADE) },
                                    onNavigateHistory = { safeNavigate(Routes.SIGNAL_HISTORY) }
                                )
                            }

                            composable(Routes.VIP_SIGNALS) {
                                SignalsFeedScreen(
                                    mode = SignalsDeskMode.VIP_ONLY,
                                    profile = profile,
                                    signalsState = signalsState,
                                    marketState = marketState,
                                    onOpenSignalDetails = { id ->
                                        if (id.isNotBlank()) safeNavigate("signal_details/$id")
                                    },
                                    onCreateSignal = { safeNavigate(Routes.CREATE_SIGNAL) },
                                    onNavigateVipActivation = { safeNavigate(Routes.VIP_ACTIVATION) },
                                    onNavigateVipUpgrade = { safeNavigate(Routes.VIP_UPGRADE) },
                                    onNavigateHistory = { safeNavigate(Routes.SIGNAL_HISTORY) }
                                )
                            }

                            composable(Routes.SIGNAL_HISTORY) {
                                SignalsFeedScreen(
                                    mode = SignalsDeskMode.HISTORY,
                                    profile = profile,
                                    signalsState = signalsState,
                                    marketState = marketState,
                                    onOpenSignalDetails = { id ->
                                        if (id.isNotBlank()) safeNavigate("signal_details/$id")
                                    },
                                    onCreateSignal = { safeNavigate(Routes.CREATE_SIGNAL) },
                                    onNavigateVipActivation = { safeNavigate(Routes.VIP_ACTIVATION) },
                                    onNavigateVipUpgrade = { safeNavigate(Routes.VIP_UPGRADE) },
                                    onNavigateHistory = {},
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = Routes.SIGNAL_DETAILS,
                                arguments = listOf(navArgument("signalId") { type = NavType.StringType })
                            ) { entry ->
                                val signalId = entry.arguments?.getString("signalId") ?: ""
                                val signal = (signalsState as? UiState.Success)?.data?.firstOrNull { it.id == signalId }
                                val tickers = (marketState as? UiState.Success)?.data.orEmpty()
                                SignalDetailsScreen(
                                    signal = signal,
                                    liveTicker = signal?.let { tickers[it.pair] },
                                    profile = profile,
                                    armedBots = bots.filter { it.enabled && !it.emergencyStopped },
                                    onBack = { navController.popBackStack() },
                                    onEditSignal = { id ->
                                        if (id.isNotBlank()) safeNavigate("edit_signal/$id")
                                    },
                                    onToggleTpHit = viewModel::toggleTpHit,
                                    onUpdateStatus = viewModel::updateSignalStatus,
                                    onDeleteSignal = { sig ->
                                        viewModel.deleteSignal(sig) { navController.popBackStack() }
                                    },
                                    onQueueOnBot = viewModel::queueSignalOnBot
                                )
                            }

                            composable(Routes.LIVE_MARKET) {
                                LiveMarketScreen(
                                    marketState = marketState,
                                    lastSyncMs = lastSyncMs,
                                    onBack = { navController.popBackStack() },
                                    onRefresh = { viewModel.refreshLiveMarkets() }
                                )
                            }

                            composable(Routes.BOTS_DASHBOARD) {
                                TradingBotDashboardScreen(
                                    profile = profile,
                                    connections = connections,
                                    bots = bots,
                                    orders = orders,
                                    onConnectBinance = { safeNavigate(Routes.CONNECT_BINANCE) },
                                    onConnectBybit = { safeNavigate(Routes.CONNECT_BYBIT) },
                                    onConfigureBot = { botId -> safeNavigate("bot_config/${botId ?: "new"}") },
                                    onViewHistory = { safeNavigate(Routes.TRADING_HISTORY) },
                                    onEmergencyStop = viewModel::emergencyStopBots,
                                    onNavigateVipActivation = { safeNavigate(Routes.VIP_ACTIVATION) }
                                )
                            }

                            composable(Routes.CONNECT_BINANCE) {
                                ExchangeConnectionScreen(
                                    exchange = ExchangeType.BINANCE,
                                    connections = connections,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onConnect = { ex, label, key, secret, testnet, tradeOnly, noWithdraw ->
                                        viewModel.connectExchange(ex, label, key, secret, testnet, tradeOnly, noWithdraw) {}
                                    },
                                    onDisconnect = viewModel::disconnectExchange
                                )
                            }

                            composable(Routes.CONNECT_BYBIT) {
                                ExchangeConnectionScreen(
                                    exchange = ExchangeType.BYBIT,
                                    connections = connections,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onConnect = { ex, label, key, secret, testnet, tradeOnly, noWithdraw ->
                                        viewModel.connectExchange(ex, label, key, secret, testnet, tradeOnly, noWithdraw) {}
                                    },
                                    onDisconnect = viewModel::disconnectExchange
                                )
                            }

                            composable(
                                route = Routes.BOT_CONFIG,
                                arguments = listOf(navArgument("botId") { type = NavType.StringType })
                            ) { entry ->
                                val botId = entry.arguments?.getString("botId")
                                val existing = if (botId == "new" || botId == null) null else bots.firstOrNull { it.id == botId }
                                TradingBotConfigScreen(
                                    existingBot = existing,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onSave = { id, ex, pair, dir, size, lev, mode, tpCount, sl, en, consent, testnet ->
                                        viewModel.saveBot(id, ex, pair, dir, size, lev, mode, tpCount, sl, en, consent, testnet) {
                                            navController.popBackStack()
                                        }
                                    }
                                )
                            }

                            composable(Routes.TRADING_HISTORY) {
                                TradingHistoryScreen(
                                    orders = orders,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.PROFILE) {
                                UserProfileScreen(
                                    profile = profile,
                                    onNavigateVipUpgrade = { safeNavigate(Routes.VIP_UPGRADE) },
                                    onNavigateVipActivation = { safeNavigate(Routes.VIP_ACTIVATION) },
                                    onNavigateSignalHistory = { safeNavigate(Routes.SIGNAL_HISTORY) },
                                    onNavigateSettings = { safeNavigate(Routes.SETTINGS) },
                                    onNavigateAdmin = { safeNavigate(Routes.ADMIN_DASHBOARD) },
                                    onLogout = {
                                        signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                                    },
                                    onDeleteAccount = {
                                        viewModel.deleteAccount {
                                            signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                                        }
                                    }
                                )
                            }

                            composable(Routes.VIP_UPGRADE) {
                                VipUpgradeScreen(
                                    profile = profile,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onRequestVip = viewModel::requestVipUpgrade,
                                    onGoToActivation = { safeNavigate(Routes.VIP_ACTIVATION) }
                                )
                            }

                            composable(Routes.VIP_ACTIVATION) {
                                VipActivationScreen(
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onActivateKey = { keyCode ->
                                        viewModel.redeemVipKey(keyCode) { navController.popBackStack() }
                                    }
                                )
                            }

                            composable(Routes.NOTIFICATIONS) {
                                NotificationsScreen(
                                    profile = profile,
                                    notificationsState = notificationsState,
                                    onBack = { navController.popBackStack() },
                                    onBroadcast = viewModel::broadcastNotification
                                )
                            }

                            composable(Routes.SETTINGS) {
                                AppSettingsScreen(
                                    profile = profile,
                                    appSettings = appSettings,
                                    liveAutoRefresh = liveAutoRefresh,
                                    reduceAnimations = reduceAnimations,
                                    onToggleAutoRefresh = viewModel::setLiveAutoRefresh,
                                    onToggleReduceAnimations = viewModel::setReduceAnimations,
                                    onSaveGlobalSettings = viewModel::updateAppSettings,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.ADMIN_DASHBOARD) {
                                AdminDashboardScreen(
                                    profile = profile,
                                    stats = adminStats,
                                    auditLogs = adminLogs,
                                    onBack = { navController.popBackStack() },
                                    onCreateSignal = { safeNavigate(Routes.CREATE_SIGNAL) },
                                    onUserManagement = { safeNavigate(Routes.USER_MANAGEMENT) },
                                    onVipKeyManagement = { safeNavigate(Routes.VIP_KEY_MANAGEMENT) },
                                    onAdminManagement = { safeNavigate(Routes.ADMIN_MANAGEMENT) },
                                    onMainAdminTransfer = { safeNavigate(Routes.MAIN_ADMIN_TRANSFER) },
                                    onSettings = { safeNavigate(Routes.SETTINGS) }
                                )
                            }

                            composable(Routes.CREATE_SIGNAL) {
                                SignalEditorScreen(
                                    existingSignal = null,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onCreate = { coin, pair, dir, entry, tps, sl, margin, lev, notes, cat ->
                                        viewModel.createSignal(coin, pair, dir, entry, tps, sl, margin, lev, notes, cat) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onUpdate = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                                    onDelete = {}
                                )
                            }

                            composable(
                                route = Routes.EDIT_SIGNAL,
                                arguments = listOf(navArgument("signalId") { type = NavType.StringType })
                            ) { entry ->
                                val signalId = entry.arguments?.getString("signalId") ?: ""
                                val sig = (signalsState as? UiState.Success)?.data?.firstOrNull { it.id == signalId }
                                SignalEditorScreen(
                                    existingSignal = sig,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onCreate = { _, _, _, _, _, _, _, _, _, _ -> },
                                    onUpdate = { existing, coin, pair, dir, price, tps, hits, sl, margin, lev, notes, cat, st ->
                                        viewModel.updateSignal(existing, coin, pair, dir, price, tps, hits, sl, margin, lev, notes, cat, st) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onDelete = { target ->
                                        viewModel.deleteSignal(target) {
                                            navController.popBackStack(Routes.DASHBOARD, inclusive = false)
                                        }
                                    }
                                )
                            }

                            composable(Routes.USER_MANAGEMENT) {
                                UserManagementScreen(
                                    users = adminUsers,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onGrantVip = viewModel::grantVipByEmail,
                                    onRevokeVip = viewModel::revokeUserVip
                                )
                            }

                            composable(Routes.VIP_KEY_MANAGEMENT) {
                                VipKeyManagementScreen(
                                    keys = vipKeys,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onGenerateKey = viewModel::generateVipKey,
                                    onToggleRevoke = viewModel::setVipKeyRevoked,
                                    onRenewKey = viewModel::renewVipKey
                                )
                            }

                            composable(Routes.ADMIN_MANAGEMENT) {
                                AdminManagementScreen(
                                    profile = profile,
                                    admins = adminRecords,
                                    invites = adminInvites,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onAddAdmin = viewModel::addAdminByEmail,
                                    onRemoveAdmin = viewModel::removeAdmin,
                                    onNavigateTransfer = { safeNavigate(Routes.MAIN_ADMIN_TRANSFER) }
                                )
                            }

                            composable(Routes.MAIN_ADMIN_TRANSFER) {
                                MainAdminTransferScreen(
                                    profile = profile,
                                    admins = adminRecords,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onConfirmTransfer = { recipient ->
                                        reauthenticateWithGoogle(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onSuccess = {
                                                viewModel.transferMainAdmin(recipient) {
                                                    navController.popBackStack(Routes.DASHBOARD, inclusive = false)
                                                }
                                            },
                                            onError = { msg -> viewModel.showMessage(msg) },
                                            scope = scope
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
