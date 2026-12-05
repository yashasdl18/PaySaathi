package com.paysaathi.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paysaathi.app.data.export.AndroidExportHelper
import com.paysaathi.app.domain.export.TransactionCsvExporter
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.ui.components.PaySathiEmptyStateCard
import com.paysaathi.app.ui.history.HistoryUiState
import com.paysaathi.app.ui.history.RealAttemptSortOrder
import com.paysaathi.app.ui.history.RealAttemptStatusFilter
import com.paysaathi.app.ui.history.TransactionAmountFilter
import com.paysaathi.app.ui.history.TransactionDateFilter
import com.paysaathi.app.ui.history.TransactionRiskFilter
import com.paysaathi.app.ui.history.TransactionSortOrder
import com.paysaathi.app.ui.history.TransactionStatusFilter
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors

private enum class CsvExportScope {
    ALL,
    FILTERED,
}

enum class HistoryLedgerTab {
    DEMO_LEDGER,
    REAL_UPI_ATTEMPTS,
}

@Composable
fun HistoryScreen(
    uiState: HistoryUiState = HistoryUiState(isLoading = false),
    onSearchQueryChange: (String) -> Unit = {},
    onStatusFilterChange: (TransactionStatusFilter) -> Unit = {},
    onRiskFilterChange: (TransactionRiskFilter) -> Unit = {},
    onDateFilterChange: (TransactionDateFilter) -> Unit = {},
    onAmountFilterChange: (TransactionAmountFilter) -> Unit = {},
    onSortOrderChange: (TransactionSortOrder) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onRealStatusFilterChange: (RealAttemptStatusFilter) -> Unit = {},
    onRealSortOrderChange: (RealAttemptSortOrder) -> Unit = {},
    onClearRealFilters: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onTransactionClick: (String) -> Unit = {},
    onRealAttemptClick: (String) -> Unit = {},
    onOpenInsights: () -> Unit = {},
    initialLedgerTab: HistoryLedgerTab = HistoryLedgerTab.DEMO_LEDGER,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val semantic = MaterialTheme.paySathiColors
    var activeTab by remember(initialLedgerTab) { mutableStateOf(initialLedgerTab) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportScope by remember { mutableStateOf(CsvExportScope.ALL) }
    var exportStatusMessage by remember { mutableStateOf<String?>(null) }

    val selectedRecordsForExport = remember(exportScope, uiState.allTransactions, uiState.transactions) {
        if (exportScope == CsvExportScope.FILTERED) uiState.transactions else uiState.allTransactions
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            val csv = TransactionCsvExporter.exportToCsv(selectedRecordsForExport)
            val saved = AndroidExportHelper.writeTextToUri(context, uri, csv)
            exportStatusMessage = if (saved) {
                "Exported ${selectedRecordsForExport.size} demo record(s) to CSV."
            } else {
                "Unable to save CSV file."
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Transaction History",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = if (activeTab == HistoryLedgerTab.DEMO_LEDGER) {
                            "Locally persisted simulated UPI demo payments"
                        } else {
                            "Real UPI app initiations (status not bank-verified)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenInsights,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = "Open Transaction Insights",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = { showExportDialog = true },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = "Export CSV",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh history",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        if (exportStatusMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.safeContainer,
                    border = BorderStroke(1.dp, semantic.safeBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = exportStatusMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = semantic.safeContent,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        // Ledger Switcher: Demo Ledger vs Real UPI Attempts (strictly separated)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = activeTab == HistoryLedgerTab.DEMO_LEDGER,
                    onClick = { activeTab = HistoryLedgerTab.DEMO_LEDGER },
                    label = {
                        Text(
                            text = "Demo Ledger (${uiState.totalTransactionCount})",
                            fontWeight = if (activeTab == HistoryLedgerTab.DEMO_LEDGER) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NavyPrimary,
                        selectedLabelColor = Color.White,
                    ),
                )
                FilterChip(
                    selected = activeTab == HistoryLedgerTab.REAL_UPI_ATTEMPTS,
                    onClick = { activeTab = HistoryLedgerTab.REAL_UPI_ATTEMPTS },
                    label = {
                        Text(
                            text = "Real UPI Attempts (${uiState.allRealAttempts.size})",
                            fontWeight = if (activeTab == HistoryLedgerTab.REAL_UPI_ATTEMPTS) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TealAccent,
                        selectedLabelColor = Color.White,
                    ),
                )
            }
        }

        // Valid Simulated Payment Totals Card (excludes failed, cancelled, and real UPI attempts)
        if (activeTab == HistoryLedgerTab.DEMO_LEDGER && uiState.totalTransactionCount > 0) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Simulated Total (Successful)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                                Text(
                                    text = PaymentAmountValidator.formatInr(uiState.validTotalPaise),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TealAccent.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, Color(0xFF5EEAD4).copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = "DEMO ONLY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF99F6E4),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Text(
                            text = "${uiState.totalTransactionCount} total · ${uiState.successTransactionCount} successful · ${uiState.failedTransactionCount} failed (simulated)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        // Search Field (recipient name, UPI ID, note, or transaction ID)
        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search transactions or UPI IDs") },
                supportingText = { Text("Search by recipient name, UPI ID, note, or transaction ID") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                    )
                },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Combined Filters & Sort Controls (for Demo Ledger)
        if (activeTab == HistoryLedgerTab.DEMO_LEDGER) {
            item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Status Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TransactionStatusFilter.entries.forEach { option ->
                        val selected = uiState.statusFilter == option
                        FilterChip(
                            selected = selected,
                            onClick = { onStatusFilterChange(option) },
                            label = {
                                Text(
                                    text = option.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyPrimary,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }

                // Risk Classification Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TransactionRiskFilter.entries.forEach { riskOption ->
                        val selected = uiState.riskFilter == riskOption
                        FilterChip(
                            selected = selected,
                            onClick = { onRiskFilterChange(riskOption) },
                            label = {
                                Text(
                                    text = riskOption.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TealAccent,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }

                // Date Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TransactionDateFilter.entries.forEach { dateOption ->
                        val selected = uiState.dateFilter == dateOption
                        FilterChip(
                            selected = selected,
                            onClick = { onDateFilterChange(dateOption) },
                            label = {
                                Text(
                                    text = dateOption.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyPrimary,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }

                // Amount Filter & Sort Order Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TransactionAmountFilter.entries.forEach { amountOption ->
                        val selected = uiState.amountFilter == amountOption
                        FilterChip(
                            selected = selected,
                            onClick = { onAmountFilterChange(amountOption) },
                            label = {
                                Text(
                                    text = amountOption.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TealAccent,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TransactionSortOrder.entries.forEach { sortOption ->
                        val selected = uiState.sortOrder == sortOption
                        FilterChip(
                            selected = selected,
                            onClick = { onSortOrderChange(sortOption) },
                            label = {
                                Text(
                                    text = sortOption.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyPrimary,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }

                if (uiState.hasActiveFilters) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Showing ${uiState.transactions.size} of ${uiState.totalTransactionCount} records",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterListOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Filters", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            }
        }

        if (activeTab == HistoryLedgerTab.DEMO_LEDGER) {
            if (uiState.transactions.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    if (uiState.totalTransactionCount == 0) {
                        PaySathiEmptyStateCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "Your transactions will appear here.",
                            description = "Scan a UPI QR code and complete a simulated demo payment to see local records stored on your device.",
                            accentColor = semantic.tealText,
                            iconBackground = semantic.navyContainer,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PaySathiEmptyStateCard(
                                icon = Icons.Rounded.Search,
                                title = "No matching demo transactions",
                                description = "Try adjusting your recipient search, date, amount, status, or risk filter.",
                                accentColor = semantic.navyText,
                                iconBackground = semantic.navyContainer,
                            )
                            OutlinedButton(
                                onClick = onClearFilters,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("Clear Filters", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(
                    items = uiState.transactions,
                    key = { it.id },
                ) { transaction ->
                    SimulatedTransactionCard(
                        transaction = transaction,
                        onClick = { onTransactionClick(transaction.id) },
                    )
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RealAttemptStatusFilter.entries.forEach { statusOption ->
                            val selected = uiState.realStatusFilter == statusOption
                            FilterChip(
                                selected = selected,
                                onClick = { onRealStatusFilterChange(statusOption) },
                                label = {
                                    Text(
                                        text = statusOption.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimary,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RealAttemptSortOrder.entries.forEach { sortOption ->
                            val selected = uiState.realSortOrder == sortOption
                            FilterChip(
                                selected = selected,
                                onClick = { onRealSortOrderChange(sortOption) },
                                label = {
                                    Text(
                                        text = sortOption.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TealAccent,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }

                    if (uiState.hasActiveRealFilters) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Showing ${uiState.realAttempts.size} of ${uiState.allRealAttempts.size} real attempts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = onClearRealFilters,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterListOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset Filters", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (uiState.allRealAttempts.isNotEmpty()) {
                item {
                    val initiatedCount = uiState.allRealAttempts.count {
                        it.status == RealPaymentAttemptStatus.INITIATED
                    }
                    val unverifiedSuccessCount = uiState.allRealAttempts.count {
                        it.status == RealPaymentAttemptStatus.SUCCESS_UNVERIFIED
                    }
                    val pendingOrCancelledCount = uiState.allRealAttempts.count {
                        it.status == RealPaymentAttemptStatus.PENDING_UNVERIFIED ||
                            it.status == RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED ||
                            it.status == RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION
                    }
                    val failedCount = uiState.allRealAttempts.count {
                        it.status == RealPaymentAttemptStatus.FAILED_UNVERIFIED ||
                            it.status == RealPaymentAttemptStatus.LAUNCH_FAILED
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Real UPI Attempts Summary",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = semantic.cautionContainer,
                                ) {
                                    Text(
                                        text = "UNVERIFIED LOGS",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = semantic.cautionContent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = "$initiatedCount initiated · $unverifiedSuccessCount unverified success-like · $pendingOrCancelledCount pending/returned · $failedCount failed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.cautionContainer,
                    border = BorderStroke(1.dp, semantic.cautionBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Real UPI initiation records track handoffs to external UPI apps. Status is not independently bank-verified and is excluded from Demo totals.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = semantic.cautionContent,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (uiState.realAttempts.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    if (uiState.allRealAttempts.isEmpty()) {
                        PaySathiEmptyStateCard(
                            icon = Icons.Rounded.AccountBalance,
                            title = "No real UPI app initiations yet.",
                            description = "Scan a UPI QR code and choose 'Pay Using UPI App' when you want to initiate a real payment through an installed UPI app.",
                            accentColor = semantic.tealText,
                            iconBackground = semantic.tealContainer,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PaySathiEmptyStateCard(
                                icon = Icons.Rounded.Search,
                                title = "No matching real UPI attempts",
                                description = "Try adjusting your search query or real payment status filter.",
                                accentColor = semantic.tealText,
                                iconBackground = semantic.tealContainer,
                            )
                            OutlinedButton(
                                onClick = onClearRealFilters,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("Clear Filters", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(
                    items = uiState.realAttempts,
                    key = { it.id },
                ) { attempt ->
                    RealPaymentAttemptCard(
                        attempt = attempt,
                        onClick = { onRealAttemptClick(attempt.id) },
                    )
                }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export Demo History (CSV)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Exported files contain simulated DEMO transaction fields only. Passwords and authentication details are never included.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = exportScope == CsvExportScope.ALL,
                            onClick = { exportScope = CsvExportScope.ALL },
                        )
                        Text(
                            text = "All Transactions (${uiState.allTransactions.size})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = exportScope == CsvExportScope.FILTERED,
                            onClick = { exportScope = CsvExportScope.FILTERED },
                        )
                        Text(
                            text = "Currently Filtered (${uiState.transactions.size})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                showExportDialog = false
                                val csv = TransactionCsvExporter.exportToCsv(selectedRecordsForExport)
                                val file = AndroidExportHelper.writeTextFileToCache(
                                    context = context,
                                    filename = TransactionCsvExporter.buildSuggestedFilename(),
                                    content = csv,
                                )
                                val launched = AndroidExportHelper.shareFile(
                                    context = context,
                                    file = file,
                                    mimeType = "text/csv",
                                    chooserTitle = "Share PaySathi Demo CSV",
                                )
                                exportStatusMessage = if (!launched) {
                                    "No app found to share CSV file."
                                } else {
                                    "Prepared CSV for sharing (${selectedRecordsForExport.size} record(s))."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyPrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share CSV", fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                showExportDialog = false
                                saveCsvLauncher.launch(TransactionCsvExporter.buildSuggestedFilename())
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save CSV", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun SimulatedTransactionCard(
    transaction: SimulatedTransaction,
    onClick: () -> Unit,
) {
    val semantic = MaterialTheme.paySathiColors
    val isSuccess = transaction.status == SimulatedTransactionStatus.SIMULATED_SUCCESS
    val statusColor = if (isSuccess) semantic.safeContent else semantic.alertContent
    val statusBg = if (isSuccess) semantic.safeContainer else semantic.alertContainer

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription =
                    "${transaction.displayRecipientName}, ${transaction.formattedAmount}, ${transaction.status.historyBadgeLabel}, ${transaction.safetyRiskLevel?.displayLabel ?: "No risk label"}, DEMO"
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusBg,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSuccess) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.ErrorOutline
                                },
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = transaction.displayRecipientName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = transaction.recipientUpiId,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = transaction.id,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = transaction.formattedAmount,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = semantic.navyContainer,
                    ) {
                        Text(
                            text = "DEMO",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.navyText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = PaymentAmountValidator.formatTimestamp(transaction.timestampMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg,
                ) {
                    Text(
                        text = transaction.status.historyBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (transaction.safetyRiskLevel != null) {
                val (riskBg, riskColor) = when (transaction.safetyRiskLevel) {
                    QrRiskLevel.LOW_RISK_INDICATORS -> semantic.safeContainer to semantic.safeContent
                    QrRiskLevel.CAUTION -> semantic.cautionContainer to semantic.cautionContent
                    QrRiskLevel.HIGH_RISK -> semantic.alertContainer to semantic.alertContent
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = riskBg,
                    ) {
                        Text(
                            text = transaction.safetyRiskLevel.displayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = riskColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (transaction.safetyRiskScore != null) {
                        Text(
                            text = "Risk Score: ${transaction.safetyRiskScore}/100",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RealPaymentAttemptCard(
    attempt: RealPaymentAttempt,
    onClick: () -> Unit,
) {
    val semantic = MaterialTheme.paySathiColors
    val (statusBg, statusColor, icon) = when (attempt.status) {
        RealPaymentAttemptStatus.SUCCESS_UNVERIFIED -> Triple(
            semantic.safeContainer,
            semantic.safeContent,
            Icons.Rounded.CheckCircleOutline,
        )
        RealPaymentAttemptStatus.FAILED_UNVERIFIED,
        RealPaymentAttemptStatus.LAUNCH_FAILED -> Triple(
            semantic.alertContainer,
            semantic.alertContent,
            Icons.Rounded.ErrorOutline,
        )
        RealPaymentAttemptStatus.INITIATED,
        RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED,
        RealPaymentAttemptStatus.PENDING_UNVERIFIED,
        RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION -> Triple(
            semantic.cautionContainer,
            semantic.cautionContent,
            Icons.Rounded.HelpOutline,
        )
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription =
                    "${attempt.displayRecipientName}, ${attempt.formattedAmount}, ${attempt.status.displayLabel}, Real Payment Attempt"
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusBg,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = attempt.displayRecipientName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = attempt.recipientUpiId,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${attempt.paySathiRef} · ${attempt.id}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = attempt.formattedAmount,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = semantic.alertContainer,
                        border = BorderStroke(1.dp, semantic.alertBorder),
                    ) {
                        Text(
                            text = "REAL UPI",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.alertContent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = PaymentAmountValidator.formatTimestamp(attempt.timestampMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg,
                ) {
                    Text(
                        text = attempt.status.displayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (attempt.hasUserObservation) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = semantic.tealContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "User-Reported Status: ${attempt.userObservationSummary.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = semantic.tealText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
            }

            Text(
                text = "Status not independently bank-verified",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

