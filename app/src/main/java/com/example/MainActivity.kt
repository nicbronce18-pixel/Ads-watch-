package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AzureMintRepository
import com.example.data.UiState
import com.example.data.authStateFlow
import com.example.data.signOut
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InviteFriendsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.WatchAdsScreen
import com.example.ui.screens.WithdrawScreen
import com.example.ui.theme.AzureIce
import com.example.ui.theme.AzureMintTheme
import com.example.ui.theme.AzurePrimary
import com.example.ui.theme.GlassBackground
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_WATCH_ADS = "watch_ads"
const val ROUTE_WITHDRAW = "withdraw"
const val ROUTE_INVITE = "invite"
const val ROUTE_PROFILE = "profile"
const val ROUTE_NOTIFICATIONS = "notifications"
const val ROUTE_TRANSACTIONS = "transactions"
const val ROUTE_ADMIN = "admin"

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val PrimaryTabs = listOf(
    BottomNavTab(ROUTE_HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavTab(ROUTE_WATCH_ADS, "Earn", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle),
    BottomNavTab(ROUTE_WITHDRAW, "Withdraw", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    BottomNavTab(ROUTE_INVITE, "Invite", Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard),
    BottomNavTab(ROUTE_PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AzureMintTheme {
                AzureMintRoot()
            }
        }
    }
}

@Composable
fun AzureMintRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener reactively transitions to authenticated shell */ })
    } else {
        key(user.uid) {
            AuthenticatedAppShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedAppShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainViewModel(AzureMintRepository(db), currentUserId)
            }
        }
    )

    val profileState by mainViewModel.userProfileState.collectAsStateWithLifecycle()
    val settings by mainViewModel.appSettingsState.collectAsStateWithLifecycle()
    val transactionsState by mainViewModel.transactionsState.collectAsStateWithLifecycle()
    val withdrawalsState by mainViewModel.withdrawalsState.collectAsStateWithLifecycle()
    val referralsState by mainViewModel.referralsState.collectAsStateWithLifecycle()
    val notificationsState by mainViewModel.notificationsState.collectAsStateWithLifecycle()
    val announcementsState by mainViewModel.announcementsState.collectAsStateWithLifecycle()
    val isAdmin by mainViewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by mainViewModel.isBusy.collectAsStateWithLifecycle()
    val feedback by mainViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val celebration by mainViewModel.celebration.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val unreadNotifs = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route ?: ROUTE_HOME
    val showPrimaryNav = PrimaryTabs.any { it.route == currentRoute }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearFeedback()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    GlassBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 680.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail && showPrimaryNav) {
                    NavigationRail(
                        containerColor = Color(0xDEFFFFFF),
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AzurePrimary,
                                    selectedTextColor = AzurePrimary,
                                    indicatorColor = AzureIce,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail && showPrimaryNav) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                NavigationBar(
                                    containerColor = Color(0xECFFFFFF),
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .shadow(
                                            elevation = 16.dp,
                                            shape = RoundedCornerShape(26.dp),
                                            ambientColor = Color(0x33155EEF),
                                            spotColor = Color(0x33155EEF)
                                        )
                                        .clip(RoundedCornerShape(26.dp))
                                        .border(1.2.dp, PureWhite, RoundedCornerShape(26.dp))
                                ) {
                                    PrimaryTabs.forEach { tab ->
                                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = AzurePrimary,
                                                selectedTextColor = AzurePrimary,
                                                indicatorColor = AzureIce,
                                                unselectedIconColor = SlateMuted,
                                                unselectedTextColor = SlateMuted
                                            ),
                                            modifier = Modifier.testTag("bottom_nav_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .let { if (!showPrimaryNav) it.navigationBarsPadding() else it },
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    profileState = profileState,
                                    settings = settings,
                                    transactionsState = transactionsState,
                                    unreadNotificationsCount = unreadNotifs,
                                    todayDateKey = mainViewModel.todayDateKey(),
                                    isAdmin = isAdmin,
                                    onProfileClick = { navigateToTab(ROUTE_PROFILE) },
                                    onNotificationsClick = { navController.navigate(ROUTE_NOTIFICATIONS) },
                                    onWatchAdsClick = { navigateToTab(ROUTE_WATCH_ADS) },
                                    onInviteFriendsClick = { navigateToTab(ROUTE_INVITE) },
                                    onWithdrawClick = { navigateToTab(ROUTE_WITHDRAW) },
                                    onViewAllTransactionsClick = { navController.navigate(ROUTE_TRANSACTIONS) },
                                    onAdminDashboardClick = { navController.navigate(ROUTE_ADMIN) },
                                    onCopyMessage = { mainViewModel.showFeedback(it) }
                                )
                            }

                            composable(ROUTE_WATCH_ADS) {
                                WatchAdsScreen(
                                    profile = profile,
                                    settings = settings,
                                    todayDateKey = mainViewModel.todayDateKey(),
                                    isBusy = isBusy,
                                    celebration = celebration,
                                    onCompleteRewardedAd = { unitId, dur ->
                                        mainViewModel.completeRewardedAd(unitId, dur)
                                    },
                                    onDismissCelebration = { mainViewModel.dismissCelebration() },
                                    onAbortedMessage = { mainViewModel.showFeedback(it) }
                                )
                            }

                            composable(ROUTE_WITHDRAW) {
                                WithdrawScreen(
                                    profile = profile,
                                    settings = settings,
                                    withdrawalsState = withdrawalsState,
                                    isBusy = isBusy,
                                    onSubmitWithdrawal = { method, upi, holder, acc, ifsc, bank, gross, done ->
                                        mainViewModel.submitWithdrawal(
                                            method = method,
                                            upiId = upi,
                                            accountHolderName = holder,
                                            accountNumber = acc,
                                            ifscCode = ifsc,
                                            bankName = bank,
                                            grossAmountRupees = gross,
                                            onSuccess = done
                                        )
                                    }
                                )
                            }

                            composable(ROUTE_INVITE) {
                                InviteFriendsScreen(
                                    profile = profile,
                                    settings = settings,
                                    referralsState = referralsState,
                                    isBusy = isBusy,
                                    onApplyReferralCode = { code, done ->
                                        mainViewModel.applyReferralCode(code, done)
                                    },
                                    onFeedback = { mainViewModel.showFeedback(it) }
                                )
                            }

                            composable(ROUTE_PROFILE) {
                                ProfileScreen(
                                    profile = profile,
                                    settings = settings,
                                    isAdmin = isAdmin,
                                    isBusy = isBusy,
                                    onUpdateProfile = { name, phone, bio, upi ->
                                        mainViewModel.updateProfile(name, phone, bio, upi)
                                    },
                                    onSubmitSupportTicket = { sub, msg, done ->
                                        mainViewModel.submitSupportTicket(sub, msg, done)
                                    },
                                    onOpenTransactions = { navController.navigate(ROUTE_TRANSACTIONS) },
                                    onOpenAdminDashboard = { navController.navigate(ROUTE_ADMIN) },
                                    onLogout = {
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    },
                                    onFeedback = { mainViewModel.showFeedback(it) }
                                )
                            }

                            composable(ROUTE_NOTIFICATIONS) {
                                NotificationsScreen(
                                    notificationsState = notificationsState,
                                    announcementsState = announcementsState,
                                    onMarkRead = { mainViewModel.markNotificationRead(it) },
                                    onMarkAllRead = { mainViewModel.markAllNotificationsRead() },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(ROUTE_TRANSACTIONS) {
                                TransactionsScreen(
                                    profile = profile,
                                    settings = settings,
                                    transactionsState = transactionsState,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(ROUTE_ADMIN) {
                                if (isAdmin) {
                                    val adminVm: AdminViewModel = viewModel(
                                        key = "admin_$currentUserId",
                                        factory = viewModelFactory {
                                            initializer {
                                                val app = checkNotNull(this[APPLICATION_KEY])
                                                val db = FirebaseFirestore.getInstance(
                                                    app.getString(R.string.firestore_database_id)
                                                )
                                                AdminViewModel(AzureMintRepository(db), currentUserId)
                                            }
                                        }
                                    )
                                    val adminFeedback by adminVm.feedback.collectAsStateWithLifecycle()
                                    LaunchedEffect(adminFeedback) {
                                        adminFeedback?.let { msg ->
                                            snackbarHostState.showSnackbar(msg)
                                            adminVm.clearFeedback()
                                        }
                                    }
                                    AdminDashboardScreen(
                                        adminViewModel = adminVm,
                                        onBack = { navController.popBackStack() }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { navController.popBackStack() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
