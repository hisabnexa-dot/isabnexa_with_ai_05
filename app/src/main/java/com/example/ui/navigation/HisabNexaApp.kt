package com.example.ui.navigation

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.core.model.ExpenseDto
import com.example.core.model.InvoiceDto
import com.example.core.model.NotificationDto
import com.example.core.model.StockEntryVoucherDto
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.core.util.L10n
import com.example.core.config.UserPreferences
import com.example.ui.components.ActivityNotificationsDialog
import com.example.ui.components.AdminNoticePopupDialog
import com.example.ui.components.AiActionTopNotificationBanner
import com.example.ui.components.ExpenseDetailPopupDialog
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.ServerNoticeDetailDialog
import com.example.ui.components.ShopLogoImage
import com.example.ui.components.SyncIconButton
import com.example.ui.components.VoiceAssistantBottomPopup
import com.example.ui.components.VoiceAssistantSideButton
import com.example.ui.screens.auth.*
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.finance.*
import com.example.ui.screens.inventory.*
import com.example.ui.screens.khata.*
import com.example.ui.screens.pos.*
import com.example.ui.screens.reports.ReportsScreen
import com.example.ui.screens.settings.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuthGateState
import com.example.ui.viewmodel.HisabNexaUiState
import com.example.ui.viewmodel.HisabNexaViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable sealed interface HisabRoute {
    @Serializable data object Dashboard : HisabRoute
    @Serializable data object Khata : HisabRoute
    @Serializable data object Customers : HisabRoute
    @Serializable data object DueCustomers : HisabRoute
    @Serializable data object Suppliers : HisabRoute
    @Serializable data object Products : HisabRoute
    @Serializable data object Sales : HisabRoute
    @Serializable data object SalesReport : HisabRoute
    @Serializable data object Purchases : HisabRoute
    @Serializable data object Inventory : HisabRoute
    @Serializable data object StockReport : HisabRoute
    @Serializable data object Expenses : HisabRoute
    @Serializable data object CashLedger : HisabRoute
    @Serializable data object Payments : HisabRoute
    @Serializable data class Invoices(val initialTab: Int = 0) : HisabRoute
    @Serializable data object Reports : HisabRoute
    @Serializable data object Notifications : HisabRoute
    @Serializable data object Subscription : HisabRoute
    @Serializable data object Settings : HisabRoute
    @Serializable data object SuperAdmin : HisabRoute
}

private data class NavMenuItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val route: HisabRoute,
    val badgeCount: Int = 0
)

@Composable
fun HisabNexaRoot(vm: HisabNexaViewModel) {
    val state by vm.uiState.collectAsState()
    val userPrefs by vm.userPrefs.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message, state.error) {
        val msg = state.error ?: state.message
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearFeedback()
        }
    }

    HisabNexaTheme(
        darkTheme = userPrefs.isDarkMode,
        accentPreset = userPrefs.accentPreset,
        isBangla = userPrefs.languageCode == "bn"
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                when {
                    state.gateState == AuthGateState.LOADING ->
                        SplashLoadingScreen(languageCode = userPrefs.languageCode)
                    state.showAdminPortal -> AdminLoginSetupScreen(
                        state = state,
                        languageCode = userPrefs.languageCode,
                        onAdminSetup = { email, pwd, confirm -> vm.adminFirstTimeSetup(email, pwd, confirm) },
                        onAdminSignIn = { email, pwd -> vm.adminSignIn(email, pwd) },
                        onRetryStatusCheck = { vm.refreshAdminInitializationStatus() },
                        onBack = { vm.closeAdminPortal() }
                    )
                    state.gateState == AuthGateState.UNAUTHENTICATED -> AuthScreen(
                        state = state,
                        languageCode = userPrefs.languageCode,
                        onToggleLanguage = { vm.setLanguage(it) },
                        onSignIn = { phone, p -> vm.signIn(phone, p) },
                        onSignUp = { name, phone, p -> vm.signUp(name, phone, p) },
                        onOpenAdminLogin = { vm.openAdminPortal() }
                    )
                    state.gateState == AuthGateState.NEEDS_BUSINESS_SETUP -> BusinessOnboardingScreen(
                        state = state,
                        languageCode = userPrefs.languageCode,
                        onToggleLanguage = { vm.setLanguage(it) },
                        onCreateBusiness = { n, p, a -> vm.registerBusiness(n, p, a) },
                        onLogout = { vm.logout() }
                    )
                    state.gateState == AuthGateState.SUBSCRIPTION_GATE -> SubscriptionGateScreen(
                        state = state,
                        languageCode = userPrefs.languageCode,
                        onToggleLanguage = { vm.setLanguage(it) },
                        onSubmitPayment = { m, s, t, r -> vm.submitSubscriptionPayment(m, s, t, r) },
                        onRequestRenewal = { note -> vm.requestSubscriptionRenewal(note) },
                        onDismissNotice = { id -> vm.dismissNoticePopup(id) },
                        onRefresh = { vm.loadAccountContext() },
                        onLogout = { vm.logout() }
                    )
                    state.gateState == AuthGateState.READY && state.profile?.systemRole == "super_admin" ->
                        AdminPanelShell(vm = vm, state = state)
                    else -> MainBusinessShell(vm = vm, state = state)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminPanelShell(vm: HisabNexaViewModel, state: HisabNexaUiState) {
    val userPrefs by vm.userPrefs.collectAsState()
    val t = L10n.of(userPrefs.languageCode)
    val isDark = userPrefs.isDarkMode
    val headerBg = if (isDark) Color(0xFF0E0E0E) else Color.White
    val headerInk = if (isDark) Color.White else Color(0xFF111111)
    val headerBorder = if (isDark) Color(0xFF2B2B2B) else Color(0xFFE0E0E0)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
            }
        }
    }

    Scaffold(
        containerColor = if (isDark) Color(0xFF0A0A0A) else Color(0xFFF5F5F5),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(headerBg)) {
                TopAppBar(
                    expandedHeight = 40.dp,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = headerBg,
                        titleContentColor = headerInk,
                        actionIconContentColor = headerInk
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hisabnexa_logo),
                                contentDescription = "HisabNexa",
                                modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Text(
                                text = t.adminTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = headerInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { vm.setLanguage(if (userPrefs.languageCode == "bn") "en" else "bn") }) {
                            Icon(Icons.Rounded.Translate, contentDescription = t.languageLabel, tint = headerInk, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { vm.toggleDarkMode(!userPrefs.isDarkMode) }) {
                            Icon(
                                if (userPrefs.isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = t.darkModeLabel,
                                tint = headerInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = headerBorder)
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            SuperAdminScreen(
                vm = vm,
                state = state,
                languageCode = userPrefs.languageCode,
                onLogout = { vm.logout() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainBusinessShell(vm: HisabNexaViewModel, state: HisabNexaUiState) {
    val context = LocalContext.current
    val userPrefs by vm.userPrefs.collectAsState()
    val voiceState by vm.voiceState.collectAsState()
    val t = L10n.of(userPrefs.languageCode)
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showVoicePopup by remember { mutableStateOf(false) }
    var showGlobalAddStockDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var openedAiInvoice by remember { mutableStateOf<InvoiceDto?>(null) }
    var openedAiStockVoucher by remember { mutableStateOf<StockEntryVoucherDto?>(null) }
    var openedExpenseDetail by remember { mutableStateOf<Pair<ExpenseDto, String>?>(null) }
    var openedServerNotice by remember { mutableStateOf<NotificationDto?>(null) }
    var isPosCheckoutActive by remember { mutableStateOf(false) }
    val totalUnreadAlerts = remember(state.unreadActivityCount, state.notifications) {
        state.unreadActivityCount + state.notifications.count { !it.isRead }
    }

    val caps = state.capabilities
    val isSalesman = caps.roleId == "sales_staff"

    val menuItems = remember(caps, state.profile, userPrefs.languageCode) {
        buildList {
            add(NavMenuItem("dashboard", t.dashboard, Icons.Rounded.Dashboard, HisabRoute.Dashboard))
            if (caps.canAccessSales) {
                add(NavMenuItem("sales", t.salesPos, Icons.Rounded.ShoppingBag, HisabRoute.Sales))
            }
            if (caps.canViewFinancialReports) {
                add(
                    NavMenuItem(
                        "sales_report",
                        if (userPrefs.languageCode == "bn") "বিক্রির রিপোর্ট" else "Sales Report",
                        Icons.Rounded.Summarize,
                        HisabRoute.SalesReport
                    )
                )
            }
            if (caps.canViewStock) {
                add(NavMenuItem("products", t.products, Icons.Rounded.Inventory2, HisabRoute.Products))
            }
            if (caps.canViewDueKhata) {
                add(NavMenuItem("customers", t.customers, Icons.Rounded.Groups, HisabRoute.Customers))
            }
            if (caps.canViewInvoices || caps.canViewStockInvoices) {
                val initTab = if (caps.canViewInvoices) 0 else 1
                add(NavMenuItem("invoices", t.invoices, Icons.Rounded.ReceiptLong, HisabRoute.Invoices(initTab)))
            }
            if (caps.canViewCashLedger) {
                add(NavMenuItem("khata", t.hisabKhata, Icons.Rounded.MenuBook, HisabRoute.Khata))
                add(
                    NavMenuItem(
                        "cash_ledger",
                        if (userPrefs.languageCode == "bn") "ক্যাশ ও ব্যাংক জমা" else "Cash & Bank",
                        Icons.Rounded.AccountBalance,
                        HisabRoute.CashLedger
                    )
                )
            }
            if (caps.canManagePurchases) {
                add(NavMenuItem("suppliers", t.suppliers, Icons.Rounded.LocalShipping, HisabRoute.Suppliers))
                add(NavMenuItem("purchases", t.purchases, Icons.Rounded.ShoppingCart, HisabRoute.Purchases))
            }
            if (caps.canViewStock || caps.canManageInventory) {
                add(NavMenuItem("inventory", t.inventory, Icons.Rounded.Warehouse, HisabRoute.Inventory))
            }
            if (caps.canViewStock) {
                add(
                    NavMenuItem(
                        "stock_report",
                        if (userPrefs.languageCode == "bn") "স্টক রিপোর্ট" else "Stock Report",
                        Icons.Rounded.FactCheck,
                        HisabRoute.StockReport
                    )
                )
            }
            if (caps.canManageExpenses) {
                add(NavMenuItem("expenses", t.expensesIncome, Icons.Rounded.AccountBalanceWallet, HisabRoute.Expenses))
            }
            if (caps.canViewCashLedger || caps.canViewDueKhata) {
                add(NavMenuItem("payments", t.payments, Icons.Rounded.Payments, HisabRoute.Payments))
            }
            if (caps.canViewFinancialReports) {
                add(NavMenuItem("reports", t.reports, Icons.Rounded.BarChart, HisabRoute.Reports))
            }
            if (!isSalesman) {
                add(NavMenuItem("subscription", t.subscription, Icons.Rounded.VerifiedUser, HisabRoute.Subscription))
            }
            add(NavMenuItem("settings", t.settings, Icons.Rounded.Settings, HisabRoute.Settings))
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRouteName = backStackEntry?.destination?.route.orEmpty()
    val isDashboard = currentRouteName.contains("Dashboard") || currentRouteName.isBlank()
    val isSalesReport = currentRouteName.contains("SalesReport")
    val isSalesPage = currentRouteName.contains("Sales") && !isSalesReport
    val isBn = userPrefs.languageCode == "bn"
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                    !userPrefs.isDarkMode && !isDashboard && !isSalesReport
            }
        }
    }

    fun openDialer(phone: String) {
        val clean = phone.trim().replace(" ", "")
        if (clean.isBlank()) return
        runCatching {
            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(clean)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(dialIntent)
        }
    }

    fun navigateTo(route: HisabRoute) {
        if (currentRouteName.contains(route::class.simpleName.orEmpty()) && route !is HisabRoute.Invoices) {
            return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = false }
            launchSingleTop = true
            restoreState = false
        }
    }

    fun navigateByKey(key: String) {
        val caps = state.capabilities
        val explicit = when (key) {
            "invoices" -> when {
                caps.canViewInvoices -> HisabRoute.Invoices(0)
                caps.canViewStockInvoices -> HisabRoute.Invoices(1)
                else -> null
            }
            "invoices_sales" -> if (caps.canViewInvoices) HisabRoute.Invoices(0) else null
            "invoices_stock" -> if (caps.canViewStockInvoices) HisabRoute.Invoices(1) else null
            "sales_report" -> if (caps.canViewFinancialReports) HisabRoute.SalesReport else null
            "stock_report" -> if (caps.canViewStock) HisabRoute.StockReport else null
            "due_customers", "due_list" -> if (caps.canViewDueKhata) HisabRoute.DueCustomers else null
            "cash_ledger", "cash" -> if (caps.canViewCashLedger) HisabRoute.CashLedger else null
            else -> null
        }
        val match = explicit ?: menuItems.firstOrNull { it.key == key }?.route ?: return
        navigateTo(match)
    }

    fun openAddProductFromAnywhere() {
        if (!state.capabilities.canManageInventory) return
        showGlobalAddStockDialog = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                DeepBlueSidebar(
                    brandTitle = t.brandShort,
                    businessName = state.activeBusiness?.name ?: t.brandShort,
                    businessLogoUrl = state.activeBusiness?.logoUrl,
                    logoVersion = state.logoVersion,
                    items = menuItems,
                    currentRouteName = currentRouteName,
                    onSelect = { navigateTo(it.route) },
                    modifier = Modifier.width(250.dp).fillMaxHeight()
                )
                Scaffold(
                    modifier = Modifier.weight(1f),
                    topBar = {
                        if (isDashboard) {
                            TopAppBar(
                                expandedHeight = 56.dp,
                                title = { Text(state.activeBusiness?.name ?: t.brandShort, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
                                actions = {
                                    SyncIconButton(
                                        isSyncing = state.isSyncingStock,
                                        onClick = { vm.manualSyncFromServer() },
                                        contentDescription = if (isBn) "সিঙ্ক করুন" else "Sync",
                                        testTag = "topbar_sync_btn_wide"
                                    )
                                    NotificationBellButton(
                                        unreadCount = totalUnreadAlerts,
                                        onClick = {
                                            showNotificationsDialog = true
                                            vm.markAllActivityAlertsRead()
                                        },
                                        contentDescription = if (isBn) "নোটিফিকেশন" else "Notifications",
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        iconTint = PrimaryBlue,
                                        languageCode = userPrefs.languageCode,
                                        testTag = "topbar_notifications_btn_wide"
                                    )
                                    if (caps.canChangeLanguage) {
                                        TextButton(onClick = { vm.setLanguage(if (userPrefs.languageCode == "bn") "en" else "bn") }) {
                                            Text(if (userPrefs.languageCode == "bn") "EN" else "বাংলা", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (caps.canChangeTheme) {
                                        IconButton(onClick = { vm.toggleDarkMode(!userPrefs.isDarkMode) }) {
                                            Icon(if (userPrefs.isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, contentDescription = t.darkModeLabel)
                                        }
                                    }
                                }
                            )
                        }
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = if (isSalesReport) 0.dp else padding.calculateTopPadding(),
                                bottom = padding.calculateBottomPadding()
                            )
                            .imePadding()
                    ) {
                        AppNavHost(
                            navController = navController,
                            vm = vm,
                            state = state,
                            userPrefs = userPrefs,
                            languageCode = userPrefs.languageCode,
                            onNavigateByKey = ::navigateByKey,
                            onAddProductClick = ::openAddProductFromAnywhere,
                            onPosCheckoutModeChanged = { isPosCheckoutActive = it },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!isSalesPage) {
                            VoiceAssistantSideButton(
                                languageCode = userPrefs.languageCode,
                                onClick = { showVoicePopup = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 16.dp, bottom = 16.dp)
                            )
                        }
                    }
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = drawerState.isOpen,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = DeepNavy,
                        drawerContentColor = Color.White,
                        modifier = Modifier.width(280.dp)
                    ) {
                        DeepBlueSidebar(
                            brandTitle = t.brandShort,
                            businessName = state.activeBusiness?.name ?: t.brandShort,
                            businessLogoUrl = state.activeBusiness?.logoUrl,
                            logoVersion = state.logoVersion,
                            items = menuItems,
                            currentRouteName = currentRouteName,
                            onSelect = {
                                scope.launch { drawerState.close() }
                                navigateTo(it.route)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            ) {
                Scaffold(
                    topBar = {
                        if (isDashboard) {
                            val shopName = state.activeBusiness?.name?.ifBlank { t.brandShort } ?: t.brandShort
                            val shopLogo = state.activeBusiness?.logoUrl
                            val shopPhone = state.activeBusiness?.phone?.trim().orEmpty()

                            Surface(
                                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                                color = Color.Transparent,
                                shadowElevation = 6.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(PrimaryBlue)
                                        .statusBarsPadding()
                                ) {
                                    // Compact Single Row: Shop Logo + Smaller Shop Name & Phone + Sync + Lang + Settings
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { scope.launch { drawerState.open() } }
                                                .padding(vertical = 4.dp, horizontal = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.White.copy(alpha = 0.14f))
                                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                ShopLogoImage(
                                                    logoUrl = shopLogo,
                                                    logoVersion = state.logoVersion,
                                                    contentDescription = shopName,
                                                    fallbackIcon = Icons.Rounded.Storefront,
                                                    fallbackIconTint = SkyBlue,
                                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(0.dp)
                                            ) {
                                                Text(
                                                    text = shopName,
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontSize = 15.sp,
                                                        lineHeight = 18.sp
                                                    ),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (shopPhone.isNotBlank()) {
                                                    Text(
                                                        text = DateUtils.localizeDigits(shopPhone, userPrefs.languageCode),
                                                        color = Color.White.copy(alpha = 0.86f),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.5.sp,
                                                            lineHeight = 13.sp
                                                        ),
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            SyncIconButton(
                                                isSyncing = state.isSyncingStock,
                                                onClick = { vm.manualSyncFromServer() },
                                                contentDescription = if (isBn) "সিঙ্ক করুন" else "Sync",
                                                containerColor = Color.White,
                                                iconTint = RoyalBlue,
                                                borderColor = null,
                                                testTag = "topbar_sync_btn"
                                            )

                                            if (caps.canChangeLanguage) {
                                                Surface(
                                                    onClick = { vm.setLanguage(if (isBn) "en" else "bn") },
                                                    shape = RoundedCornerShape(50),
                                                    color = Color.White,
                                                    modifier = Modifier.heightIn(min = 34.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Translate,
                                                            contentDescription = t.languageLabel,
                                                            tint = RoyalBlue,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = if (isBn) "EN" else "বাংলা",
                                                            color = PrimaryBlue,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            NotificationBellButton(
                                                unreadCount = totalUnreadAlerts,
                                                onClick = {
                                                    showNotificationsDialog = true
                                                    vm.markAllActivityAlertsRead()
                                                },
                                                contentDescription = if (isBn) "নোটিফিকেশন" else "Notifications",
                                                containerColor = Color.White,
                                                iconTint = RoyalBlue,
                                                languageCode = userPrefs.languageCode,
                                                testTag = "topbar_notifications_btn"
                                            )

                                            IconButton(onClick = { navigateTo(HisabRoute.Settings) }) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Settings,
                                                        contentDescription = t.settings,
                                                        tint = RoyalBlue,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (!(isSalesPage && isPosCheckoutActive)) {
                        val dashSelected = currentRouteName.contains("Dashboard")
                        val sellSelected = currentRouteName.contains("Sales") && !currentRouteName.contains("SalesReport")
                        val prodSelected = currentRouteName.contains("Products") || currentRouteName.contains("Inventory")

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 10.dp,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .height(64.dp)
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. হোম (Home — instant switch, no auto-sync lag)
                                BottomBarSlotItem(
                                    selected = dashSelected,
                                    icon = Icons.Rounded.Home,
                                    label = if (isBn) "হোম" else "Home",
                                    onClick = { navigateTo(HisabRoute.Dashboard) },
                                    modifier = Modifier.weight(1f)
                                )
                                // 2. বিক্রি (Sell) — gated by canAccessSales
                                if (caps.canAccessSales) {
                                    BottomBarSlotItem(
                                        selected = sellSelected,
                                        icon = Icons.Rounded.PointOfSale,
                                        label = t.sell,
                                        onClick = { navigateTo(HisabRoute.Sales) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                                // 3. Centered '+' Action Button — completely level with all nav items
                                if (caps.canManageInventory) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            onClick = { openAddProductFromAnywhere() },
                                            shape = CircleShape,
                                            color = PrimaryBlue,
                                            shadowElevation = 4.dp,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("bottom_add_stock_fab")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(PrimaryBlue),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = t.addProduct,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                // 4. স্টক (Stock / Products — gated by canViewStock)
                                if (caps.canViewStock) {
                                    BottomBarSlotItem(
                                        selected = prodSelected,
                                        icon = Icons.Rounded.Inventory2,
                                        label = if (isBn) "স্টক" else "Stock",
                                        onClick = { navigateTo(HisabRoute.Products) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                                // 5. আরও (More -> Drawer)
                                BottomBarSlotItem(
                                    selected = drawerState.isOpen,
                                    icon = Icons.Rounded.Menu,
                                    label = if (isBn) "আরও" else "More",
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        }
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = if (isSalesReport) 0.dp else padding.calculateTopPadding(),
                                bottom = padding.calculateBottomPadding()
                            )
                            .imePadding()
                    ) {
                        AppNavHost(
                            navController = navController,
                            vm = vm,
                            state = state,
                            userPrefs = userPrefs,
                            languageCode = userPrefs.languageCode,
                            onNavigateByKey = ::navigateByKey,
                            onAddProductClick = ::openAddProductFromAnywhere,
                            onPosCheckoutModeChanged = { isPosCheckoutActive = it },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!isSalesPage) {
                            VoiceAssistantSideButton(
                                languageCode = userPrefs.languageCode,
                                onClick = { showVoicePopup = true },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 16.dp, bottom = 14.dp)
                            )
                        }
                    }
                }
            }
        }

        LaunchedEffect(Unit) {
            vm.prewarmVoiceAi()
        }

        LaunchedEffect(showVoicePopup) {
            if (showVoicePopup) {
                vm.prewarmVoiceAi()
            }
        }

        val todaySalesList = remember(state.sales, state.selectedDateKey) {
            state.sales.filter { com.example.core.util.DateUtils.isSameLocalDate(it.createdAt, state.selectedDateKey) }
        }
        val isGreatSalesMood = remember(todaySalesList) {
            com.example.core.ai.VoiceAiMood.isGreatSales(
                todaySalesCount = todaySalesList.size,
                todaySalesTotal = todaySalesList.sumOf { it.grandTotal }
            )
        }

        VoiceAssistantBottomPopup(
            visible = showVoicePopup,
            voiceState = voiceState,
            languageCode = userPrefs.languageCode,
            voiceGender = userPrefs.voiceGender,
            isGreatSalesMood = isGreatSalesMood,
            savedQuestions = userPrefs.savedVoiceQuestions,
            onSelectVoiceGender = { vm.setVoiceGender(it) },
            onSendText = { text, speakFn, prefetchFn ->
                vm.submitVoiceUtterance(
                    utterance = text,
                    onSpeak = speakFn,
                    onPrefetchSpeak = prefetchFn,
                    onNavigate = ::navigateByKey,
                    onOpenAddProduct = ::openAddProductFromAnywhere,
                    onCallCustomer = ::openDialer
                )
            },
            onTranscribeLiveSnippet = { bytes ->
                vm.transcribeLiveVoiceSnippet(bytes)
            },
            onSendAudio = { bytes, mimeType, initialTranscript, speakFn, prefetchFn ->
                vm.submitVoiceAudio(
                    audioBytes = bytes,
                    mimeType = mimeType,
                    initialUserTranscript = initialTranscript,
                    onSpeak = speakFn,
                    onPrefetchSpeak = prefetchFn,
                    onNavigate = ::navigateByKey,
                    onOpenAddProduct = ::openAddProductFromAnywhere,
                    onCallCustomer = ::openDialer
                )
            },
            onClearChat = { vm.clearVoiceConversation() },
            onDismissError = { vm.clearVoiceError() },
            onDismiss = { showVoicePopup = false }
        )

        AiActionTopNotificationBanner(
            invoice = state.aiTopPopupInvoice,
            stockVoucher = state.aiTopPopupStockVoucher,
            expense = state.aiTopPopupExpense,
            business = state.activeBusiness,
            showPurchaseCost = state.capabilities.canViewPurchasePrice,
            languageCode = userPrefs.languageCode,
            sourceTag = state.aiTopPopupSource,
            onOpenFullInvoice = { inv -> openedAiInvoice = inv },
            onOpenFullStockVoucher = { voucher -> openedAiStockVoucher = voucher },
            onOpenFullExpense = { exp -> openedExpenseDetail = exp to state.aiTopPopupSource },
            onDismiss = { vm.dismissAiTopPopup() },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        val unreadAdminNotice = remember(state.notifications, state.dismissedNoticeIds) {
            state.notifications.firstOrNull {
                !it.isRead && it.id !in state.dismissedNoticeIds &&
                    (it.type == "admin_notice" || it.type == "subscription_approved" || it.type == "subscription_rejected")
            }
        }
        val expiryDaysLeft = remember(state.activeBusiness?.subscriptionExpiresAt) {
            DateUtils.remainingDays(state.activeBusiness?.subscriptionExpiresAt)
        }
        val expiryReminderId = remember(state.activeBusiness?.id, expiryDaysLeft) {
            if (expiryDaysLeft != null && expiryDaysLeft in 0..15) "local_expiry_${state.activeBusiness?.id}_${expiryDaysLeft}" else null
        }

        if (unreadAdminNotice != null) {
            AdminNoticePopupDialog(
                title = unreadAdminNotice.title,
                message = unreadAdminNotice.message,
                contactPhone = state.appSettings.contactPhone,
                timestampLabel = DateUtils.shortDateTime(unreadAdminNotice.createdAt),
                languageCode = userPrefs.languageCode,
                onDismiss = { vm.dismissNoticePopup(unreadAdminNotice.id) }
            )
        } else if (expiryReminderId != null && expiryReminderId !in state.dismissedNoticeIds && state.capabilities.roleId != "sales_staff") {
            val feeText = CurrencyFormatter.bdt(state.appSettings.subscriptionPrice)
            val months = state.appSettings.subscriptionDurationMonths.coerceAtLeast(1)
            AdminNoticePopupDialog(
                title = if (userPrefs.languageCode == "bn") "মেয়াদ শেষ হওয়ার সতর্কতা" else "Subscription Expiring Soon",
                message = if (userPrefs.languageCode == "bn")
                    "আপনার একাউন্টের মেয়াদ মাত্র $expiryDaysLeft দিন বাকি আছে। নিরবচ্ছিন্ন সেবা পেতে $months মাসের ফি $feeText পরিশোধ করে রিনিউয়াল করুন।"
                else "Your subscription expires in $expiryDaysLeft days. Pay $feeText to renew for $months months.",
                contactPhone = state.appSettings.contactPhone,
                languageCode = userPrefs.languageCode,
                onDismiss = { vm.dismissNoticePopup(expiryReminderId) }
            )
        }

        openedAiInvoice?.let { inv ->
            FullScreenInvoiceDialog(
                invoice = inv,
                languageCode = userPrefs.languageCode,
                fallbackLogoUrl = state.activeBusiness?.logoUrl,
                products = state.products,
                onDismiss = { openedAiInvoice = null }
            )
        }

        openedAiStockVoucher?.let { voucher ->
            val matchedProd = state.products.firstOrNull { it.id == voucher.productId }
            FullScreenStockVoucherDialog(
                voucher = voucher,
                fallbackDescription = matchedProd?.description.orEmpty(),
                product = matchedProd,
                stockMovements = state.stockMovements,
                stockVouchers = state.stockVouchers,
                business = state.activeBusiness,
                showPurchaseCost = state.capabilities.canViewPurchasePrice,
                languageCode = userPrefs.languageCode,
                onDismiss = { openedAiStockVoucher = null }
            )
        }

        openedExpenseDetail?.let { (exp, src) ->
            ExpenseDetailPopupDialog(
                expense = exp,
                source = src,
                languageCode = userPrefs.languageCode,
                onDismiss = { openedExpenseDetail = null }
            )
        }

        openedServerNotice?.let { notice ->
            val matchedInv = remember(notice, state.invoices) {
                state.invoices.firstOrNull { inv ->
                    inv.invoiceNumber.isNotBlank() &&
                        (notice.title.contains(inv.invoiceNumber, ignoreCase = true) ||
                            notice.message.contains(inv.invoiceNumber, ignoreCase = true))
                }
            }
            ServerNoticeDetailDialog(
                notice = notice,
                linkedInvoice = matchedInv,
                languageCode = userPrefs.languageCode,
                onOpenLinkedInvoice = { inv -> openedAiInvoice = inv },
                onDismiss = { openedServerNotice = null }
            )
        }

        if (showNotificationsDialog) {
            ActivityNotificationsDialog(
                alerts = state.activityAlerts,
                serverNotifications = state.notifications,
                languageCode = userPrefs.languageCode,
                onOpenInvoice = { inv -> openedAiInvoice = inv },
                onOpenStockVoucher = { voucher -> openedAiStockVoucher = voucher },
                onOpenExpense = { exp, src -> openedExpenseDetail = exp to src },
                onOpenServerNotice = { notice -> openedServerNotice = notice },
                onMarkServerNotificationRead = { id -> vm.dismissNoticePopup(id) },
                onMarkAllRead = {
                    vm.markAllActivityAlertsRead()
                    state.notifications.filter { !it.isRead }.forEach { vm.dismissNoticePopup(it.id) }
                },
                onDismiss = { showNotificationsDialog = false }
            )
        }

        if (showGlobalAddStockDialog) {
            AddProductDialog(
                languageCode = userPrefs.languageCode,
                canViewPurchasePrice = state.capabilities.canViewPurchasePrice,
                defaultDateKey = state.selectedDateKey,
                initialProduct = null,
                onSave = { name, category, sku, barcode, qrCode, purchasePrice, sellPrice, stockQty, unit, minStock, desc, uri, entryDateKey, supplierName, supplierPhone, cashPaid ->
                    vm.saveProduct(
                        name = name,
                        category = category,
                        sku = sku,
                        barcode = barcode,
                        qrCode = qrCode,
                        purchasePrice = purchasePrice,
                        sellingPrice = sellPrice,
                        stockQuantity = stockQty,
                        unit = unit,
                        minStock = minStock,
                        description = desc,
                        imageUri = uri,
                        entryDateKey = entryDateKey,
                        supplierName = supplierName,
                        supplierPhone = supplierPhone,
                        paidAmount = cashPaid
                    )
                    showGlobalAddStockDialog = false
                },
                onDismiss = { showGlobalAddStockDialog = false }
            )
        }
    }
}

@Composable
private fun BottomBarSlotItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBg = SkyBlue.copy(alpha = 0.20f)
    val activeTint = PrimaryBlue
    val inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) activeBg else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeTint else inactiveTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeTint else inactiveTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DeepBlueSidebar(
    brandTitle: String,
    businessName: String,
    businessLogoUrl: String?,
    logoVersion: Long = 0L,
    items: List<NavMenuItem>,
    currentRouteName: String,
    onSelect: (NavMenuItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .background(DeepNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(8.dp)) {
            ShopLogoImage(
                logoUrl = businessLogoUrl,
                logoVersion = logoVersion,
                contentDescription = businessName,
                fallbackDrawableRes = R.drawable.img_hisabnexa_logo,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color.White).padding(2.dp),
                contentScale = if (!businessLogoUrl.isNullOrBlank()) ContentScale.Crop else ContentScale.Fit
            )
            Column {
                Text(brandTitle, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(businessName, color = CyanAccent, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(modifier = Modifier.height(10.dp))

        items.forEach { item ->
            val selected = currentRouteName.contains(item.route::class.simpleName.orEmpty())
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) Color.White.copy(alpha = 0.20f) else Color.Transparent)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) Color.White.copy(alpha = 0.35f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(item) }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(item.icon, contentDescription = item.label, tint = if (selected) Color.White else Color.White.copy(alpha = 0.78f), modifier = Modifier.size(20.dp))
                    Text(
                        item.label,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                if (item.badgeCount > 0) {
                    Badge(containerColor = CyanAccent, contentColor = DeepNavy) {
                        Text("${item.badgeCount}")
                    }
                }
            }
        }
    }
}

@Composable
private fun AppNavHost(
    navController: androidx.navigation.NavHostController,
    vm: HisabNexaViewModel,
    state: HisabNexaUiState,
    userPrefs: UserPreferences,
    languageCode: String,
    onNavigateByKey: (String) -> Unit,
    onAddProductClick: () -> Unit,
    onPosCheckoutModeChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = if (state.activeBusiness == null && state.profile?.systemRole == "super_admin") {
            HisabRoute.SuperAdmin
        } else {
            HisabRoute.Dashboard
        },
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
        modifier = modifier.fillMaxSize()
    ) {
        composable<HisabRoute.Dashboard> {
            DashboardScreen(
                vm = vm,
                state = state,
                languageCode = languageCode,
                onNavigate = onNavigateByKey,
                onAddProductClick = onAddProductClick,
                onRefresh = { vm.manualSyncFromServer() }
            )
        }
        composable<HisabRoute.Khata> {
            if (!state.capabilities.canViewCashLedger) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                KhataCashbookScreen(state = state, languageCode = languageCode)
            }
        }
        composable<HisabRoute.Customers> {
            if (!state.capabilities.canViewDueKhata) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                CustomersScreen(
                    vm = vm,
                    state = state,
                    languageCode = languageCode,
                    onOpenDueList = { onNavigateByKey("due_customers") }
                )
            }
        }
        composable<HisabRoute.DueCustomers> {
            if (!state.capabilities.canViewDueKhata) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                DueCustomersScreen(
                    vm = vm,
                    state = state,
                    languageCode = languageCode,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable<HisabRoute.CashLedger> {
            if (!state.capabilities.canViewCashLedger) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                CashLedgerScreen(
                    vm = vm,
                    state = state,
                    languageCode = languageCode,
                    onBack = { navController.popBackStack() }
                )
            }
        }
        composable<HisabRoute.Suppliers> {
            if (!state.capabilities.canManagePurchases) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                SuppliersScreen(vm = vm, state = state, languageCode = languageCode)
            }
        }
        composable<HisabRoute.Products> {
            if (!state.capabilities.canViewStock) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                ProductsScreen(
                    vm = vm,
                    state = state,
                    languageCode = languageCode,
                    onOpenStockReport = { onNavigateByKey("stock_report") }
                )
            }
        }
        composable<HisabRoute.Sales> {
            if (!state.capabilities.canAccessSales) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                PosSalesScreen(
                    vm = vm,
                    state = state,
                    languageCode = languageCode,
                    onNavigateToInvoices = { onNavigateByKey("invoices") },
                    onNavigateToSalesReport = { onNavigateByKey("sales_report") },
                    onCheckoutModeChanged = onPosCheckoutModeChanged
                )
            }
        }
        composable<HisabRoute.SalesReport> {
            if (!state.capabilities.canViewFinancialReports) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                SalesReportScreen(
                    vm = vm,
                    state = state,
                    languageCode = languageCode,
                    onBack = { navController.popBackStack() },
                    onGoToPos = { onNavigateByKey("sales") }
                )
            }
        }
        composable<HisabRoute.Purchases> {
            if (!state.capabilities.canManagePurchases) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                PurchasesScreen(vm = vm, state = state, languageCode = languageCode)
            }
        }
        composable<HisabRoute.Inventory> {
            if (!state.capabilities.canViewStock && !state.capabilities.canManageInventory) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                InventoryScreen(
                    vm = vm,
                    state = state,
                    languageCode = languageCode,
                    onOpenStockReport = { onNavigateByKey("stock_report") }
                )
            }
        }
        composable<HisabRoute.StockReport> {
            if (!state.capabilities.canViewStock) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                StockReportScreen(
                    state = state,
                    languageCode = languageCode,
                    onBack = { navController.popBackStack() },
                    onAddProductOrStock = onAddProductClick,
                    onDeleteVoucher = vm::deleteStockVoucher,
                    onUpdateProduct = { product, newImageUri ->
                        vm.updateProduct(
                            productId = product.id,
                            name = product.name,
                            category = product.categoryName,
                            sku = product.sku,
                            barcode = product.barcode,
                            qrCode = product.qrCode,
                            purchasePrice = product.purchasePrice ?: 0.0,
                            sellingPrice = product.sellingPrice,
                            stockQuantity = product.stockQuantity,
                            unit = product.unit,
                            minStock = product.minStock,
                            description = product.description,
                            newImageUri = newImageUri
                        )
                    },
                    onLoadMoreMovements = { vm.loadMoreStockMovements() }
                )
            }
        }
        composable<HisabRoute.Expenses> {
            if (!state.capabilities.canManageExpenses) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                ExpensesIncomeScreen(vm = vm, state = state, languageCode = languageCode)
            }
        }
        composable<HisabRoute.Payments> {
            if (!state.capabilities.canViewCashLedger && !state.capabilities.canViewDueKhata) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                PaymentsScreen(vm = vm, state = state, languageCode = languageCode)
            }
        }
        composable<HisabRoute.Invoices> { backStackEntry ->
            val route = backStackEntry.toRoute<HisabRoute.Invoices>()
            if (!state.capabilities.canViewInvoices && !state.capabilities.canViewStockInvoices) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                val safeTab = when {
                    route.initialTab == 0 && !state.capabilities.canViewInvoices -> 1
                    route.initialTab == 1 && !state.capabilities.canViewStockInvoices -> 0
                    else -> route.initialTab
                }
                InvoicesScreen(
                    vm = vm,
                    state = state,
                    languageCode = languageCode,
                    initialTab = safeTab
                )
            }
        }
        composable<HisabRoute.Reports> {
            if (!state.capabilities.canViewFinancialReports) {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                val cashEntriesForReport by vm.cashEntries.collectAsState()
                ReportsScreen(
                    state = state,
                    cashEntries = cashEntriesForReport,
                    languageCode = languageCode,
                    onDateSelected = { vm.setSelectedDateKey(it) }
                )
            }
        }
        composable<HisabRoute.Notifications> { NotificationsScreen(vm = vm, state = state, languageCode = languageCode) }
        composable<HisabRoute.Subscription> {
            if (state.capabilities.roleId == "sales_staff") {
                DashboardScreen(vm = vm, state = state, languageCode = languageCode, onNavigate = onNavigateByKey, onAddProductClick = onAddProductClick, onRefresh = { vm.manualSyncFromServer() })
            } else {
                SubscriptionScreen(vm = vm, state = state, languageCode = languageCode)
            }
        }
        composable<HisabRoute.Settings> { SettingsScreen(vm = vm, state = state, userPrefs = userPrefs, onLogout = { vm.logout() }) }
        composable<HisabRoute.SuperAdmin> { SuperAdminScreen(vm = vm, state = state, languageCode = languageCode, onLogout = { vm.logout() }) }
    }
}
