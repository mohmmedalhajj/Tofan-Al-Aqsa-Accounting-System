package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AppViewModel
import com.example.ui.Screen
import com.example.ui.components.UnifiedPeriodSelector
import com.example.ui.theme.*
import com.example.util.Helpers
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatementScreen(viewModel: AppViewModel) {
    val context = LocalContext.current
    
    // Load States from ViewModel
    val invoices by viewModel.allInvoices.collectAsState()
    val customers by viewModel.allCustomers.collectAsState()
    val customerPayments by viewModel.allPayments.collectAsState()
    val suppliers by viewModel.allSuppliers.collectAsState()
    val purchases by viewModel.allPurchases.collectAsState()
    val expenses by viewModel.allExpenses.collectAsState()
    val transfers by viewModel.allTransfers.collectAsState()
    val inventoryItems by viewModel.inventoryItems.collectAsState()
    val taxHistory by viewModel.allTaxHistory.collectAsState()
    val allPurchaseItems by viewModel.allPurchaseItems.collectAsState()
    val allInvoiceItems by viewModel.allInvoiceItems.collectAsState()
    val allWeights by viewModel.allWeights.collectAsState()

    // Permissions/Role toggles
    val accountsEnabled by viewModel.accountsEnabled.collectAsState()
    val transfersEnabled by viewModel.transfersEnabled.collectAsState()
    val customersEnabled by viewModel.customersEnabled.collectAsState()
    val expensesEnabled by viewModel.expensesEnabled.collectAsState()
    val reportsEnabled by viewModel.reportsEnabled.collectAsState()
    val archiveEnabled by viewModel.archiveEnabled.collectAsState()

    // State Variables for Statement Filters
    var selectedSection by remember { mutableStateOf("قسم فاتورة ومبيعات جديدة") }
    var selectedPeriodStr by remember { mutableStateOf("يومي") }
    var customPeriodValue by remember { mutableStateOf("") }
    var customPeriodType by remember { mutableStateOf("يوم") }
    var selectedCurrency by remember { mutableStateOf("الريال اليمني والريال السعودي معاً") }
    var selectedQatReceiver by remember { mutableStateOf("الكل") }

    // Dropdown options based on permissions
    val sectionsList = remember(accountsEnabled, transfersEnabled, customersEnabled, expensesEnabled, reportsEnabled, archiveEnabled) {
        listOf(
            "قسم فاتورة ومبيعات جديدة",
            "قسم التحاسب وجرد الحسابات",
            "قسم سجل الحوالات والتحويلات",
            "قسم دليل وحسابات العملاء",
            "قسم إدارة مخزون القات",
            "قسم كشف الموردين والشراء",
            "قسم المصروفات والمصاريف اليومية",
            "قسم التقارير الحسابية المتقدمة",
            "قسم الأرشيف الكلي للسجلات"
        ).filter { section ->
            when (section) {
                "قسم التحاسب وجرد الحسابات" -> accountsEnabled
                "قسم سجل الحوالات والتحويلات" -> transfersEnabled
                "قسم دليل وحسابات العملاء" -> customersEnabled
                "قسم المصروفات والمصاريف اليومية" -> expensesEnabled
                "قسم التقارير الحسابية المتقدمة" -> reportsEnabled
                "قسم الأرشيف الكلي للسجلات" -> archiveEnabled
                else -> true
            }
        }
    }

    // Auto-select valid section if current selection is disabled
    LaunchedEffect(sectionsList) {
        if (selectedSection !in sectionsList && sectionsList.isNotEmpty()) {
            selectedSection = sectionsList.first()
        }
    }

    // Dynamic Sub-reports options per section
    val subReportsList = remember(selectedSection) {
        when (selectedSection) {
            "قسم فاتورة ومبيعات جديدة" -> listOf("تقرير المبيعات والعمليات بالتفصيل")
            "قسم دليل وحسابات العملاء" -> listOf("تقرير حسابات الديون والتحصيلات", "كشف حساب وتفاصيل العميل")
            "قسم إدارة مخزون القات" -> listOf("تقرير حركة المخزون والمبيعات بالتفصيل", "تقرير جرد وتقييم المخزون الدوري")
            "قسم كشف الموردين والشراء" -> listOf("تقارير المشتريات والتوريد للمفرش", "كشف حساب المورد التفصيلي")
            "قسم المصروفات والمصاريف اليومية" -> listOf("الكل", "نقل ومواصلات", "إيجار المحل والجمارك", "تعبئة وتغليف وعمالة", "خدمات وتبرعات وطاقة", "مصاريف عامة أخرى")
            "قسم الأرشيف الكلي للسجلات" -> listOf("الكل", "المبيعات", "المشتريات", "المصروفات", "الحوالات", "الديون", "التحصيلات")
            else -> emptyList()
        }
    }

    var selectedSubReport by remember { mutableStateOf("") }
    LaunchedEffect(selectedSection, subReportsList) {
        selectedSubReport = if (subReportsList.isNotEmpty()) subReportsList.first() else ""
    }

    // Customer/Supplier specific dropdown selection
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var selectedSupplier by remember { mutableStateOf<Supplier?>(null) }

    LaunchedEffect(customers) {
        if (selectedCustomer == null && customers.isNotEmpty()) {
            selectedCustomer = customers.first()
        }
    }
    LaunchedEffect(suppliers) {
        if (selectedSupplier == null && suppliers.isNotEmpty()) {
            selectedSupplier = suppliers.first()
        }
    }

    // Weekly date selectors logic
    var accountingWeekYearMonth by remember {
        val todayStr = Helpers.getCurrentDate()
        mutableStateOf(todayStr.substring(0, 7))
    }
    var accountingWeekNum by remember { mutableStateOf(Helpers.getCurrentWeekOfMonth()) }

    LaunchedEffect(selectedPeriodStr, accountingWeekYearMonth, accountingWeekNum) {
        if (selectedPeriodStr == "أسبوعي") {
            customPeriodValue = "WEEK_FILTER|$accountingWeekYearMonth|$accountingWeekNum"
        }
    }

    // Active period mappings
    val selectedPeriodIndex = when (selectedPeriodStr) {
        "يومي" -> 0
        "أسبوعي" -> 1
        "شهري" -> 2
        "سنوي" -> 3
        "تقويم مخصص" -> 4
        else -> 0
    }

    val customType = when (customPeriodType) {
        "يوم" -> "date"
        "شهر" -> "month"
        "سنة" -> "year"
        else -> "date"
    }

    val pLabel = when (selectedPeriodIndex) {
        0 -> "يومية"
        1 -> "أسبوعية"
        2 -> "شهرية"
        3 -> "سنوية"
        else -> "تقويم مخصص"
    }

    val pValDetail = when (selectedPeriodIndex) {
        0 -> Helpers.getCurrentDate()
        1 -> if (customPeriodValue.startsWith("WEEK_FILTER|")) {
            Helpers.formatCustomPeriodToArabic("أسبوع", customPeriodValue)
        } else {
            "7 أيام الماضية"
        }
        2 -> Helpers.getCurrentDate().substring(0, 7)
        3 -> Helpers.getCurrentDate().substring(0, 4)
        else -> if (customPeriodValue.startsWith("WEEK_FILTER|")) {
            Helpers.formatCustomPeriodToArabic("أسبوع", customPeriodValue)
        } else {
            customPeriodValue
        }
    }

    // Helper functions for currency check
    fun matchesCurrency(currency: String): Boolean {
        return when (selectedCurrency) {
            "الريال اليمني" -> currency.contains("يمني") || currency.contains("YER")
            "الريال السعودي" -> currency.contains("سعودي") || currency.contains("SAR")
            else -> true
        }
    }

    // PDF Export & WhatsApp share triggers
    data class StatementData(
        val headers: List<String>,
        val rows: List<List<String>>,
        val totals: Map<String, String>
    )

    val reportData = remember(
        selectedSection, selectedSubReport, selectedPeriodStr, customPeriodValue, customType,
        selectedCurrency, selectedCustomer, selectedSupplier, invoices, purchases, expenses,
        transfers, customerPayments, taxHistory, inventoryItems, customers, suppliers,
        allPurchaseItems, allInvoiceItems, allWeights
    ) {
        var headers = listOf<String>()
        var rows = listOf<List<String>>()
        var totals = mapOf<String, String>()

        try {
            when (selectedSection) {
                "قسم فاتورة ومبيعات جديدة" -> {
                    val matches = invoices.filter { inv ->
                        val hasPeriod = Helpers.matchesPeriod(inv.date, selectedPeriodStr, customPeriodValue, customType)
                        val hasCurrency = when (selectedCurrency) {
                            "الريال اليمني" -> inv.totalAmountYer > 0.0 || (inv.totalAmountYer == 0.0 && inv.totalAmountSar == 0.0 && (inv.currency.contains("يمني") || inv.currency.contains("YER")))
                            "الريال السعودي" -> inv.totalAmountSar > 0.0 || (inv.totalAmountYer == 0.0 && inv.totalAmountSar == 0.0 && (inv.currency.contains("سعودي") || inv.currency.contains("SAR")))
                            else -> true
                        }
                        hasPeriod && hasCurrency
                    }.sortedBy { it.id } // Sort ascending by Invoice ID as required
                    
                    headers = listOf("رقم السند", "التاريخ والوقت بالتفصيل", "اسم العميل", "البيان والأصناف المباعة", "طريقة الدفع", "المبلغ الكلي")
                    rows = matches.map { inv ->
                        val invItems = allInvoiceItems.filter { it.invoiceId == inv.id }
                        val itemsSummary = invItems.joinToString("\n") { "${it.itemName} (${Helpers.formatQuantity(it.quantity)} حبة)" }
                        val formattedAmt = when (selectedCurrency) {
                            "الريال اليمني" -> "🇾🇪 ${Helpers.formatWithCurrency(if (inv.totalAmountYer > 0.0) inv.totalAmountYer else inv.totalAmount, "ريال يمني")}"
                            "الريال السعودي" -> "🇸🇦 ${Helpers.formatWithCurrency(if (inv.totalAmountSar > 0.0) inv.totalAmountSar else inv.totalAmount, "ريال سعودي")}"
                            else -> {
                                if (inv.totalAmountYer > 0.0 && inv.totalAmountSar > 0.0) {
                                    "🇾🇪 ${Helpers.formatWithCurrency(inv.totalAmountYer, "ريال يمني")}\n🇸🇦 ${Helpers.formatWithCurrency(inv.totalAmountSar, "ريال سعودي")}"
                                } else if (inv.totalAmountYer > 0.0) {
                                    "🇾🇪 ${Helpers.formatWithCurrency(inv.totalAmountYer, "ريال يمني")}"
                                } else if (inv.totalAmountSar > 0.0) {
                                    "🇸🇦 ${Helpers.formatWithCurrency(inv.totalAmountSar, "ريال سعودي")}"
                                } else {
                                    Helpers.formatWithCurrency(inv.totalAmount, inv.currency)
                                }
                            }
                        }
                        listOf(
                            "سند #${inv.id}",
                            inv.date,
                            inv.customerName,
                            itemsSummary,
                            inv.paymentMethod,
                            formattedAmt
                        )
                    }
                    val totYer = matches.sumOf { if (it.totalAmountYer > 0.0 || it.totalAmountSar > 0.0) it.totalAmountYer else if (it.currency.contains("يمني")) it.totalAmount else 0.0 }
                    val totSar = matches.sumOf { if (it.totalAmountYer > 0.0 || it.totalAmountSar > 0.0) it.totalAmountSar else if (it.currency.contains("سعودي")) it.totalAmount else 0.0 }
                    val paidYer = matches.sumOf { if (it.totalAmountYer > 0.0 || it.totalAmountSar > 0.0) it.paidAmountYer else if (it.currency.contains("يمني")) it.paidAmount else 0.0 }
                    val paidSar = matches.sumOf { if (it.totalAmountYer > 0.0 || it.totalAmountSar > 0.0) it.paidAmountSar else if (it.currency.contains("سعودي")) it.paidAmount else 0.0 }
                    val debtYer = matches.sumOf { if (it.totalAmountYer > 0.0 || it.totalAmountSar > 0.0) it.debtAmountYer else if (it.currency.contains("يمني")) it.debtAmount else 0.0 }
                    val debtSar = matches.sumOf { if (it.totalAmountYer > 0.0 || it.totalAmountSar > 0.0) it.debtAmountSar else if (it.currency.contains("سعودي")) it.debtAmount else 0.0 }
                    
                    totals = buildMap {
                        if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                            put("إجمالي مبيعات (يمني)", Helpers.formatWithCurrency(totYer, "ريال يمني"))
                            put("إجمالي مقبوض نقداً (يمني)", Helpers.formatWithCurrency(paidYer, "ريال يمني"))
                            put("ديون جديدة مقيدة (يمني)", Helpers.formatWithCurrency(debtYer, "ريال يمني"))
                        }
                        if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                            put("إجمالي مبيعات (سعودي)", Helpers.formatWithCurrency(totSar, "ريال سعودي"))
                            put("إجمالي مقبوض نقداً (سعودي)", Helpers.formatWithCurrency(paidSar, "ريال سعودي"))
                            put("ديون جديدة مقيدة (سعودي)", Helpers.formatWithCurrency(debtSar, "ريال سعودي"))
                        }
                    }
                }
                "قسم التحاسب وجرد الحسابات" -> {
                    val filteredInvoices = invoices.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }
                    val filteredExpenses = expenses.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }
                    val filteredPurchases = purchases.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }
                    val filteredTaxHistory = taxHistory.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }

                    headers = when (selectedCurrency) {
                        "الريال اليمني" -> listOf("التاريخ", "البند والبيان المحاسبي", "المبلغ بالريال اليمني")
                        "الريال السعودي" -> listOf("التاريخ", "البند والبيان المحاسبي", "المبلغ بالريال السعودي")
                        else -> listOf("التاريخ", "البند والبيان المحاسبي", "المبلغ بالريال اليمني", "المبلغ بالريال السعودي")
                    }
                    
                    val rowsList = mutableListOf<List<String>>()
                    val entries = listOf(
                        Triple("إجمالي المبيعات المحققة (+)", filteredInvoices.sumOf { it.totalAmountYer }, filteredInvoices.sumOf { it.totalAmountSar }),
                        Triple("إجمالي المشتريات والمخازن (-)", filteredPurchases.sumOf { it.totalAmountYer }, filteredPurchases.sumOf { it.totalAmountSar }),
                        Triple("ضرائب القات والجمارك (-)", filteredTaxHistory.sumOf { it.taxAmount }, 0.0),
                        Triple("خرج المفرش المعتمد (-)", filteredTaxHistory.sumOf { it.stallOutflow }, 0.0),
                        Triple("خرج العمال اليومي (-)", filteredTaxHistory.sumOf { it.laborOutflow }, 0.0),
                        Triple(
                            "إجمالي المصاريف والتشغيل (-)",
                            filteredExpenses.filter { (it.currency ?: "ريال يمني").contains("يمني") }.sumOf { it.amount },
                            filteredExpenses.filter { (it.currency ?: "ريال يمني").contains("سعودي") }.sumOf { it.amount }
                        )
                    )
                    
                    entries.forEach { (label, amtYer, amtSar) ->
                        rowsList.add(
                            when (selectedCurrency) {
                                "الريال اليمني" -> listOf(pValDetail, label, Helpers.formatWithCurrency(amtYer, "ريال يمني"))
                                "الريال السعودي" -> listOf(pValDetail, label, Helpers.formatWithCurrency(amtSar, "ريال سعودي"))
                                else -> listOf(
                                    pValDetail,
                                    label,
                                    Helpers.formatWithCurrency(amtYer, "ريال يمني"),
                                    Helpers.formatWithCurrency(amtSar, "ريال سعودي")
                                )
                            }
                        )
                    }
                    rows = rowsList

                    val profitYer = filteredInvoices.sumOf { it.totalAmountYer } - filteredPurchases.sumOf { it.totalAmountYer } - filteredTaxHistory.sumOf { it.taxAmount } - filteredTaxHistory.sumOf { it.stallOutflow } - filteredTaxHistory.sumOf { it.laborOutflow } - filteredExpenses.filter { (it.currency ?: "ريال يمني").contains("يمني") }.sumOf { it.amount }
                    val profitSar = filteredInvoices.sumOf { it.totalAmountSar } - filteredPurchases.sumOf { it.totalAmountSar } - filteredExpenses.filter { (it.currency ?: "ريال يمني").contains("سعودي") }.sumOf { it.amount }
                    
                    totals = buildMap {
                        if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                            val keyYer = if (profitYer >= 0) "صافي الربح بالريال اليمني" else "صافي الخسارة بالريال اليمني"
                            put(keyYer, Helpers.formatWithCurrency(profitYer, "ريال يمني"))
                        }
                        if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                            val keySar = if (profitSar >= 0) "صافي الربح بالريال السعودي" else "صافي الخسارة بالريال السعودي"
                            put(keySar, Helpers.formatWithCurrency(profitSar, "ريال سعودي"))
                        }
                    }
                }
                "قسم سجل الحوالات والتحويلات" -> {
                    val matches = transfers.filter {
                        Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) &&
                        matchesCurrency(it.currency)
                    }
                    val sortedMatches = matches.sortedBy { it.date }
                    headers = listOf("التاريخ", "المرسل", "المستلم والجهة", "رقم الحوالة", "المبلغ والعملة")
                    rows = sortedMatches.map {
                        listOf(it.date, it.sender, it.receiver, it.referenceNumber ?: "N/A", Helpers.formatWithCurrency(it.amount, it.currency))
                    }
                    val totYer = matches.filter { it.currency.contains("يمني") }.sumOf { it.amount }
                    val totSar = matches.filter { it.currency.contains("سعودي") }.sumOf { it.amount }
                    totals = buildMap {
                        if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                            put("إجمالي الحوالات بالريال اليمني", Helpers.formatWithCurrency(totYer, "ريال يمني"))
                        }
                        if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                            put("إجمالي الحوالات بالريال السعودي", Helpers.formatWithCurrency(totSar, "ريال سعودي"))
                        }
                    }
                }
                "قسم دليل وحسابات العملاء" -> {
                    if (selectedSubReport == "تقرير حسابات الديون والتحصيلات") {
                        val debts = invoices.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) && it.debtAmountYer + it.debtAmountSar > 0 }
                        val payments = customerPayments.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }

                        headers = listOf("التاريخ", "اسم العميل", "نوع العملية", "المبلغ", "العملة", "البيان والملاحظات")
                        
                        val combinedList = mutableListOf<List<String>>()
                        debts.forEach { inv ->
                            if (inv.debtAmountYer > 0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                combinedList.add(listOf(inv.date, inv.customerName, "دين مبيعات", Helpers.formatWithCurrency(inv.debtAmountYer, "ريال يمني"), "ريال يمني", "فاتورة مبيعات رقم ${inv.id}"))
                            }
                            if (inv.debtAmountSar > 0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                combinedList.add(listOf(inv.date, inv.customerName, "دين مبيعات", Helpers.formatWithCurrency(inv.debtAmountSar, "ريال سعودي"), "ريال سعودي", "فاتورة مبيعات رقم ${inv.id}"))
                            }
                        }
                        payments.forEach { pay ->
                            if (matchesCurrency(pay.currency ?: "ريال يمني")) {
                                val custName = customers.find { it.id == pay.customerId }?.name ?: "عميل مجهول"
                                combinedList.add(listOf(pay.date, custName, "سداد دفعة", Helpers.formatWithCurrency(pay.amount, pay.currency ?: "ريال يمني"), pay.currency ?: "ريال يمني", pay.notes ?: "سند تحصيل"))
                            }
                        }

                        rows = combinedList.sortedBy { it[0] }
                        
                        val totDebtYer = debts.sumOf { it.debtAmountYer }
                        val totDebtSar = debts.sumOf { it.debtAmountSar }
                        val totCollYer = payments.filter { (it.currency ?: "ريال يمني").contains("يمني") }.sumOf { it.amount }
                        val totCollSar = payments.filter { (it.currency ?: "ريال يمني").contains("سعودي") }.sumOf { it.amount }

                        totals = buildMap {
                            if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                put("إجمالي ديون العملاء الجديدة", Helpers.formatWithCurrency(totDebtYer, "ريال يمني"))
                                put("إجمالي تحصيلات وسداد العملاء", Helpers.formatWithCurrency(totCollYer, "ريال يمني"))
                            }
                            if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                put("إجمالي ديون العملاء الجديدة", Helpers.formatWithCurrency(totDebtSar, "ريال سعودي"))
                                put("إجمالي تحصيلات وسداد العملاء", Helpers.formatWithCurrency(totCollSar, "ريال سعودي"))
                            }
                        }
                    } else {
                        // كشف حساب وتفاصيل العميل
                        val cust = selectedCustomer
                        if (cust != null) {
                            val debts = invoices.filter { it.customerName.trim() == cust.name.trim() && Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }
                            val payments = customerPayments.filter { it.customerId == cust.id && Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }

                            headers = listOf("التاريخ", "نوع العملية", "مدين (+)", "دائن (-)", "الرصيد التراكمي", "الملاحظات")
                            
                            data class LedgerEvent(val date: String, val type: String, val amount: Double, val isDebt: Boolean, val notes: String, val isSar: Boolean)
                            val events = mutableListOf<LedgerEvent>()
                            debts.forEach { inv ->
                                if (inv.debtAmountYer > 0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                    events.add(LedgerEvent(inv.date, "دين مبيعات", inv.debtAmountYer, true, "فاتورة رقم ${inv.id}", false))
                                }
                                if (inv.debtAmountSar > 0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                    events.add(LedgerEvent(inv.date, "دين مبيعات", inv.debtAmountSar, true, "فاتورة رقم ${inv.id}", true))
                                }
                            }
                            payments.forEach { pay ->
                                val isSar = (pay.currency ?: "ريال يمني").contains("سعودي")
                                if (isSar && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                    events.add(LedgerEvent(pay.date, "سداد دفعة", pay.amount, false, pay.notes ?: "", true))
                                } else if (!isSar && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                    events.add(LedgerEvent(pay.date, "سداد دفعة", pay.amount, false, pay.notes ?: "", false))
                                }
                            }

                            val sortedEvents = events.sortedBy { it.date }
                            val combinedList = mutableListOf<List<String>>()
                            var currentBalYer = 0.0
                            var currentBalSar = 0.0

                            sortedEvents.forEach { ev ->
                                if (ev.isSar) {
                                    if (ev.isDebt) {
                                        currentBalSar += ev.amount
                                        combinedList.add(listOf(ev.date, ev.type, Helpers.formatWithCurrency(ev.amount, "ريال سعودي"), "0.00", Helpers.formatWithCurrency(currentBalSar, "ريال سعودي"), ev.notes))
                                    } else {
                                        currentBalSar -= ev.amount
                                        combinedList.add(listOf(ev.date, ev.type, "0.00", Helpers.formatWithCurrency(ev.amount, "ريال سعودي"), Helpers.formatWithCurrency(currentBalSar, "ريال سعودي"), ev.notes))
                                    }
                                } else {
                                    if (ev.isDebt) {
                                        currentBalYer += ev.amount
                                        combinedList.add(listOf(ev.date, ev.type, Helpers.formatWithCurrency(ev.amount, "ريال يمني"), "0.00", Helpers.formatWithCurrency(currentBalYer, "ريال يمني"), ev.notes))
                                    } else {
                                        currentBalYer -= ev.amount
                                        combinedList.add(listOf(ev.date, ev.type, "0.00", Helpers.formatWithCurrency(ev.amount, "ريال يمني"), Helpers.formatWithCurrency(currentBalYer, "ريال يمني"), ev.notes))
                                    }
                                }
                            }

                            rows = combinedList
                            totals = buildMap {
                                if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                    put("الرصيد المتبقي للعميل (يمني)", Helpers.formatWithCurrency(currentBalYer, "ريال يمني"))
                                }
                                if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                    put("الرصيد المتبقي للعميل (سعودي)", Helpers.formatWithCurrency(currentBalSar, "ريال سعودي"))
                                }
                            }
                        }
                    }
                }
                "قسم إدارة مخزون القات" -> {
                    if (selectedSubReport == "تقرير حركة المخزون والمبيعات بالتفصيل") {
                        val filteredInvoices = invoices.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) && matchesCurrency(it.currency) }
                        val filteredPurchases = purchases.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) && matchesCurrency(it.currency) }
                        val invoiceIds = filteredInvoices.map { it.id }.toSet()
                        val purchaseIds = filteredPurchases.map { it.id }.toSet()
                        val invoiceItemsForPeriod = allInvoiceItems.filter { it.invoiceId in invoiceIds }
                        val purchaseItemsForPeriod = allPurchaseItems.filter { it.purchaseId in purchaseIds }

                        headers = listOf("التاريخ", "العدد المستورد", "وزن القات المستورد (كجم)", "الرقم", "سعر الحبة", "إجمالي التوريد", "النوع")

                        val extractId = { option: String ->
                            if (option.contains("[ID: ")) {
                                option.substringAfter("[ID: ").substringBefore("]").trim().toIntOrNull()
                            } else null
                        }

                        val targetId = extractId(selectedQatReceiver)

                        if (selectedQatReceiver == "عرض تقرير جميع المستلمين (بدون تصفية)") {
                            val groupedRows = mutableListOf<List<String>>()
                            var totalWeightsSumAll = 0.0
                            var totalUnitsBoughtAll = 0.0
                            var totalValueYerAll = 0.0
                            var totalValueSarAll = 0.0

                            val periodWeights = allWeights.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }.sortedBy { it.date }

                            periodWeights.forEach { weight ->
                                val itemsForReceiver = inventoryItems.filter { item ->
                                    item.receiverId == weight.id || (item.receiverId == 0 && item.receiverName.trim().isNotEmpty() && item.receiverName.trim().equals(weight.receiverName.trim(), ignoreCase = true))
                                }

                                groupedRows.add(listOf("SECTION_HEADER|مستلم الشحنة: ${weight.receiverName} 👤 (التاريخ: ${weight.date} | الوزن: ${weight.weight} كجم)", "", "", "", "", "", ""))

                                var receiverUnitsBought = 0.0
                                var receiverValueYer = 0.0
                                var receiverValueSar = 0.0

                                val itemReportRows = itemsForReceiver.filter { matchesCurrency(it.buyPriceCurrency) }.map { item ->
                                    val soldQty = invoiceItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                                    val boughtQty = purchaseItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                                    Triple(item, soldQty, boughtQty)
                                }.filter { (item, soldQty, boughtQty) ->
                                    soldQty > 0.0 || boughtQty > 0.0 || Helpers.matchesPeriod(item.dateAdded, selectedPeriodStr, customPeriodValue, customType)
                                }.sortedWith(
                                    compareBy<Triple<InventoryItem, Double, Double>> { Helpers.parseToDateSafe(it.first.dateAdded) }
                                        .thenBy { it.first.itemNumber.toIntOrNull() ?: Int.MAX_VALUE }
                                        .thenBy { it.first.id }
                                )

                                if (itemReportRows.isEmpty()) {
                                    groupedRows.add(listOf("لا توجد أصناف قات مسجلة لهذا المستلم بفترة التقرير", "", "", "", "", "", ""))
                                } else {
                                    itemReportRows.forEach { (item, sold, bought) ->
                                        val importedQty = if (bought > 0.0) bought else item.quantity
                                        val totalVal = importedQty * item.buyPrice

                                        receiverUnitsBought += importedQty
                                        if (item.buyPriceCurrency.contains("يمني") || item.buyPriceCurrency.contains("YER")) {
                                            receiverValueYer += totalVal
                                        } else {
                                            receiverValueSar += totalVal
                                        }

                                        groupedRows.add(listOf(
                                            item.dateAdded.ifEmpty { "غير محدد" },
                                            "${Helpers.formatQuantity(importedQty)} حبة",
                                            "-",
                                            item.itemNumber.ifEmpty { "لا يوجد" },
                                            Helpers.formatWithCurrency(item.buyPrice, item.buyPriceCurrency),
                                            Helpers.formatWithCurrency(totalVal, item.buyPriceCurrency),
                                            "${item.name} ${if (item.qatType.isNotEmpty()) "(${item.qatType})" else ""}"
                                        ))
                                    }
                                }

                                totalWeightsSumAll += weight.weight
                                totalUnitsBoughtAll += receiverUnitsBought
                                totalValueYerAll += receiverValueYer
                                totalValueSarAll += receiverValueSar

                                val totalsSummary = buildString {
                                    append("إجمالي الوزن: ${weight.weight} كجم | ")
                                    append("إجمالي الوحدات: ${Helpers.formatQuantity(receiverUnitsBought)} حبة")
                                    if (receiverValueYer > 0.0) {
                                        append(" | القيمة: ${Helpers.formatWithCurrency(receiverValueYer, "ريال يمني")}")
                                    }
                                    if (receiverValueSar > 0.0) {
                                        append(" | القيمة: ${Helpers.formatWithCurrency(receiverValueSar, "ريال سعودي")}")
                                    }
                                }
                                groupedRows.add(listOf("SECTION_TOTALS|$totalsSummary", "", "", "", "", "", ""))
                            }

                            val noReceiverItems = inventoryItems.filter { item ->
                                item.receiverId == 0 && item.receiverName.trim().isEmpty()
                            }
                            if (noReceiverItems.isNotEmpty()) {
                                groupedRows.add(listOf("SECTION_HEADER|⚠️ أصناف بدون مستلم مخزون محدد", "", "", "", "", "", ""))

                                var noReceiverUnitsBought = 0.0
                                var noReceiverValueYer = 0.0
                                var noReceiverValueSar = 0.0

                                val itemReportRows = noReceiverItems.filter { matchesCurrency(it.buyPriceCurrency) }.map { item ->
                                    val soldQty = invoiceItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                                    val boughtQty = purchaseItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                                    Triple(item, soldQty, boughtQty)
                                }.filter { (item, soldQty, boughtQty) ->
                                    soldQty > 0.0 || boughtQty > 0.0 || Helpers.matchesPeriod(item.dateAdded, selectedPeriodStr, customPeriodValue, customType)
                                }.sortedWith(
                                    compareBy<Triple<InventoryItem, Double, Double>> { Helpers.parseToDateSafe(it.first.dateAdded) }
                                        .thenBy { it.first.itemNumber.toIntOrNull() ?: Int.MAX_VALUE }
                                        .thenBy { it.first.id }
                                )

                                if (itemReportRows.isEmpty()) {
                                    groupedRows.add(listOf("لا توجد أصناف بدون مستلم بفترة التقرير", "", "", "", "", "", ""))
                                } else {
                                    itemReportRows.forEach { (item, sold, bought) ->
                                        val importedQty = if (bought > 0.0) bought else item.quantity
                                        val totalVal = importedQty * item.buyPrice

                                        noReceiverUnitsBought += importedQty
                                        if (item.buyPriceCurrency.contains("يمني") || item.buyPriceCurrency.contains("YER")) {
                                            noReceiverValueYer += totalVal
                                        } else {
                                            noReceiverValueSar += totalVal
                                        }

                                        groupedRows.add(listOf(
                                            item.dateAdded.ifEmpty { "غير محدد" },
                                            "${Helpers.formatQuantity(importedQty)} حبة",
                                            "-",
                                            item.itemNumber.ifEmpty { "لا يوجد" },
                                            Helpers.formatWithCurrency(item.buyPrice, item.buyPriceCurrency),
                                            Helpers.formatWithCurrency(totalVal, item.buyPriceCurrency),
                                            "${item.name} ${if (item.qatType.isNotEmpty()) "(${item.qatType})" else ""}"
                                        ))
                                    }
                                }

                                totalUnitsBoughtAll += noReceiverUnitsBought
                                totalValueYerAll += noReceiverValueYer
                                totalValueSarAll += noReceiverValueSar

                                val noRecSummary = buildString {
                                    append("إجمالي الوحدات: ${Helpers.formatQuantity(noReceiverUnitsBought)} حبة")
                                    if (noReceiverValueYer > 0.0) {
                                        append(" | القيمة: ${Helpers.formatWithCurrency(noReceiverValueYer, "ريال يمني")}")
                                    }
                                    if (noReceiverValueSar > 0.0) {
                                        append(" | القيمة: ${Helpers.formatWithCurrency(noReceiverValueSar, "ريال سعودي")}")
                                    }
                                }
                                groupedRows.add(listOf("SECTION_TOTALS|$noRecSummary", "", "", "", "", "", ""))
                            }

                            rows = groupedRows
                            totals = buildMap {
                                put("إجمالي وزن كافة المستلمين", "${Helpers.formatQuantity(totalWeightsSumAll)} كجم")
                                put("إجمالي الوحدات لكافة الأصناف", Helpers.formatQuantityWithUnit(totalUnitsBoughtAll))
                                if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                    if (totalValueYerAll > 0.0) {
                                        put("إجمالي القيمة بالريال اليمني", Helpers.formatWithCurrency(totalValueYerAll, "ريال يمني"))
                                    }
                                }
                                if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                    if (totalValueSarAll > 0.0) {
                                        put("إجمالي القيمة بالريال السعودي", Helpers.formatWithCurrency(totalValueSarAll, "ريال سعودي"))
                                    }
                                }
                            }
                        } else if (selectedQatReceiver == "أصناف بدون مستلم ❌") {
                            val filteredInventoryItems = inventoryItems.filter { item ->
                                item.receiverId == 0 && item.receiverName.trim().isEmpty()
                            }

                            val itemReportRows = filteredInventoryItems.filter { matchesCurrency(it.buyPriceCurrency) }.map { item ->
                                val soldQty = invoiceItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                                val boughtQty = purchaseItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                                Triple(item, soldQty, boughtQty)
                            }.filter { (item, soldQty, boughtQty) ->
                                soldQty > 0.0 || boughtQty > 0.0 || Helpers.matchesPeriod(item.dateAdded, selectedPeriodStr, customPeriodValue, customType)
                            }.sortedWith(
                                compareBy<Triple<InventoryItem, Double, Double>> { Helpers.parseToDateSafe(it.first.dateAdded) }
                                    .thenBy { it.first.itemNumber.toIntOrNull() ?: Int.MAX_VALUE }
                                    .thenBy { it.first.id }
                            )

                            rows = itemReportRows.map { (item, sold, bought) ->
                                val importedQty = if (bought > 0.0) bought else item.quantity
                                val totalVal = importedQty * item.buyPrice
                                listOf(
                                    item.dateAdded.ifEmpty { "غير محدد" },
                                    "${Helpers.formatQuantity(importedQty)} حبة",
                                    "-",
                                    item.itemNumber.ifEmpty { "لا يوجد" },
                                    Helpers.formatWithCurrency(item.buyPrice, item.buyPriceCurrency),
                                    Helpers.formatWithCurrency(totalVal, item.buyPriceCurrency),
                                    "${item.name} ${if (item.qatType.isNotEmpty()) "(${item.qatType})" else ""}"
                                )
                            }

                            val totalUnitsBought = itemReportRows.sumOf { if (it.third > 0.0) it.third else it.first.quantity }
                            val totalsYer = purchaseItemsForPeriod.filter { it.currency.contains("يمني") || it.currency.contains("YER") }.sumOf { it.quantity * it.unitPrice }
                            val totalsSar = purchaseItemsForPeriod.filter { it.currency.contains("سعودي") || it.currency.contains("SAR") }.sumOf { it.quantity * it.unitPrice }
                            totals = buildMap {
                                put("إجمالي وزن القات المستورد", "0.0 كجم")
                                put("إجمالي الوحدات المستوردة", Helpers.formatQuantityWithUnit(totalUnitsBought))
                                if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                    if (totalsYer > 0.0) {
                                        put("إجمالي القيمة بالريال اليمني", Helpers.formatWithCurrency(totalsYer, "ريال يمني"))
                                    }
                                }
                                if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                    if (totalsSar > 0.0) {
                                        put("إجمالي القيمة بالريال السعودي", Helpers.formatWithCurrency(totalsSar, "ريال سعودي"))
                                    }
                                }
                            }
                        } else {
                            val selectedWeightRecord = if (targetId != null) allWeights.find { it.id == targetId } else null

                            val filteredInventoryItems = inventoryItems.filter { item ->
                                if (targetId != null) {
                                    item.receiverId == targetId || (item.receiverId == 0 && item.receiverName.trim().isNotEmpty() && selectedWeightRecord != null && item.receiverName.trim().equals(selectedWeightRecord.receiverName.trim(), ignoreCase = true))
                                } else {
                                    true
                                }
                            }

                            val itemReportRows = filteredInventoryItems.filter { matchesCurrency(it.buyPriceCurrency) }.map { item ->
                                val soldQty = invoiceItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                                val boughtQty = purchaseItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                                Triple(item, soldQty, boughtQty)
                            }.filter { (item, soldQty, boughtQty) ->
                                soldQty > 0.0 || boughtQty > 0.0 || Helpers.matchesPeriod(item.dateAdded, selectedPeriodStr, customPeriodValue, customType)
                            }.sortedWith(
                                compareBy<Triple<InventoryItem, Double, Double>> { Helpers.parseToDateSafe(it.first.dateAdded) }
                                    .thenBy { it.first.itemNumber.toIntOrNull() ?: Int.MAX_VALUE }
                                    .thenBy { it.first.id }
                            )

                            val seenReceiverDatesInStatement = mutableSetOf<String>()
                            rows = itemReportRows.map { (item, sold, bought) ->
                                val importedQty = if (bought > 0.0) bought else item.quantity
                                val totalVal = importedQty * item.buyPrice
                                val itemDateStr = Helpers.standardizeDateToYmd(item.dateAdded)
                                val weightValStr = if (itemDateStr.isNotEmpty()) {
                                    val key = "$itemDateStr|${item.receiverName.trim().lowercase()}"
                                    if (key !in seenReceiverDatesInStatement) {
                                        seenReceiverDatesInStatement.add(key)
                                        val weightEntry = allWeights.find {
                                            it.id == item.receiverId || (item.receiverId == 0 && Helpers.standardizeDateToYmd(it.date) == itemDateStr && it.receiverName.trim().equals(item.receiverName.trim(), ignoreCase = true))
                                        } ?: if (item.receiverName.trim().isEmpty()) {
                                            allWeights.find { Helpers.standardizeDateToYmd(it.date) == itemDateStr }
                                        } else null

                                        if (weightEntry != null) "${weightEntry.weight} كجم" else ""
                                    } else {
                                        ""
                                    }
                                } else {
                                    ""
                                }
                                listOf(
                                    item.dateAdded.ifEmpty { "غير محدد" },
                                    "${Helpers.formatQuantity(importedQty)} حبة",
                                    weightValStr,
                                    item.itemNumber.ifEmpty { "لا يوجد" },
                                    Helpers.formatWithCurrency(item.buyPrice, item.buyPriceCurrency),
                                    Helpers.formatWithCurrency(totalVal, item.buyPriceCurrency),
                                    "${item.name} ${if (item.qatType.isNotEmpty()) "(${item.qatType})" else ""}"
                                )
                            }

                            val totalUnitsBought = itemReportRows.sumOf { if (it.third > 0.0) it.third else it.first.quantity }

                            val totalWeightsSum = if (targetId != null && selectedWeightRecord != null) {
                                selectedWeightRecord.weight
                            } else {
                                allWeights.filter { weightEntry ->
                                    Helpers.matchesPeriod(weightEntry.date, selectedPeriodStr, customPeriodValue, customType)
                                }.sumOf { it.weight }
                            }

                            val totalsYer = purchaseItemsForPeriod.filter { it.currency.contains("يمني") || it.currency.contains("YER") }.sumOf { it.quantity * it.unitPrice }
                            val totalsSar = purchaseItemsForPeriod.filter { it.currency.contains("سعودي") || it.currency.contains("SAR") }.sumOf { it.quantity * it.unitPrice }
                            totals = buildMap {
                                put("إجمالي وزن القات المستورد", "${Helpers.formatQuantity(totalWeightsSum)} كجم")
                                put("إجمالي الوحدات المستوردة", Helpers.formatQuantityWithUnit(totalUnitsBought))
                                if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                    if (totalsYer > 0.0) {
                                        put("إجمالي القيمة بالريال اليمني", Helpers.formatWithCurrency(totalsYer, "ريال يمني"))
                                    }
                                }
                                if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                    if (totalsSar > 0.0) {
                                        put("إجمالي القيمة بالريال السعودي", Helpers.formatWithCurrency(totalsSar, "ريال سعودي"))
                                    }
                                }
                            }
                        }
                    } else {
                        val filteredInvs = invoices.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) && matchesCurrency(it.currency) }
                        val filteredPurchs = purchases.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) && matchesCurrency(it.currency) }
                        val invoiceIds = filteredInvs.map { it.id }.toSet()
                        val purchaseIds = filteredPurchs.map { it.id }.toSet()
                        val invoiceItemsForPeriod = allInvoiceItems.filter { it.invoiceId in invoiceIds }
                        val purchaseItemsForPeriod = allPurchaseItems.filter { it.purchaseId in purchaseIds }

                        val sortedPeriodItems = inventoryItems.filter { item ->
                            val matchesCurr = matchesCurrency(item.buyPriceCurrency)
                            val soldQty = invoiceItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                            val boughtQty = purchaseItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                            matchesCurr && (soldQty > 0.0 || boughtQty > 0.0 || Helpers.matchesPeriod(item.dateAdded, selectedPeriodStr, customPeriodValue, customType))
                        }.sortedWith(
                            compareBy<InventoryItem> { Helpers.parseToDateSafe(it.dateAdded) }
                                .thenBy { it.itemNumber.toIntOrNull() ?: Int.MAX_VALUE }
                                .thenBy { it.itemNumber }
                                .thenBy { it.id }
                        )
                        headers = listOf(
                            "التاريخ",
                            "النوع",
                            "الرقم",
                            "المخزون الحالي",
                            "مباع بالفترة",
                            "مورد بالفترة",
                            "سعر الشراء",
                            "سعر البيع الفعلي",
                            "طرق السداد"
                        )
                        
                        val totalStockQty = sortedPeriodItems.sumOf { it.quantity }
                        val totalSoldQty = sortedPeriodItems.sumOf { item -> invoiceItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity } }
                        val totalBoughtQty = sortedPeriodItems.sumOf { item -> purchaseItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity } }
                        val totalBuyValueYer = sortedPeriodItems.filter { it.buyPriceCurrency.contains("يمني") || it.buyPriceCurrency.contains("YER") }.sumOf { it.quantity * it.buyPrice }
                        val totalBuyValueSar = sortedPeriodItems.filter { it.buyPriceCurrency.contains("سعودي") || it.buyPriceCurrency.contains("SAR") }.sumOf { it.quantity * it.buyPrice }

                        rows = sortedPeriodItems.map { item ->
                            val soldQty = invoiceItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                            val boughtQty = purchaseItemsForPeriod.filter { it.itemId == item.id }.sumOf { it.quantity }
                            
                            val saleItems = allInvoiceItems.filter { it.invoiceId in invoiceIds && it.itemId == item.id }
                            
                            val uniquePrices = saleItems.map { saleItem ->
                                val curr = saleItem.saleCurrency.ifEmpty { saleItem.currency }
                                "${Helpers.formatMoney(saleItem.unitPrice)} $curr"
                            }.distinct()
                            val actualSellPriceStr = if (uniquePrices.isEmpty()) "لا يوجد" else uniquePrices.joinToString("\n")

                            val uniqueMethods = saleItems.map { saleItem ->
                                val inv = filteredInvs.find { it.id == saleItem.invoiceId }
                                inv?.paymentMethod ?: "نقداً"
                            }.distinct()
                            val paymentMethodsStr = if (uniqueMethods.isEmpty()) "-" else uniqueMethods.joinToString("\n")

                            listOf(
                                item.dateAdded.ifEmpty { "غير محدد" },
                                "${item.name} (${item.qatType.ifEmpty { "غير محدد" }})",
                                item.itemNumber.ifEmpty { item.id.toString() },
                                "${Helpers.formatQuantity(item.quantity)} حبة",
                                "${Helpers.formatQuantity(soldQty)} حبة",
                                "${Helpers.formatQuantity(boughtQty)} حبة",
                                Helpers.formatWithCurrency(item.buyPrice, item.buyPriceCurrency),
                                actualSellPriceStr,
                                paymentMethodsStr
                            )
                        }
                        totals = buildMap {
                            put("عدد البنود المفلترة", "${sortedPeriodItems.size} بند")
                            put("إجمالي كمية المخزون الحالي", "${Helpers.formatQuantity(totalStockQty)} حبة")
                            put("إجمالي كمية المباع بالفترة", "${Helpers.formatQuantity(totalSoldQty)} حبة")
                            put("إجمالي كمية المورد بالفترة", "${Helpers.formatQuantity(totalBoughtQty)} حبة")
                            if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                put("قيمة شراء المخزون باليمني", Helpers.formatWithCurrency(totalBuyValueYer, "ريال يمني"))
                            }
                            if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                                put("قيمة شراء المخزون بالسعودي", Helpers.formatWithCurrency(totalBuyValueSar, "ريال سعودي"))
                            }
                        }
                    }
                }
                "قسم كشف الموردين والشراء" -> {
                    if (selectedSubReport == "تقارير المشتريات والتوريد للمفرش") {
                        val periodPurchases = purchases.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) && matchesCurrency(it.currency) }
                        headers = listOf("التاريخ والسند", "تفاصيل العملية والأصناف المشمولة", "العملة", "المبلغ الكلي", "المدفوع/المسترد", "المتبقي الآجل", "طريقة الدفع/البيان")
                        rows = periodPurchases.map { p ->
                            val sup = suppliers.find { it.id == p.supplierId }
                            val supName = sup?.name ?: "مورد غير معروف"
                            val supRegionSuffix = if (sup != null && sup.region.isNotEmpty()) " (${sup.region})" else ""
                            val isReturn = p.totalAmount < 0 || p.paymentMethod.startsWith("مرتجع")
                            val typeTitle = if (isReturn) "🔄 مرتجع" else "📥 توريد"
                            val items = allPurchaseItems.filter { it.purchaseId == p.id }
                            val itemsText = if (items.isNotEmpty()) {
                                "\n الأصناف: " + items.joinToString(" | ") { "${it.itemName} (${Helpers.formatQuantity(java.lang.Math.abs(it.quantity))} حبة • بسعر: ${Helpers.formatWithCurrency(it.unitPrice, p.currency)})" }
                            } else ""
                            listOf(
                                p.date,
                                "$typeTitle #${p.id} - المورد: $supName$supRegionSuffix$itemsText",
                                p.currency,
                                Helpers.formatWithCurrency(java.lang.Math.abs(p.totalAmount), p.currency),
                                Helpers.formatWithCurrency(java.lang.Math.abs(p.paidAmount), p.currency),
                                Helpers.formatWithCurrency(java.lang.Math.abs(p.debtRemaining), p.currency),
                                p.paymentMethod
                            )
                        }
                        val periodCostYer = periodPurchases.filter { it.currency.contains("يمني") }.sumOf { it.totalAmount }
                        val periodCostSar = periodPurchases.filter { it.currency.contains("سعودي") }.sumOf { it.totalAmount }
                        val periodPaidYer = periodPurchases.filter { it.currency.contains("يمني") }.sumOf { it.paidAmount }
                        val periodPaidSar = periodPurchases.filter { it.currency.contains("سعودي") }.sumOf { it.paidAmount }
                        val periodDebtYer = periodPurchases.filter { it.currency.contains("يمني") }.sumOf { it.debtRemaining }
                        val periodDebtSar = periodPurchases.filter { it.currency.contains("سعودي") }.sumOf { it.debtRemaining }
                        val outstandingYer = purchases.sumOf { it.debtRemainingYer }
                        val outstandingSar = purchases.sumOf { it.debtRemainingSar }
                        
                        totals = buildMap {
                            put("إجمالي المشتريات بالريال اليمني", Helpers.formatWithCurrency(periodCostYer, "ريال يمني"))
                            put("إجمالي المشتريات بالريال السعودي", Helpers.formatWithCurrency(periodCostSar, "ريال سعودي"))
                            put("المسدد للموردين بالريال اليمني", Helpers.formatWithCurrency(periodPaidYer, "ريال يمني"))
                            put("المسدد للموردين بالريال السعودي", Helpers.formatWithCurrency(periodPaidSar, "ريال سعودي"))
                            put("الديون الجديدة بالريال اليمني", Helpers.formatWithCurrency(periodDebtYer, "ريال يمني"))
                            put("الديون الجديدة بالريال السعودي", Helpers.formatWithCurrency(periodDebtSar, "ريال سعودي"))
                            put("إجمالي الذمم والديون المتبقية المعلقة باليمني", Helpers.formatWithCurrency(outstandingYer, "ريال يمني"))
                            put("إجمالي الذمم والديون المتبقية المعلقة بالسعودي", Helpers.formatWithCurrency(outstandingSar, "ريال سعودي"))
                        }
                    } else {
                        val sup = selectedSupplier
                        if (sup != null) {
                            val filteredStatementPurchases = purchases.filter { it.supplierId == sup.id }.filter { p ->
                                Helpers.matchesPeriod(p.date, selectedPeriodStr, customPeriodValue, customType) &&
                                matchesCurrency(p.currency)
                            }.sortedWith { p1, p2 ->
                                val d1 = Helpers.parseToDateSafe(p1.date)
                                val d2 = Helpers.parseToDateSafe(p2.date)
                                val dateCompare = d1.compareTo(d2)
                                if (dateCompare != 0) {
                                    dateCompare
                                } else {
                                    val p1Items = allPurchaseItems.filter { it.purchaseId == p1.id }
                                    val p2Items = allPurchaseItems.filter { it.purchaseId == p2.id }
                                    
                                    val p1ItemNum = p1Items.mapNotNull { pi -> inventoryItems.find { it.id == pi.itemId }?.itemNumber }.firstOrNull() ?: ""
                                    val p2ItemNum = p2Items.mapNotNull { pi -> inventoryItems.find { it.id == pi.itemId }?.itemNumber }.firstOrNull() ?: ""
                                    
                                    val n1 = p1ItemNum.toIntOrNull()
                                    val n2 = p2ItemNum.toIntOrNull()
                                    
                                    if (n1 != null && n2 != null) {
                                        val numCompare = n1.compareTo(n2)
                                        if (numCompare != 0) numCompare else p1ItemNum.compareTo(p2ItemNum)
                                    } else if (n1 != null) {
                                        -1
                                    } else if (n2 != null) {
                                        1
                                    } else {
                                        val numStrCompare = p1ItemNum.compareTo(p2ItemNum)
                                        if (numStrCompare != 0) numStrCompare else p1.id.compareTo(p2.id)
                                    }
                                }
                            }

                            val sPurchasesAll = purchases.filter { it.supplierId == sup.id }
                            val totalOutstandingYer = sPurchasesAll.sumOf { it.debtRemainingYer }
                            val totalOutstandingSar = sPurchasesAll.sumOf { it.debtRemainingSar }

                            // Purchases (positive totalAmount)
                            val periodTotalPurchasesYer = filteredStatementPurchases.filter { it.totalAmount > 0 }.sumOf { it.totalAmountYer }
                            val periodTotalPurchasesSar = filteredStatementPurchases.filter { it.totalAmount > 0 }.sumOf { it.totalAmountSar }

                            // Returns (negative totalAmount or starts with "مرتجع")
                            val periodTotalReturnsYer = java.lang.Math.abs(filteredStatementPurchases.filter { it.totalAmount < 0 || it.paymentMethod.startsWith("مرتجع") }.sumOf { it.totalAmountYer })
                            val periodTotalReturnsSar = java.lang.Math.abs(filteredStatementPurchases.filter { it.totalAmount < 0 || it.paymentMethod.startsWith("مرتجع") }.sumOf { it.totalAmountSar })

                            // Paid amounts
                            val periodTotalPaidYer = filteredStatementPurchases.filter { it.totalAmount > 0 }.sumOf { it.paidAmountYer }
                            val periodTotalPaidSar = filteredStatementPurchases.filter { it.totalAmount > 0 }.sumOf { it.paidAmountSar }

                            // Refund amounts for returns
                            val periodTotalRefundsYer = java.lang.Math.abs(filteredStatementPurchases.filter { it.totalAmount < 0 || it.paymentMethod.startsWith("مرتجع") }.sumOf { it.paidAmountYer })
                            val periodTotalRefundsSar = java.lang.Math.abs(filteredStatementPurchases.filter { it.totalAmount < 0 || it.paymentMethod.startsWith("مرتجع") }.sumOf { it.paidAmountSar })

                            val sPurchasesBeforePeriod = sPurchasesAll.filter { p ->
                                Helpers.isBeforePeriod(p.date, selectedPeriodStr, customPeriodValue, customType)
                            }
                            val prevOutstandingYer = sPurchasesBeforePeriod.sumOf { it.debtRemainingYer }
                            val prevOutstandingSar = sPurchasesBeforePeriod.sumOf { it.debtRemainingSar }

                            val hasReturns = filteredStatementPurchases.any { it.totalAmount < 0 || it.paymentMethod.startsWith("مرتجع") }
                            val hasRemainingDebt = filteredStatementPurchases.any { it.debtRemaining > 0.0 || it.debtRemainingYer > 0.0 || it.debtRemainingSar > 0.0 }
                            val hasNotes = filteredStatementPurchases.any { purchase ->
                                val notesPart = Helpers.extractActualPaymentNotes(purchase.paymentMethod, purchase.bankName)
                                purchase.bankName.isNotEmpty() || notesPart.isNotEmpty()
                            }

                            val sHeaders = mutableListOf<String>()
                            sHeaders.add("التاريخ")
                            sHeaders.add("ضمار البيعة لليوم")
                            sHeaders.add("رقم الحوالة أو الإيداع")
                            if (hasNotes) {
                                sHeaders.add("الملاحظات")
                            }
                            sHeaders.add("نوع العملية")
                            sHeaders.add("القيمة الإجمالية")
                            sHeaders.add("المبلغ المسدد")
                            if (hasReturns) {
                                sHeaders.add("المسترد")
                            }
                            if (hasRemainingDebt) {
                                sHeaders.add("الآجل المتبقي")
                            }
                            headers = sHeaders

                            rows = filteredStatementPurchases.map { purchase ->
                                val isReturn = purchase.totalAmount < 0 || purchase.paymentMethod.startsWith("مرتجع")
                                val typeStr = if (purchase.totalAmount == 0.0) "💸 سداد" else if (isReturn) "🔄 مرتجع" else "📥 توريد"
                                val absTotal = java.lang.Math.abs(purchase.totalAmount)
                                val absPaid = java.lang.Math.abs(purchase.paidAmount)
                                val absDebt = java.lang.Math.abs(purchase.debtRemaining)
                                
                                val curLabel = if (isReturn) {
                                    if (purchase.totalAmountYer < 0 && purchase.totalAmountSar < 0) "ريال يمني / ريال سعودي"
                                    else if (purchase.totalAmountSar < 0) "ريال سعودي"
                                    else "ريال يمني"
                                } else {
                                    purchase.currency
                                }

                                val demarCell = buildString {
                                    val parts = mutableListOf<String>()
                                    if (purchase.demarYer > 0.0) {
                                        val typeSuffix = if (purchase.demarTypeYer.isNotEmpty()) " (${purchase.demarTypeYer})" else ""
                                        parts.add("يمني: ${Helpers.formatWithCurrency(purchase.demarYer, "ريال يمني")}$typeSuffix")
                                    }
                                    if (purchase.demarSar > 0.0) {
                                        val typeSuffix = if (purchase.demarTypeSar.isNotEmpty()) " (${purchase.demarTypeSar})" else ""
                                        parts.add("سعودي: ${Helpers.formatWithCurrency(purchase.demarSar, "ريال سعودي")}$typeSuffix")
                                    }
                                    if (parts.isEmpty()) {
                                        append("-")
                                    } else {
                                        append(parts.joinToString("\n"))
                                    }
                                }

                                val transferNoCell = buildString {
                                    val parts = mutableListOf<String>()
                                    if (purchase.demarNumberYer.isNotEmpty()) {
                                        parts.add("يمني: ${purchase.demarNumberYer}")
                                    }
                                    if (purchase.demarNumberSar.isNotEmpty()) {
                                        parts.add("سعودي: ${purchase.demarNumberSar}")
                                    }
                                    if (parts.isEmpty() && purchase.transferNumber.isNotEmpty()) {
                                        parts.add(purchase.transferNumber)
                                    }
                                    if (parts.isEmpty()) {
                                        append("-")
                                    } else {
                                        append(parts.joinToString("\n"))
                                    }
                                }

                                val notesCell = Helpers.extractSupplierStatementNotes(purchase.paymentMethod, purchase.bankName).ifEmpty { "-" }
                                
                                val hasDual = java.lang.Math.abs(purchase.totalAmountYer) > 0.0 && java.lang.Math.abs(purchase.totalAmountSar) > 0.0
                                val showYemeniOnly = selectedCurrency == "الريال اليمني"
                                val showSaudiOnly = selectedCurrency == "الريال السعودي"

                                val totalCell = if (showYemeniOnly) {
                                    Helpers.formatWithCurrency(java.lang.Math.abs(purchase.totalAmountYer), "ريال يمني")
                                } else if (showSaudiOnly) {
                                    Helpers.formatWithCurrency(java.lang.Math.abs(purchase.totalAmountSar), "ريال سعودي")
                                } else if (hasDual) {
                                    "يمني: ${Helpers.formatWithCurrency(java.lang.Math.abs(purchase.totalAmountYer), "ريال يمني")}\nسعودي: ${Helpers.formatWithCurrency(java.lang.Math.abs(purchase.totalAmountSar), "ريال سعودي")}"
                                } else {
                                    Helpers.formatWithCurrency(absTotal, curLabel)
                                }

                                val paidCell = if (showYemeniOnly) {
                                    Helpers.formatWithCurrency(java.lang.Math.abs(purchase.paidAmountYer), "ريال يمني")
                                } else if (showSaudiOnly) {
                                    Helpers.formatWithCurrency(java.lang.Math.abs(purchase.paidAmountSar), "ريال سعودي")
                                } else if (hasDual) {
                                    "يمني: ${Helpers.formatWithCurrency(java.lang.Math.abs(purchase.paidAmountYer), "ريال يمني")}\nسعودي: ${Helpers.formatWithCurrency(java.lang.Math.abs(purchase.paidAmountSar), "ريال سعودي")}"
                                } else {
                                    Helpers.formatWithCurrency(absPaid, curLabel)
                                }

                                val returnCell = if (isReturn) {
                                    if (showYemeniOnly) {
                                        Helpers.formatWithCurrency(java.lang.Math.abs(purchase.totalAmountYer), "ريال يمني")
                                    } else if (showSaudiOnly) {
                                        Helpers.formatWithCurrency(java.lang.Math.abs(purchase.totalAmountSar), "ريال سعودي")
                                    } else if (hasDual) {
                                        "يمني: ${Helpers.formatWithCurrency(java.lang.Math.abs(purchase.totalAmountYer), "ريال يمني")}\nسعودي: ${Helpers.formatWithCurrency(java.lang.Math.abs(purchase.totalAmountSar), "ريال سعودي")}"
                                    } else {
                                        Helpers.formatWithCurrency(absTotal, curLabel)
                                    }
                                } else {
                                    "-"
                                }

                                val debtCell = if (showYemeniOnly) {
                                    Helpers.formatWithCurrency(java.lang.Math.abs(purchase.debtRemainingYer), "ريال يمني")
                                } else if (showSaudiOnly) {
                                    Helpers.formatWithCurrency(java.lang.Math.abs(purchase.debtRemainingSar), "ريال سعودي")
                                } else if (hasDual) {
                                    "يمني: ${Helpers.formatWithCurrency(java.lang.Math.abs(purchase.debtRemainingYer), "ريال يمني")}\nسعودي: ${Helpers.formatWithCurrency(java.lang.Math.abs(purchase.debtRemainingSar), "ريال سعودي")}"
                                } else {
                                    Helpers.formatWithCurrency(absDebt, curLabel)
                                }

                                val rowCells = mutableListOf<String>()
                                rowCells.add(Helpers.formatDateTo29June2026(purchase.date)) // 1. التاريخ
                                rowCells.add(demarCell) // 2. ضمار صافي البيعة لليوم
                                rowCells.add(transferNoCell) // 3. رقم الحوالة أو الإيداع
                                if (hasNotes) {
                                    rowCells.add(notesCell) // 4. الملاحظات
                                }
                                rowCells.add(typeStr) // 5. نوع العملية
                                rowCells.add(if (purchase.totalAmount == 0.0) "-" else totalCell) // 6. القيمة الإجمالية
                                rowCells.add(paidCell) // 7. المبلغ المسدد
                                if (hasReturns) {
                                    rowCells.add(returnCell) // 8. المسترد
                                }
                                if (hasRemainingDebt) {
                                    rowCells.add(debtCell) // 9. الآجل المتبقي
                                }
                                rowCells
                            }

                            val pdfTotals = mutableMapOf<String, String>()
                            if (prevOutstandingYer > 0.0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["الرصيد السابق بالريال اليمني"] = Helpers.formatWithCurrency(prevOutstandingYer, "ريال يمني")
                            }
                            if (prevOutstandingSar > 0.0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["الرصيد السابق بالريال السعودي"] = Helpers.formatWithCurrency(prevOutstandingSar, "ريال سعودي")
                            }
                            if (periodTotalPurchasesYer > 0.0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["إجمالي المشتريات المستوردة بالريال اليمني"] = Helpers.formatWithCurrency(periodTotalPurchasesYer, "ريال يمني")
                            }
                            if (periodTotalPurchasesSar > 0.0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["إجمالي المشتريات المستوردة بالريال السعودي"] = Helpers.formatWithCurrency(periodTotalPurchasesSar, "ريال سعودي")
                            }
                            if (periodTotalReturnsYer > 0.0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["إجمالي مرتجعات البضاعة بالريال اليمني"] = Helpers.formatWithCurrency(periodTotalReturnsYer, "ريال يمني")
                            }
                            if (periodTotalReturnsSar > 0.0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["إجمالي مرتجعات البضاعة بالريال السعودي"] = Helpers.formatWithCurrency(periodTotalReturnsSar, "ريال سعودي")
                            }
                            if (periodTotalPaidYer > 0.0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["المسدد الفعلي للمورد بالريال اليمني"] = Helpers.formatWithCurrency(periodTotalPaidYer, "ريال يمني")
                            }
                            if (periodTotalPaidSar > 0.0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["المسدد الفعلي للمورد بالريال السعودي"] = Helpers.formatWithCurrency(periodTotalPaidSar, "ريال سعودي")
                            }
                            if (periodTotalRefundsYer > 0.0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["المسترد الفعلي للمرتجع بالريال اليمني"] = Helpers.formatWithCurrency(periodTotalRefundsYer, "ريال يمني")
                            }
                            if (periodTotalRefundsSar > 0.0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["المسترد الفعلي للمرتجع بالريال السعودي"] = Helpers.formatWithCurrency(periodTotalRefundsSar, "ريال سعودي")
                            }
                            if (totalOutstandingYer > 0.0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["المديونية الكلية المستحقة له بالريال اليمني"] = Helpers.formatWithCurrency(totalOutstandingYer, "ريال يمني")
                            }
                            if (totalOutstandingSar > 0.0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                pdfTotals["المديونية الكلية المستحقة له بالريال السعودي"] = Helpers.formatWithCurrency(totalOutstandingSar, "ريال سعودي")
                            }
                            totals = pdfTotals
                        }
                    }
                }
                "قسم المصروفات والمصاريف اليومية" -> {
                    val matches = expenses.filter {
                        Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) &&
                        matchesCurrency(it.currency ?: "ريال يمني") &&
                        (selectedSubReport == "الكل" || it.category == selectedSubReport)
                    }
                    val sortedMatches = matches.sortedBy { it.date }
                    headers = listOf("التاريخ", "التصنيف", "المبلغ المصروف", "العملة", "البيان والملاحظات")
                    rows = sortedMatches.map {
                        listOf(it.date, it.category, Helpers.formatWithCurrency(it.amount, it.currency ?: "ريال يمني"), it.currency ?: "ريال يمني", it.notes)
                    }
                    val totYer = matches.filter { (it.currency ?: "ريال يمني").contains("يمني") }.sumOf { it.amount }
                    val totSar = matches.filter { (it.currency ?: "ريال يمني").contains("سعودي") }.sumOf { it.amount }
                    totals = buildMap {
                        if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                            put("إجمالي المصروفات بالريال اليمني", Helpers.formatWithCurrency(totYer, "ريال يمني"))
                        }
                        if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                            put("إجمالي المصروفات بالريال السعودي", Helpers.formatWithCurrency(totSar, "ريال سعودي"))
                        }
                    }
                }
                "قسم التقارير الحسابية المتقدمة" -> {
                    val filteredInvoices = invoices.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }
                    val filteredExpenses = expenses.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }
                    val filteredPurchases = purchases.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }
                    val filteredTaxHistory = taxHistory.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }

                    headers = listOf("التاريخ", "المؤشر المحاسبي", "القيمة بالريال اليمني", "القيمة بالريال السعودي")
                    val combinedList = mutableListOf<List<String>>()
                    
                    val sYer = filteredInvoices.sumOf { it.totalAmountYer }
                    val sSar = filteredInvoices.sumOf { it.totalAmountSar }
                    val pYer = filteredPurchases.sumOf { it.totalAmountYer }
                    val pSar = filteredPurchases.sumOf { it.totalAmountSar }
                    val exYer = filteredExpenses.filter { (it.currency ?: "ريال يمني").contains("يمني") }.sumOf { it.amount }
                    val exSar = filteredExpenses.filter { (it.currency ?: "ريال يمني").contains("سعودي") }.sumOf { it.amount }
                    
                    combinedList.add(listOf(pValDetail, "إجمالي الإيرادات والمبيعات", Helpers.formatWithCurrency(sYer, "ريال يمني"), Helpers.formatWithCurrency(sSar, "ريال سعودي")))
                    combinedList.add(listOf(pValDetail, "تكلفة السلع والمشتريات", Helpers.formatWithCurrency(pYer, "ريال يمني"), Helpers.formatWithCurrency(pSar, "ريال سعودي")))
                    combinedList.add(listOf(pValDetail, "إجمالي المصاريف العامة", Helpers.formatWithCurrency(exYer, "ريال يمني"), Helpers.formatWithCurrency(exSar, "ريال سعودي")))
                    
                    rows = combinedList

                    val profitYer = sYer - pYer - exYer - filteredTaxHistory.sumOf { it.taxAmount } - filteredTaxHistory.sumOf { it.stallOutflow } - filteredTaxHistory.sumOf { it.laborOutflow }
                    val profitSar = sSar - pSar - exSar

                    totals = buildMap {
                        if (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                            val keyYer = if (profitYer >= 0) "صافي الربح بالريال اليمني" else "صافي الخسارة بالريال اليمني"
                            put(keyYer, Helpers.formatWithCurrency(profitYer, "ريال يمني"))
                        }
                        if (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً") {
                            val keySar = if (profitSar >= 0) "صافي الربح بالريال السعودي" else "صافي الخسارة بالريال السعودي"
                            put(keySar, Helpers.formatWithCurrency(profitSar, "ريال سعودي"))
                        }
                    }
                }
                "قسم الأرشيف الكلي للسجلات" -> {
                    val matches = mutableListOf<List<String>>()

                    if (selectedSubReport == "الكل" || selectedSubReport == "المبيعات") {
                        invoices.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }.forEach { inv ->
                            if (inv.totalAmountYer > 0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                matches.add(listOf(inv.date, "مبيعات", Helpers.formatWithCurrency(inv.totalAmountYer, "ريال يمني"), "ريال يمني", "فاتورة مبيعات رقم ${inv.id} للعميل ${inv.customerName}"))
                            }
                            if (inv.totalAmountSar > 0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                matches.add(listOf(inv.date, "مبيعات", Helpers.formatWithCurrency(inv.totalAmountSar, "ريال سعودي"), "ريال سعودي", "فاتورة مبيعات رقم ${inv.id} للعميل ${inv.customerName}"))
                            }
                        }
                    }
                    if (selectedSubReport == "الكل" || selectedSubReport == "المشتريات") {
                        purchases.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) }.forEach { pur ->
                            val supName = suppliers.find { it.id == pur.supplierId }?.name ?: "غير محدد"
                            if (pur.totalAmountYer > 0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                matches.add(listOf(pur.date, "مشتريات", Helpers.formatWithCurrency(pur.totalAmountYer, "ريال يمني"), "ريال يمني", "فاتورة توريد وشراء للمورد $supName"))
                            }
                            if (pur.totalAmountSar > 0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                matches.add(listOf(pur.date, "مشتريات", Helpers.formatWithCurrency(pur.totalAmountSar, "ريال سعودي"), "ريال سعودي", "فاتورة توريد وشراء للمورد $supName"))
                            }
                        }
                    }
                    if (selectedSubReport == "الكل" || selectedSubReport == "المصروفات") {
                        expenses.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) && matchesCurrency(it.currency ?: "ريال يمني") }.forEach { exp ->
                            matches.add(listOf(exp.date, "مصروفات", Helpers.formatWithCurrency(exp.amount, exp.currency ?: "ريال يمني"), exp.currency ?: "ريال يمني", exp.notes))
                        }
                    }
                    if (selectedSubReport == "الكل" || selectedSubReport == "الحوالات") {
                        transfers.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) && matchesCurrency(it.currency) }.forEach { tr ->
                            matches.add(listOf(tr.date, "حوالة مالية", Helpers.formatWithCurrency(tr.amount, tr.currency), tr.currency, "حوالة صادرة من ${tr.sender} إلى ${tr.receiver}"))
                        }
                    }
                    if (selectedSubReport == "الكل" || selectedSubReport == "الديون") {
                        invoices.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) && (it.debtAmountYer > 0 || it.debtAmountSar > 0) }.forEach { inv ->
                            if (inv.debtAmountYer > 0 && (selectedCurrency == "الريال اليمني" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                matches.add(listOf(inv.date, "دين عميل", Helpers.formatWithCurrency(inv.debtAmountYer, "ريال يمني"), "ريال يمني", "دين متبقي من فاتورة مبيعات رقم ${inv.id} للعميل ${inv.customerName}"))
                            }
                            if (inv.debtAmountSar > 0 && (selectedCurrency == "الريال السعودي" || selectedCurrency == "الريال اليمني والريال السعودي معاً")) {
                                matches.add(listOf(inv.date, "دين عميل", Helpers.formatWithCurrency(inv.debtAmountSar, "ريال سعودي"), "ريال سعودي", "دين متبقي من فاتورة مبيعات رقم ${inv.id} للعميل ${inv.customerName}"))
                            }
                        }
                    }
                    if (selectedSubReport == "الكل" || selectedSubReport == "التحصيلات") {
                        customerPayments.filter { Helpers.matchesPeriod(it.date, selectedPeriodStr, customPeriodValue, customType) && matchesCurrency(it.currency ?: "ريال يمني") }.forEach { pay ->
                            val custName = customers.find { it.id == pay.customerId }?.name ?: "عميل مجهول"
                            matches.add(listOf(pay.date, "تحصيل دفعة", Helpers.formatWithCurrency(pay.amount, pay.currency ?: "ريال يمني"), pay.currency ?: "ريال يمني", "سداد دفعة من العميل $custName: ${pay.notes ?: "سند تحصيل"}"))
                        }
                    }

                    val sortedMatches = matches.sortedBy { it[0] }
                    headers = listOf("التاريخ", "نوع السجل", "المبلغ والعملة", "العملة", "تفاصيل البند والملاحظات")
                    rows = sortedMatches
                    totals = mapOf("إجمالي العمليات المجرودة بالأرشيف" to "${matches.size} عملية مؤرشفة")
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        StatementData(headers, rows, totals)
    }

    fun triggerExport(shareToWhatsApp: Boolean) {
        val bAppName = com.example.util.BrandingManager.appName.ifEmpty { "وكالة طوفان الأقصى" }
        
        var title = "كشف حساب: ${selectedSection}${if (selectedSubReport.isNotEmpty()) " - $selectedSubReport" else ""}"
        var customDate = pValDetail
        var reportPeriod = pLabel

        if (selectedSection == "قسم فاتورة ومبيعات جديدة") {
            val tPeriodStr = when (selectedPeriodStr) {
                "يومي" -> "اليومي"
                "أسبوعي" -> "الأسبوعي"
                "شهري" -> "الشهري"
                "سنوي" -> "السنوي"
                "تقويم مخصص" -> "الخاص بالفترة المحدد ($customPeriodValue)"
                else -> "الدوري"
            }
            title = "تقرير المبيعات $tPeriodStr $bAppName"
            customDate = if (selectedPeriodStr == "تقويم مخصص") customPeriodValue else Helpers.getCurrentDateTime()
            reportPeriod = if (selectedPeriodStr == "تقويم مخصص") "$customType : $customPeriodValue" else selectedPeriodStr
        } else if (selectedSection == "قسم إدارة مخزون القات") {
            if (selectedSubReport == "تقرير حركة المخزون والمبيعات بالتفصيل") {
                val tPeriodStr = when (selectedPeriodStr) {
                    "يومي" -> "اليومي"
                    "أسبوعي" -> "الأسبوعي (${Helpers.formatCustomPeriodToArabic("أسبوعي", customPeriodValue)})"
                    "شهري" -> "الشهري"
                    "سنوي" -> "السنوي"
                    "تقويم مخصص" -> "الخاص بالفترة المحدد ($customPeriodValue)"
                    else -> "الدوري"
                }
                title = "التقرير $tPeriodStr لحركة مخزن $bAppName"
                customDate = if (selectedPeriodStr == "تقويم مخصص") customPeriodValue else Helpers.getCurrentDateTime()
                reportPeriod = if (selectedPeriodStr == "أسبوعي") Helpers.formatCustomPeriodToArabic("أسبوعي", customPeriodValue) else if (selectedPeriodStr == "تقويم مخصص") "$customPeriodType : $customPeriodValue" else selectedPeriodStr
            } else if (selectedSubReport == "تقرير جرد وتقييم المخزون الدوري") {
                title = "كشف تقييم وجرد المخزون الدوري للمبيعات - $bAppName"
                customDate = if (selectedPeriodStr == "تقويم مخصص") customPeriodValue else Helpers.getCurrentDateTime()
                reportPeriod = if (selectedPeriodStr == "أسبوعي") Helpers.formatCustomPeriodToArabic("أسبوعي", customPeriodValue) else if (selectedPeriodStr == "تقويم مخصص") "$customPeriodType : $customPeriodValue" else selectedPeriodStr
            }
        } else if (selectedSection == "قسم كشف الموردين والشراء") {
            if (selectedSubReport == "تقارير المشتريات والتوريد للمفرش") {
                val tPrefix = when (selectedPeriodStr) {
                    "يومي" -> "تقرير يومي"
                    "أسبوعي" -> "تقرير أسبوعي"
                    "شهري" -> "تقرير شهري"
                    "سنوي" -> "تقرير سنوي"
                    "تقويم مخصص" -> "التقرير المخصص ($customPeriodValue)"
                    else -> "تقرير دوري"
                }
                title = "$tPrefix مشتريات وتوريد $bAppName التفصيلي"
                customDate = if (selectedPeriodStr == "تقويم مخصص") customPeriodValue else Helpers.getCurrentDateTime()
                reportPeriod = if (selectedPeriodStr == "أسبوعي") Helpers.formatCustomPeriodToArabic("أسبوعي", customPeriodValue) else selectedPeriodStr
            } else if (selectedSubReport == "كشف حساب المورد التفصيلي" && selectedSupplier != null) {
                val sup = selectedSupplier!!
                val tPrefix = when (selectedPeriodStr) {
                    "يومي" -> "تقرير يومي"
                    "أسبوعي" -> "تقرير أسبوعي"
                    "شهري" -> "تقرير شهري"
                    "سنوي" -> "تقرير سنوي"
                    "تقويم مخصص" -> "التقرير المخصص ($customPeriodValue)"
                    else -> "تقرير دوري"
                }
                title = "$tPrefix كشف حساب المورد التفصيلي: ${sup.name}" + if (sup.region.isNotEmpty()) " (${sup.region})" else ""
                customDate = if (selectedPeriodStr == "تقويم مخصص") customPeriodValue else Helpers.getCurrentDateTime()
                reportPeriod = if (selectedPeriodStr == "أسبوعي") Helpers.formatCustomPeriodToArabic("أسبوعي", customPeriodValue) else selectedPeriodStr
            }
        } else if (selectedSection == "قسم دليل وحسابات العملاء") {
            if (selectedSubReport == "كشف حساب وتفاصيل العميل" && selectedCustomer != null) {
                val cust = selectedCustomer!!
                val tPrefix = when (selectedPeriodStr) {
                    "يومي" -> "تقرير يومي"
                    "أسبوعي" -> "تقرير أسبوعي"
                    "شهري" -> "تقرير شهري"
                    "سنوي" -> "تقرير سنوي"
                    "تقويم مخصص" -> "التقرير المخصص ($customPeriodValue)"
                    else -> "تقرير دوري"
                }
                title = "$tPrefix كشف حساب وتفاصيل العميل: ${cust.name}" + if (cust.phone.isNotEmpty()) " (${cust.phone})" else ""
                customDate = if (selectedPeriodStr == "تقويم مخصص") customPeriodValue else Helpers.getCurrentDateTime()
                reportPeriod = if (selectedPeriodStr == "أسبوعي") Helpers.formatCustomPeriodToArabic("أسبوعي", customPeriodValue) else selectedPeriodStr
            } else if (selectedSubReport == "تقرير حسابات الديون والتحصيلات") {
                val tPrefix = when (selectedPeriodStr) {
                    "يومي" -> "تقرير يومي"
                    "أسبوعي" -> "تقرير أسبوعي"
                    "شهري" -> "تقرير شهري"
                    "سنوي" -> "تقرير سنوي"
                    "تقويم مخصص" -> "التقرير المخصص ($customPeriodValue)"
                    else -> "تقرير دوري"
                }
                title = "$tPrefix ديون وتحصيلات عملاء $bAppName"
                customDate = if (selectedPeriodStr == "تقويم مخصص") customPeriodValue else Helpers.getCurrentDateTime()
                reportPeriod = if (selectedPeriodStr == "أسبوعي") Helpers.formatCustomPeriodToArabic("أسبوعي", customPeriodValue) else selectedPeriodStr
            }
        }

        val receiverNameParam = if (selectedSection == "قسم إدارة مخزون القات" && selectedSubReport == "تقرير حركة المخزون والمبيعات بالتفصيل") {
            selectedQatReceiver
        } else null

        Helpers.generatePdfAndShare(
            context = context,
            title = title,
            headers = reportData.headers,
            rows = reportData.rows,
            totals = reportData.totals,
            customDate = customDate,
            reportPeriod = reportPeriod,
            shareToWhatsApp = shareToWhatsApp,
            receiverName = receiverNameParam
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { AgencyAppBarTitle("كشف حساب وحركة السجلات") },
                navigationIcon = {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = PalWhitePure)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PalBlackNormal)
            )
        },
        containerColor = PalBlackDark
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            // Dropdown 1: Main Section
            StatementDropdown(
                label = "اختر القسم المطلوب لعمل كشف الحساب 📁:",
                selectedOption = selectedSection,
                options = sectionsList,
                optionToString = { it },
                onOptionSelected = { selectedSection = it }
            )

            // Dropdown 2: Sub-report (visible if available)
            if (subReportsList.isNotEmpty()) {
                StatementDropdown(
                    label = "اختر نوع التقرير الفرعي 📊:",
                    selectedOption = selectedSubReport,
                    options = subReportsList,
                    optionToString = { it },
                    onOptionSelected = { selectedSubReport = it }
                )
            }

            // Customer selection if selectedSubReport is "كشف حساب وتفاصيل العميل"
            if (selectedSection == "قسم دليل وحسابات العملاء" && selectedSubReport == "كشف حساب وتفاصيل العميل" && customers.isNotEmpty()) {
                StatementDropdown(
                    label = "اختر العميل المعني 👤:",
                    selectedOption = selectedCustomer?.name ?: "غير محدد",
                    options = customers,
                    optionToString = { it.name },
                    onOptionSelected = { selectedCustomer = it }
                )
            }

            // Supplier selection if selectedSubReport is "كشف حساب المورد التفصيلي"
            if (selectedSection == "قسم كشف الموردين والشراء" && selectedSubReport == "كشف حساب المورد التفصيلي" && suppliers.isNotEmpty()) {
                StatementDropdown(
                    label = "اختر المورد المعني 🚚:",
                    selectedOption = selectedSupplier?.name ?: "غير محدد",
                    options = suppliers,
                    optionToString = { it.name },
                    onOptionSelected = { selectedSupplier = it }
                )
            }

            // Receiver selection if Qat inventory detailed report is chosen
            if (selectedSection == "قسم إدارة مخزون القات" && selectedSubReport == "تقرير حركة المخزون والمبيعات بالتفصيل") {
                val registeredReceivers = remember(allWeights) {
                    listOf(
                        "الكل",
                        "عرض تقرير جميع المستلمين (بدون تصفية)",
                        "أصناف بدون مستلم ❌"
                    ) + allWeights.map { weight ->
                        "${weight.receiverName} 👤 (${weight.date} | ${weight.weight} كجم) [ID: ${weight.id}]"
                    }
                }
                StatementDropdown(
                    label = "اختر مستلم مخزون القات 👤:",
                    selectedOption = selectedQatReceiver,
                    options = registeredReceivers,
                    optionToString = { it },
                    onOptionSelected = { selectedQatReceiver = it }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Section 3: Time period selection tabs
            Text("تحديد الفترة الزمنية والتقويم 📅:", color = PalWhiteSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            ScrollableTabRow(
                selectedTabIndex = selectedPeriodIndex,
                containerColor = PalBlackNormal,
                contentColor = PalGreenLight,
                edgePadding = 8.dp
            ) {
                Tab(selected = selectedPeriodIndex == 0, onClick = { selectedPeriodStr = "يومي" }, text = { Text("يومي", fontSize = 12.sp) })
                Tab(selected = selectedPeriodIndex == 1, onClick = { selectedPeriodStr = "أسبوعي" }, text = { Text("أسبوعي", fontSize = 12.sp) })
                Tab(selected = selectedPeriodIndex == 2, onClick = { selectedPeriodStr = "شهري" }, text = { Text("شهري", fontSize = 12.sp) })
                Tab(selected = selectedPeriodIndex == 3, onClick = { selectedPeriodStr = "سنوي" }, text = { Text("سنوي", fontSize = 12.sp) })
                Tab(selected = selectedPeriodIndex == 4, onClick = { selectedPeriodStr = "تقويم مخصص" }, text = { Text("تقويم مخصص", fontSize = 12.sp, fontWeight = FontWeight.Bold) })
            }

            // Weekly picker ui if weekly is selected
            if (selectedPeriodIndex == 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PalBlackNormal, RoundedCornerShape(12.dp))
                        .border(BorderStroke(1.dp, PalBlackLight), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "تحديد الشهر والسنة للأسبوع المحاسبي ⏳:",
                        color = PalWhiteSoft,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                try {
                                    val parts = accountingWeekYearMonth.split("-")
                                    var year = parts[0].toInt()
                                    var month = parts[1].toInt()
                                    month -= 1
                                    if (month < 1) {
                                        month = 12
                                        year -= 1
                                    }
                                    accountingWeekYearMonth = String.format("%04d-%02d", year, month)
                                } catch (e: Exception) {}
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "الشهر السابق", tint = PalGreenLight)
                        }

                        val mParts = accountingWeekYearMonth.split("-")
                        val yearStr = mParts.getOrNull(0) ?: ""
                        val monthNum = mParts.getOrNull(1)?.toIntOrNull() ?: 1
                        val arabicMonths = arrayOf(
                            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
                            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
                        )
                        val monthName = arabicMonths.getOrElse(monthNum - 1) { "يناير" }

                        Text(
                            text = "$monthName $yearStr",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = {
                                try {
                                    val parts = accountingWeekYearMonth.split("-")
                                    var year = parts[0].toInt()
                                    var month = parts[1].toInt()
                                    month += 1
                                    if (month > 12) {
                                        month = 1
                                        year += 1
                                    }
                                    accountingWeekYearMonth = String.format("%04d-%02d", year, month)
                                } catch (e: Exception) {}
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "الشهر التالي", tint = PalGreenLight)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "اختر الأسبوع من هذا الشهر:",
                        color = PalWhiteSoft,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (1..5).forEach { w ->
                            val isSel = accountingWeekNum == w
                            val weekLabels = arrayOf("", "الأول", "الثاني", "الثالث", "الرابع", "الخامس")
                            val label = "الأسبوع ${weekLabels.getOrElse(w) { w.toString() }}"
                            
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSel) PalGreenNormal else PalBlackLight)
                                    .clickable { accountingWeekNum = w }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSel) Color.White else Color.Gray,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Custom selector if custom is selected
            if (selectedPeriodIndex == 4) {
                UnifiedPeriodSelector(
                    initialType = customPeriodType,
                    initialValue = customPeriodValue,
                    onPeriodChanged = { type, finalVal ->
                        customPeriodType = type
                        customPeriodValue = finalVal
                    }
                )
            }

            // Section 4: Currency Selection Toggle Buttons
            Text("تصفية وفلترة نوع العملة 💱:", color = PalWhiteSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("الريال اليمني", "الريال السعودي", "الريال اليمني والريال السعودي معاً").forEach { curr ->
                    val isSel = selectedCurrency == curr
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) PalGreenNormal else PalBlackNormal)
                            .border(BorderStroke(1.dp, if (isSel) PalGreenLight else PalBlackLight), RoundedCornerShape(10.dp))
                            .clickable { selectedCurrency = curr }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = curr,
                            color = if (isSel) Color.White else PalWhiteSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Section 5: Real-time Statistics / Summaries Cards based on filter!
            Text("إحصائيات الإجماليات للفترة الحالية ($pLabel)", color = PalWhitePure, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            
            // Render specific statistics view per section
            Card(
                colors = CardDefaults.cardColors(containerColor = PalBlackNormal),
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, PalBlackLight)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (reportData.totals.isEmpty()) {
                        Text(
                            text = "لا توجد إحصائيات متوفرة لهذه التصفية.",
                            color = PalWhiteSoft,
                            fontSize = 12.sp
                        )
                    } else {
                        reportData.totals.forEach { (key, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$key:",
                                    color = PalWhiteSoft,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = value,
                                    color = PalGreenLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Section 5b: Interactive Records Preview List (100% in sync with report)
            Text(
                text = "معاينة السجلات المشمولة بالتقرير (${reportData.rows.size})",
                color = PalWhitePure,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )

            if (reportData.rows.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PalBlackNormal),
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, PalBlackLight)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "لا توجد عمليات مسجلة خلال الفترة والتصفية المحددة.",
                            color = PalWhiteSoft,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                reportData.rows.forEachIndexed { index, row ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PalBlackNormal),
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, PalBlackLight)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "سجل رقم #${index + 1}",
                                    color = PalGreenLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                if (reportData.headers.isNotEmpty() && row.isNotEmpty()) {
                                    Text(
                                        text = row[0],
                                        color = PalWhiteSoft,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            
                            Divider(color = PalBlackLight, thickness = 0.5.dp)

                            // Render all other columns
                            for (i in 1 until row.size) {
                                if (i < reportData.headers.size) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = reportData.headers[i] + ":",
                                            color = PalWhiteSoft,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = row[i],
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Section 6: Action Buttons (Print and Share to WhatsApp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Button 1: Export PDF & Print
                Button(
                    onClick = { triggerExport(shareToWhatsApp = false) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PalGreenNormal),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("طباعة كشف PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                // Button 2: Share to WhatsApp
                Button(
                    onClick = { triggerExport(shareToWhatsApp = true) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)), // WhatsApp Brand Green
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مشاركة عبر واتساب", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> StatementDropdown(
    label: String,
    selectedOption: String,
    options: List<T>,
    optionToString: (T) -> String,
    onOptionSelected: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = label, color = PalWhiteSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(PalBlackLight, RoundedCornerShape(12.dp))
                .border(BorderStroke(1.dp, PalBlackLight), RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = selectedOption, color = Color.White, fontSize = 13.sp)
                Icon(
                    if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = PalGreenLight
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .background(PalBlackLight)
                    .border(BorderStroke(1.dp, PalBlackNormal), RoundedCornerShape(12.dp))
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionToString(option), color = Color.White) },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
