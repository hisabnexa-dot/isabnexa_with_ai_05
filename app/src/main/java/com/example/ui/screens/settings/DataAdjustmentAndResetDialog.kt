package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.model.ProductDto
import com.example.core.util.CurrencyFormatter
import com.example.core.util.DateUtils
import com.example.core.util.FinanceMetricsHelper
import com.example.core.util.L10n
import com.example.core.util.PurchaseMetricsCalculator
import com.example.data.repository.HisabNexaRepository
import com.example.ui.components.HisabNexaCard
import com.example.ui.screens.inventory.AddProductDialog
import com.example.ui.theme.*
import com.example.ui.viewmodel.HisabNexaUiState
import com.example.ui.viewmodel.HisabNexaViewModel
import kotlinx.coroutines.launch

@Composable
fun DataAdjustmentAndResetDialog(
    vm: HisabNexaViewModel,
    state: HisabNexaUiState,
    languageCode: String = "bn",
    onDismiss: () -> Unit
) {
    val isBn = languageCode == "bn"
    val t = L10n.of(languageCode)
    val scope = rememberCoroutineScope()
    val todayKey = DateUtils.todayKey()

    var checkingPassword by remember { mutableStateOf(true) }
    var hasPassword by remember { mutableStateOf(false) }
    var unlocked by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        hasPassword = vm.hasAdjustmentPassword()
        checkingPassword = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        if (checkingPassword) {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryBlue)
            }
        } else if (!unlocked) {
            PasswordGateContent(
                isSetupMode = !hasPassword,
                isBn = isBn,
                cancelLabel = t.cancel,
                onSetupPassword = { newPw ->
                    scope.launch {
                        val ok = vm.setAdjustmentPassword(newPw)
                        if (ok) {
                            hasPassword = true
                            unlocked = true
                        }
                    }
                },
                onVerifyPassword = { enteredPw, onResult ->
                    scope.launch {
                        val ok = vm.verifyAdjustmentPassword(enteredPw)
                        if (ok) unlocked = true
                        onResult(ok)
                    }
                },
                onDismiss = onDismiss
            )
        } else {
            UnlockedAdjustmentPanel(
                vm = vm,
                state = state,
                todayKey = todayKey,
                isBn = isBn,
                languageCode = languageCode,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun PasswordGateContent(
    isSetupMode: Boolean,
    isBn: Boolean,
    cancelLabel: String,
    onSetupPassword: (String) -> Unit,
    onVerifyPassword: (String, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = DeepNavy, contentColor = Color.White, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_adj_password_gate")) {
                        Icon(Icons.Rounded.Close, contentDescription = cancelLabel, tint = Color.White)
                    }
                    Text(
                        text = if (isSetupMode) {
                            if (isBn) "নিরাপত্তা পাসওয়ার্ড সেট করুন" else "Set Security Password"
                        } else {
                            if (isBn) "পাসওয়ার্ড দিয়ে আনলক করুন" else "Unlock with Password"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HisabNexaCard(modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PrimaryBlue.copy(alpha = 0.12f),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSetupMode) Icons.Rounded.EnhancedEncryption else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isSetupMode) {
                            if (isBn) "প্রথমবার ব্যবহার: পাসওয়ার্ড তৈরি করুন" else "First-Time Setup: Create Password"
                        } else {
                            if (isBn) "হিসাব এডিট ও স্টক রিসেট লক" else "Account Edit & Stock Reset Lock"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = DeepNavy
                    )

                    Text(
                        text = if (isSetupMode) {
                            if (isBn)
                                "স্টকের প্রাইস, আজকের বিক্রি/ক্রয়/লাভ/লস এডিট এবং টোটাল স্টক রিসেট করার জন্য কমপক্ষে ৪ অক্ষরের পাসওয়ার্ড দিন।"
                            else
                                "Create a password (at least 4 characters) to protect stock price edits, today's totals adjustments, and stock resets."
                        } else {
                            if (isBn)
                                "হিসাব পরিবর্তন বা স্টক রিসেট করতে আপনার নিরাপত্তা পাসওয়ার্ড লিখুন।"
                            else
                                "Enter your security password to edit totals, prices, or reset stock."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryTextSlate
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMsg = null
                        },
                        label = { Text(if (isBn) "পাসওয়ার্ড" else "Password") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (isBn) "পাসওয়ার্ড দেখুন/লুকান" else "Toggle password visibility"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("adjustment_password_input")
                    )

                    if (isSetupMode) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                errorMsg = null
                            },
                            label = { Text(if (isBn) "পাসওয়ার্ড নিশ্চিত করুন" else "Confirm Password") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("adjustment_confirm_password_input")
                        )
                    }

                    if (errorMsg != null) {
                        Text(
                            text = errorMsg.orEmpty(),
                            color = ErrorRed,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            val cleanPw = password.trim()
                            if (isSetupMode) {
                                if (cleanPw.length < 4) {
                                    errorMsg = if (isBn) "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে" else "Password must be at least 4 characters"
                                } else if (cleanPw != confirmPassword.trim()) {
                                    errorMsg = if (isBn) "দুটি পাসওয়ার্ড মেলেনি" else "Passwords do not match"
                                } else {
                                    onSetupPassword(cleanPw)
                                }
                            } else {
                                if (cleanPw.isEmpty()) {
                                    errorMsg = if (isBn) "পাসওয়ার্ড দিন" else "Enter your password"
                                } else {
                                    verifying = true
                                    onVerifyPassword(cleanPw) { ok ->
                                        verifying = false
                                        if (!ok) {
                                            errorMsg = if (isBn) "ভুল পাসওয়ার্ড! আবার চেষ্টা করুন।" else "Incorrect password. Try again."
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !verifying,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("adjustment_password_submit_btn")
                    ) {
                        if (verifying) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = if (isSetupMode) Icons.Rounded.CheckCircle else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSetupMode) {
                                    if (isBn) "পাসওয়ার্ড সেট ও প্রবেশ করুন" else "Set Password & Open"
                                } else {
                                    if (isBn) "আনলক করুন" else "Unlock"
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    TextButton(onClick = onDismiss) {
                        Text(cancelLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnlockedAdjustmentPanel(
    vm: HisabNexaViewModel,
    state: HisabNexaUiState,
    todayKey: String,
    isBn: Boolean,
    languageCode: String,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val t = L10n.of(languageCode)
    var activeTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<ProductDto?>(null) }
    var pendingResetDeleteAll by remember { mutableStateOf<Boolean?>(null) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val realProducts = remember(state.products) {
        state.products
            .distinctBy { it.id }
            .filterNot {
                it.sku.equals(HisabNexaRepository.SYSTEM_MANUAL_SALE_SKU, ignoreCase = true) ||
                    it.status.equals("inactive", ignoreCase = true)
            }
    }
    val totalUnits = remember(realProducts) { realProducts.sumOf { it.stockQuantity.coerceAtLeast(0.0) } }
    val totalStockCost = remember(realProducts) {
        realProducts.sumOf { (it.purchasePrice ?: 0.0).coerceAtLeast(0.0) * it.stockQuantity.coerceAtLeast(0.0) }
    }
    val totalStockSell = remember(realProducts) {
        realProducts.sumOf { it.sellingPrice.coerceAtLeast(0.0) * it.stockQuantity.coerceAtLeast(0.0) }
    }

    // Live Today's Metrics (exact same formula as DashboardScreen)
    val todaySalesList = remember(state.sales, todayKey) {
        state.sales.distinctBy { it.id }.filter { DateUtils.isSameLocalDate(it.createdAt, todayKey) }
    }
    val todaySalesTotal = remember(todaySalesList) { todaySalesList.sumOf { it.grandTotal } }
    val todayPurchaseTotal = remember(state.purchases, state.stockVouchers, state.stockMovements, realProducts, state.deletedVoucherIds, todayKey) {
        PurchaseMetricsCalculator.computeTotals(
            purchases = state.purchases,
            stockVouchers = state.stockVouchers,
            stockMovements = state.stockMovements,
            products = realProducts,
            targetDateKey = todayKey,
            deletedVoucherIds = state.deletedVoucherIds
        ).day
    }
    val todayIncomeTotal = remember(state.incomeList, todayKey) {
        state.incomeList.distinctBy { it.id }.filter { it.incomeDate == todayKey }.sumOf { it.amount }
    }
    val todayManualLossTotal = remember(state.expenses, todayKey) {
        state.expenses.distinctBy { it.id }
            .filter { it.expenseDate == todayKey && FinanceMetricsHelper.isLossExpenseCategory(it.category) }
            .sumOf { it.amount }
    }
    val todayProfitTotal = remember(todaySalesList, todayIncomeTotal) {
        todaySalesList.sumOf { FinanceMetricsHelper.effectiveSaleProfit(it).coerceAtLeast(0.0) } + todayIncomeTotal
    }
    val todayLossTotal = remember(todaySalesList, todayManualLossTotal) {
        todayManualLossTotal + todaySalesList.sumOf { (-FinanceMetricsHelper.effectiveSaleProfit(it)).coerceAtLeast(0.0) }
    }
    val hasTodayAdjustments = remember(state.sales, state.purchases, state.incomeList, state.expenses, todayKey) {
        state.sales.any { it.id == "adj-sale-$todayKey" } ||
            state.purchases.any { it.id == "adj-pur-$todayKey" } ||
            state.incomeList.any { it.id == "adj-income-$todayKey" } ||
            state.expenses.any { it.id == "adj-loss-$todayKey" }
    }

    var salesInput by remember(todaySalesTotal) { mutableStateOf(fmtNum(todaySalesTotal)) }
    var purchaseInput by remember(todayPurchaseTotal) { mutableStateOf(fmtNum(todayPurchaseTotal)) }
    var profitInput by remember(todayProfitTotal) { mutableStateOf(fmtNum(todayProfitTotal)) }
    var lossInput by remember(todayLossTotal) { mutableStateOf(fmtNum(todayLossTotal)) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = DeepNavy, contentColor = Color.White, shadowElevation = 4.dp) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_adjustment_panel")) {
                                Icon(Icons.Rounded.Close, contentDescription = t.close, tint = Color.White)
                            }
                            Column {
                                Text(
                                    text = if (isBn) "হিসাব সমন্বয় ও স্টক রিসেট" else "Totals Adjust & Stock Reset",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isBn) "পাসওয়ার্ড সুরক্ষিত • আজ: ${DateUtils.displayDate(todayKey, languageCode)}" else "Password Protected • ${DateUtils.displayDate(todayKey, languageCode)}",
                                    fontSize = 11.sp,
                                    color = CyanAccent
                                )
                            }
                        }
                        IconButton(
                            onClick = { showChangePasswordDialog = true },
                            modifier = Modifier.testTag("open_change_adj_password_btn")
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = if (isBn) "পাসওয়ার্ড পরিবর্তন" else "Change Password", tint = CyanAccent)
                        }
                    }

                    PrimaryTabRow(
                        selectedTabIndex = activeTab,
                        containerColor = DeepNavy,
                        contentColor = Color.White
                    ) {
                        Tab(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            text = { Text(if (isBn) "আজকের হিসাব" else "Today", fontWeight = FontWeight.Bold, maxLines = 1) },
                            modifier = Modifier.testTag("adj_tab_today")
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = { Text(if (isBn) "স্টক ও প্রাইস" else "Stock & Price", fontWeight = FontWeight.Bold, maxLines = 1) },
                            modifier = Modifier.testTag("adj_tab_stock")
                        )
                        Tab(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            text = { Text(if (isBn) "রিসেট" else "Reset", fontWeight = FontWeight.Bold, maxLines = 1) },
                            modifier = Modifier.testTag("adj_tab_reset")
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .imePadding()
        ) {
            if (statusBanner != null) {
                Surface(
                    color = SuccessGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(statusBanner.orEmpty(), color = SuccessGreen, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { statusBanner = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = t.close, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HisabNexaCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isBn) "বর্তমান আজকের সারসংক্ষেপ" else "Current Today's Summary",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepNavy
                                )
                                SummaryMetricRow(if (isBn) "আজকের বিক্রি" else "Today's Sales", todaySalesTotal, PrimaryBlue)
                                SummaryMetricRow(if (isBn) "আজকের ক্রয়" else "Today's Purchase", todayPurchaseTotal, RoyalBlue)
                                SummaryMetricRow(if (isBn) "আজকের লাভ" else "Today's Profit", todayProfitTotal, SuccessGreen)
                                SummaryMetricRow(if (isBn) "আজকের লস" else "Today's Loss", todayLossTotal, ErrorRed)
                            }
                        }

                        HisabNexaCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (isBn) "ভুল হলে সঠিক হিসাব লিখে আপডেট করুন" else "Enter Correct Totals to Adjust",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepNavy
                                )
                                OutlinedTextField(
                                    value = salesInput,
                                    onValueChange = { salesInput = it },
                                    label = { Text(if (isBn) "সঠিক আজকের বিক্রি (৳)" else "Correct Today's Sales (৳)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth().testTag("adj_today_sales_input")
                                )
                                OutlinedTextField(
                                    value = purchaseInput,
                                    onValueChange = { purchaseInput = it },
                                    label = { Text(if (isBn) "সঠিক আজকের ক্রয় (৳)" else "Correct Today's Purchase (৳)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth().testTag("adj_today_purchase_input")
                                )
                                OutlinedTextField(
                                    value = profitInput,
                                    onValueChange = { profitInput = it },
                                    label = { Text(if (isBn) "সঠিক আজকের লাভ (৳)" else "Correct Today's Profit (৳)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth().testTag("adj_today_profit_input")
                                )
                                OutlinedTextField(
                                    value = lossInput,
                                    onValueChange = { lossInput = it },
                                    label = { Text(if (isBn) "সঠিক আজকের লস (৳)" else "Correct Today's Loss (৳)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth().testTag("adj_today_loss_input")
                                )

                                Text(
                                    text = if (isBn)
                                        "আপডেট করলে ড্যাশবোর্ড, রিপোর্ট এবং এআই অ্যাসিস্ট্যান্টের হিসাবেও অটোমেটিক নতুন মান দেখাবে।"
                                    else
                                        "Updating auto-syncs Dashboard, Reports, and the AI Assistant totals immediately.",
                                    fontSize = 11.5.sp,
                                    color = SecondaryTextSlate
                                )

                                Button(
                                    onClick = {
                                        val sVal = salesInput.toDoubleOrNull() ?: todaySalesTotal
                                        val pVal = purchaseInput.toDoubleOrNull() ?: todayPurchaseTotal
                                        val prVal = profitInput.toDoubleOrNull() ?: todayProfitTotal
                                        val lVal = lossInput.toDoubleOrNull() ?: todayLossTotal
                                        vm.adjustTodayTotals(todayKey, sVal, pVal, prVal, lVal, isBn)
                                        statusBanner = if (isBn) "আজকের হিসাব আপডেট ও সিঙ্ক হয়েছে।" else "Today's totals updated and synced."
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_today_adjustments_btn")
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isBn) "আজকের হিসাব আপডেট করুন" else "Update Today's Totals", fontWeight = FontWeight.ExtraBold)
                                }

                                if (hasTodayAdjustments) {
                                    OutlinedButton(
                                        onClick = {
                                            vm.clearDayAdjustments(todayKey, isBn)
                                            statusBanner = if (isBn) "আজকের সমন্বয় এন্ট্রি মুছে ফেলা হয়েছে।" else "Today's adjustments cleared."
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_today_adjustments_btn")
                                    ) {
                                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isBn) "আজকের সমন্বয় মুছে আসল হিসাব দেখুন" else "Clear Today's Adjustments", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val filteredProducts = remember(realProducts, searchQuery) {
                        if (searchQuery.isBlank()) realProducts
                        else realProducts.filter {
                            it.name.contains(searchQuery, true) ||
                                it.categoryName.contains(searchQuery, true) ||
                                it.sku.contains(searchQuery, true)
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            HisabNexaCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (isBn) "মোট স্টকের হিসাব (অটো সিঙ্ক)" else "Total Stock Summary (Auto-Sync)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepNavy
                                    )
                                    SummaryMetricRow(if (isBn) "মোট পণ্য" else "Total Products", realProducts.size.toDouble(), DeepNavy, isCurrency = false)
                                    SummaryMetricRow(if (isBn) "মোট পরিমাণ" else "Total Qty", totalUnits, PrimaryBlue, isCurrency = false)
                                    SummaryMetricRow(if (isBn) "মোট ক্রয় মূল্য" else "Total Cost Value", totalStockCost, RoyalBlue)
                                    SummaryMetricRow(if (isBn) "মোট বিক্রয় মূল্য" else "Total Selling Value", totalStockSell, SuccessGreen)
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                placeholder = { Text(if (isBn) "পণ্যের নাম বা ক্যাটাগরি খুঁজুন..." else "Search products...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("adj_stock_search_input")
                            )
                        }
                        if (filteredProducts.isEmpty()) {
                            item {
                                Text(
                                    text = if (isBn) "কোনো স্টক পণ্য পাওয়া যায়নি।" else "No stock products found.",
                                    color = SecondaryTextSlate,
                                    modifier = Modifier.fillMaxWidth().padding(24.dp)
                                )
                            }
                        } else {
                            items(filteredProducts, key = { it.id }) { prod ->
                                val unitCost = (prod.purchasePrice ?: 0.0).coerceAtLeast(0.0)
                                val qty = prod.stockQuantity.coerceAtLeast(0.0)
                                HisabNexaCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = prod.name,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = DeepNavy,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${if (isBn) "স্টক" else "Stock"}: ${fmtNum(qty)} ${prod.unit} • ${if (isBn) "ক্রয়" else "Cost"}: ${CurrencyFormatter.bdt(unitCost)} • ${if (isBn) "বিক্রয়" else "Sell"}: ${CurrencyFormatter.bdt(prod.sellingPrice)}",
                                                fontSize = 11.5.sp,
                                                color = SecondaryTextSlate
                                            )
                                            Text(
                                                text = "${if (isBn) "মোট মূল্য" else "Total"}: ${CurrencyFormatter.bdt(unitCost * qty)} (${if (isBn) "বিক্রয়" else "Sell"}: ${CurrencyFormatter.bdt(prod.sellingPrice * qty)})",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryBlue
                                            )
                                        }
                                        IconButton(
                                            onClick = { editingProduct = prod },
                                            modifier = Modifier.testTag("adj_edit_prod_${prod.id}")
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = if (isBn) "এডিট" else "Edit", tint = PrimaryBlue)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WarningAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarningAmber)
                                Text(
                                    text = if (isBn)
                                        "সতর্কতা: রিসেট করার আগে নিশ্চিত হন। প্রতিটি রিসেটে পুনরায় পাসওয়ার্ড দিতে হবে।"
                                    else
                                        "Warning: Confirm carefully before resetting. Password re-entry is required for each reset.",
                                    fontSize = 12.5.sp,
                                    color = DeepNavy,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        HisabNexaCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isBn) "স্টকের পরিমাণ ০ করুন (পণ্য থাকবে)" else "Zero Stock Quantities (Keep Products)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepNavy
                                )
                                Text(
                                    text = if (isBn)
                                        "সব পণ্যের নাম ও দাম ঠিক থাকবে, কিন্তু স্টক পরিমাণ ০ হবে এবং স্টক ভাউচার/মুভমেন্ট মুছে যাবে।"
                                    else
                                        "Keeps product names and prices while resetting all stock quantities to 0 and clearing stock vouchers/movements.",
                                    fontSize = 12.sp,
                                    color = SecondaryTextSlate
                                )
                                Button(
                                    onClick = { pendingResetDeleteAll = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color.Black),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_stock_zero_btn")
                                ) {
                                    Icon(Icons.Rounded.ExposureZero, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isBn) "পাসওয়ার্ড দিয়ে স্টক ০ করুন" else "Reset Stock to 0", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        HisabNexaCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isBn) "সম্পূর্ণ স্টক ও পণ্য মুছে রিসেট করুন" else "Delete All Products & Stock History",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ErrorRed
                                )
                                Text(
                                    text = if (isBn)
                                        "সব পণ্য, স্টক ভাউচার, স্টক মুভমেন্ট এবং কার্ট সম্পূর্ণ মুছে ফেলা হবে। এটি ফেরানো যাবে না।"
                                    else
                                        "Permanently deletes all real products, stock vouchers, stock movements, and carts. This cannot be undone.",
                                    fontSize = 12.sp,
                                    color = SecondaryTextSlate
                                )
                                Button(
                                    onClick = { pendingResetDeleteAll = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_stock_delete_all_btn")
                                ) {
                                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isBn) "পাসওয়ার্ড দিয়ে সম্পূর্ণ স্টক রিসেট" else "Reset & Delete All Stock", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        HisabNexaCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isBn) "নিরাপত্তা পাসওয়ার্ড পরিবর্তন" else "Security Password",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepNavy
                                )
                                OutlinedButton(
                                    onClick = { showChangePasswordDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("change_adj_password_btn")
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isBn) "পাসওয়ার্ড পরিবর্তন করুন" else "Change Password", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingProduct?.let { prod ->
        AddProductDialog(
            languageCode = languageCode,
            canViewPurchasePrice = true,
            defaultDateKey = todayKey,
            initialProduct = prod,
            onSave = { name, category, sku, barcode, qrCode, purchasePrice, sellPrice, stockQty, unit, minStock, desc, uri, _, _, _, _ ->
                vm.updateProduct(
                    productId = prod.id,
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
                    newImageUri = uri,
                    allowCostOverride = true
                )
                editingProduct = null
                statusBanner = if (isBn) "\"$name\" আপডেট ও ডাটাবেজে সিঙ্ক হয়েছে।" else "\"$name\" updated and synced to database."
            },
            onDismiss = { editingProduct = null }
        )
    }

    pendingResetDeleteAll?.let { deleteProducts ->
        var confirmPw by remember { mutableStateOf("") }
        var confirmErr by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { pendingResetDeleteAll = null },
            title = {
                Text(
                    text = if (deleteProducts) {
                        if (isBn) "সম্পূর্ণ স্টক রিসেট নিশ্চিত করুন" else "Confirm Full Stock Reset"
                    } else {
                        if (isBn) "স্টক ০ করা নিশ্চিত করুন" else "Confirm Zero Stock Reset"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    color = ErrorRed
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (deleteProducts) {
                            if (isBn)
                                "সব পণ্য (${realProducts.size}টি) এবং সব স্টক ভাউচার মুছে ফেলতে পুনরায় আপনার পাসওয়ার্ড দিন।"
                            else
                                "Re-enter your password to delete all ${realProducts.size} products and all stock history."
                        } else {
                            if (isBn)
                                "সব পণ্যের স্টক ০ করতে এবং ভাউচার মুছতে পুনরায় আপনার পাসওয়ার্ড দিন।"
                            else
                                "Re-enter your password to set all stock quantities to 0 and clear vouchers."
                        },
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = confirmPw,
                        onValueChange = {
                            confirmPw = it
                            confirmErr = null
                        },
                        label = { Text(if (isBn) "পাসওয়ার্ড" else "Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("confirm_reset_password_input")
                    )
                    if (confirmErr != null) {
                        Text(confirmErr.orEmpty(), color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        busy = true
                        scope.launch {
                            val ok = vm.verifyAdjustmentPassword(confirmPw)
                            busy = false
                            if (ok) {
                                vm.resetAllStock(deleteProducts = deleteProducts, isBn = isBn)
                                pendingResetDeleteAll = null
                                statusBanner = if (deleteProducts) {
                                    if (isBn) "সব পণ্য ও স্টকের হিসাব রিসেট হয়েছে।" else "All products and stock reset."
                                } else {
                                    if (isBn) "সব স্টকের পরিমাণ ০ করা হয়েছে।" else "All stock quantities reset to 0."
                                }
                            } else {
                                confirmErr = if (isBn) "ভুল পাসওয়ার্ড!" else "Incorrect password!"
                            }
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_reset_execute_btn")
                ) {
                    Text(if (isBn) "রিসেট করুন" else "Confirm Reset", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingResetDeleteAll = null }) {
                    Text(t.cancel, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showChangePasswordDialog) {
        var oldPw by remember { mutableStateOf("") }
        var newPw by remember { mutableStateOf("") }
        var confirmNewPw by remember { mutableStateOf("") }
        var changeErr by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            title = { Text(if (isBn) "পাসওয়ার্ড পরিবর্তন করুন" else "Change Password", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = oldPw,
                        onValueChange = { oldPw = it; changeErr = null },
                        label = { Text(if (isBn) "পুরোনো পাসওয়ার্ড" else "Current Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPw,
                        onValueChange = { newPw = it; changeErr = null },
                        label = { Text(if (isBn) "নতুন পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর)" else "New Password (min 4 chars)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmNewPw,
                        onValueChange = { confirmNewPw = it; changeErr = null },
                        label = { Text(if (isBn) "নতুন পাসওয়ার্ড নিশ্চিত করুন" else "Confirm New Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (changeErr != null) {
                        Text(changeErr.orEmpty(), color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPw.trim().length < 4) {
                            changeErr = if (isBn) "নতুন পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের দিন" else "New password must be at least 4 characters"
                        } else if (newPw.trim() != confirmNewPw.trim()) {
                            changeErr = if (isBn) "নতুন পাসওয়ার্ড মেলেনি" else "New passwords do not match"
                        } else {
                            scope.launch {
                                val ok = vm.changeAdjustmentPassword(oldPw, newPw)
                                if (ok) {
                                    showChangePasswordDialog = false
                                    statusBanner = if (isBn) "পাসওয়ার্ড সফলভাবে পরিবর্তন হয়েছে।" else "Password updated successfully."
                                } else {
                                    changeErr = if (isBn) "পুরোনো পাসওয়ার্ড সঠিক নয়" else "Current password is incorrect"
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = Color.White)
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePasswordDialog = false }) {
                    Text(t.cancel, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SummaryMetricRow(
    label: String,
    value: Double,
    accent: Color,
    isCurrency: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.5.sp, color = SecondaryTextSlate, fontWeight = FontWeight.SemiBold)
        Text(
            text = if (isCurrency) CurrencyFormatter.bdt(value) else fmtNum(value),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
    }
}

private fun fmtNum(v: Double): String {
    val r = CurrencyFormatter.round2(v)
    return if (r % 1.0 == 0.0) r.toLong().toString() else r.toString()
}
