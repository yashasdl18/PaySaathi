package com.paysaathi.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paysaathi.app.data.export.AndroidExportHelper
import com.paysaathi.app.domain.export.InsightsReportExporter
import com.paysaathi.app.domain.insights.DailyInsightPoint
import com.paysaathi.app.domain.insights.InsightsTimePeriod
import com.paysaathi.app.domain.insights.TransactionInsights
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.ui.components.PaySathiEmptyStateCard
import com.paysaathi.app.ui.components.SectionHeader
import com.paysaathi.app.ui.insights.InsightsUiState
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors
import java.util.Locale

private enum class DailyChartMode(val label: String) {
    COUNT("Count by Day"),
    AMOUNT("Amount by Day"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    uiState: InsightsUiState,
    onSelectPeriod: (InsightsTimePeriod) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val semantic = MaterialTheme.paySathiColors
    val insights = uiState.insights
    var dailyChartMode by remember { mutableStateOf(DailyChartMode.COUNT) }
    var exportStatusMessage by remember { mutableStateOf<String?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) {
            val saved = AndroidExportHelper.writePdfToUri(
                context = context,
                uri = uri,
                insights = insights,
            )
            exportStatusMessage = if (saved) {
                "Demo summary PDF saved successfully."
            } else {
                "Unable to save PDF report."
            }
        }
    }

    val saveTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri != null) {
            val reportText = InsightsReportExporter.exportToPlainText(insights)
            val saved = AndroidExportHelper.writeTextToUri(
                context = context,
                uri = uri,
                content = reportText,
            )
            exportStatusMessage = if (saved) {
                "Demo summary text report saved successfully."
            } else {
                "Unable to save text report."
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Transaction Insights",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Offline simulated activity analytics · DEMO",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Time Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InsightsTimePeriod.entries.forEach { period ->
                        val selected = uiState.selectedPeriod == period
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPeriod(period) },
                            label = {
                                Text(
                                    text = period.label,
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

            if (insights.totalCount == 0) {
                item {
                    PaySathiEmptyStateCard(
                        icon = Icons.Rounded.BarChart,
                        title = "No simulated transactions in ${insights.period.label}",
                        description = "Run a simulated QR payment or select another time period to view visual summaries and charts.",
                        accentColor = semantic.tealText,
                        iconBackground = semantic.navyContainer,
                    )
                }
            } else {
                // Hero Totals Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${insights.period.label} Summary",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = TealAccent.copy(alpha = 0.28f),
                                    border = BorderStroke(1.dp, Color(0xFF5EEAD4).copy(alpha = 0.55f)),
                                ) {
                                    Text(
                                        text = "DEMO ONLY",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF99F6E4),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Total Simulated Amount (Successful)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                                Text(
                                    text = PaymentAmountValidator.formatInr(insights.totalSimulatedAmountPaise),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                            }

                            Text(
                                text = "Average Simulated Amount: ${PaymentAmountValidator.formatInr(insights.averageSimulatedAmountPaise)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF99F6E4),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                // KPI Grid (Counts, Percentages, Risk Counts)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InsightMetricTile(
                                label = "Total Simulated",
                                value = insights.totalCount.toString(),
                                subValue = insights.period.label,
                                containerColor = semantic.navyContainer,
                                valueColor = semantic.navyText,
                                modifier = Modifier.weight(1f),
                            )
                            InsightMetricTile(
                                label = "Successful",
                                value = insights.successCount.toString(),
                                subValue = formatPct(insights.successPercentage),
                                containerColor = semantic.safeContainer,
                                valueColor = semantic.safeContent,
                                modifier = Modifier.weight(1f),
                            )
                            InsightMetricTile(
                                label = "Failed",
                                value = insights.failedCount.toString(),
                                subValue = formatPct(insights.failurePercentage),
                                containerColor = semantic.alertContainer,
                                valueColor = semantic.alertContent,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InsightMetricTile(
                                label = "High-Risk QR",
                                value = insights.highRiskCount.toString(),
                                subValue = "Strong warnings",
                                containerColor = semantic.alertContainer,
                                valueColor = semantic.alertContent,
                                modifier = Modifier.weight(1f),
                            )
                            InsightMetricTile(
                                label = "Low-Risk QR",
                                value = insights.lowRiskCount.toString(),
                                subValue = "Offline check",
                                containerColor = semantic.safeContainer,
                                valueColor = semantic.safeContent,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Chart 1: Success vs Failure Donut Chart
                item {
                    SuccessVsFailureChartCard(insights = insights)
                }

                // Chart 2: QR Safety Risk Distribution Bar Chart
                item {
                    RiskDistributionChartCard(insights = insights)
                }

                // Chart 3: Daily Transactions & Amount Bar Chart
                if (insights.dailySeries.isNotEmpty()) {
                    item {
                        DailySeriesChartCard(
                            dailySeries = insights.dailySeries,
                            mode = dailyChartMode,
                            onModeChange = { dailyChartMode = it },
                        )
                    }
                }
            }

            // Summary Report Export Section
            item {
                SectionHeader(
                    title = "Export Summary Report",
                    subtitle = "Share or save an offline DEMO summary for ${insights.period.label}",
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = InsightsReportExporter.DEMO_REPORT_BANNER,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = semantic.cautionContent,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    val file = AndroidExportHelper.writePdfSummaryToCache(
                                        context = context,
                                        filename = InsightsReportExporter.buildSuggestedFilename("pdf"),
                                        insights = insights,
                                    )
                                    val launched = AndroidExportHelper.shareFile(
                                        context = context,
                                        file = file,
                                        mimeType = "application/pdf",
                                        chooserTitle = "Share PaySathi Demo Report (PDF)",
                                    )
                                    exportStatusMessage = if (!launched) {
                                        "No app found to share PDF."
                                    } else null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NavyPrimary,
                                    contentColor = Color.White,
                                ),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = {
                                    savePdfLauncher.launch(InsightsReportExporter.buildSuggestedFilename("pdf"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val txt = InsightsReportExporter.exportToPlainText(insights)
                                    val file = AndroidExportHelper.writeTextFileToCache(
                                        context = context,
                                        filename = InsightsReportExporter.buildSuggestedFilename("txt"),
                                        content = txt,
                                    )
                                    val launched = AndroidExportHelper.shareFile(
                                        context = context,
                                        file = file,
                                        mimeType = "text/plain",
                                        chooserTitle = "Share PaySathi Demo Summary",
                                    )
                                    exportStatusMessage = if (!launched) {
                                        "No app found to share summary text."
                                    } else null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Text", fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = {
                                    saveTextLauncher.launch(InsightsReportExporter.buildSuggestedFilename("txt"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Text", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun InsightMetricTile(
    label: String,
    value: String,
    subValue: String,
    containerColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = modifier.semantics { contentDescription = "$label: $value, $subValue" },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = valueColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = valueColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SuccessVsFailureChartCard(
    insights: TransactionInsights,
) {
    val semantic = MaterialTheme.paySathiColors
    val successColor = semantic.safeContent
    val failedColor = semantic.alertContent
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Success vs Failure",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(116.dp)
                        .semantics {
                            contentDescription =
                                "Success vs Failure chart: ${insights.successCount} successful (${formatPct(insights.successPercentage)}), ${insights.failedCount} failed (${formatPct(insights.failurePercentage)})"
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 22.dp.toPx()
                        val diameter = size.minDimension - strokePx
                        val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                        val arcSize = Size(diameter, diameter)
                        val total = insights.totalCount.coerceAtLeast(1)
                        val successSweep = (insights.successCount.toFloat() / total) * 360f
                        val failedSweep = (insights.failedCount.toFloat() / total) * 360f

                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx),
                        )
                        if (successSweep > 0f) {
                            drawArc(
                                color = successColor,
                                startAngle = -90f,
                                sweepAngle = successSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                            )
                        }
                        if (failedSweep > 0f) {
                            drawArc(
                                color = failedColor,
                                startAngle = -90f + successSweep,
                                sweepAngle = failedSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatPct(insights.successPercentage),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = successColor,
                        )
                        Text(
                            text = "Success",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LegendRow(
                        dotColor = successColor,
                        label = "Simulated Success",
                        value = "${insights.successCount} (${formatPct(insights.successPercentage)})",
                    )
                    LegendRow(
                        dotColor = failedColor,
                        label = "Simulated Failed",
                        value = "${insights.failedCount} (${formatPct(insights.failurePercentage)})",
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendRow(
    dotColor: Color,
    label: String,
    value: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(dotColor, CircleShape),
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RiskDistributionChartCard(
    insights: TransactionInsights,
) {
    val semantic = MaterialTheme.paySathiColors
    val total = insights.totalCount.coerceAtLeast(1)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "QR Safety Risk Distribution",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )

            RiskBarRow(
                label = "Low Risk Indicators",
                count = insights.lowRiskCount,
                total = total,
                barColor = semantic.safeContent,
            )
            RiskBarRow(
                label = "Caution",
                count = insights.cautionRiskCount,
                total = total,
                barColor = CautionAmber,
            )
            RiskBarRow(
                label = "High Risk",
                count = insights.highRiskCount,
                total = total,
                barColor = semantic.alertContent,
            )
            if (insights.unclassifiedRiskCount > 0) {
                RiskBarRow(
                    label = "Earlier Demo Records",
                    count = insights.unclassifiedRiskCount,
                    total = total,
                    barColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RiskBarRow(
    label: String,
    count: Int,
    total: Int,
    barColor: Color,
) {
    val fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics { contentDescription = "$label: $count of $total" },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = barColor,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
        ) {
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx()),
            )
            if (fraction > 0f) {
                drawRoundRect(
                    color = barColor,
                    size = Size(width = size.width * fraction, height = size.height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun DailySeriesChartCard(
    dailySeries: List<DailyInsightPoint>,
    mode: DailyChartMode,
    onModeChange: (DailyChartMode) -> Unit,
) {
    val semantic = MaterialTheme.paySathiColors
    val maxVal = when (mode) {
        DailyChartMode.COUNT -> dailySeries.maxOf { it.totalCount }.coerceAtLeast(1).toFloat()
        DailyChartMode.AMOUNT -> dailySeries.maxOf { it.successfulAmountPaise }.coerceAtLeast(1L).toFloat()
    }
    val barColor = if (mode == DailyChartMode.COUNT) semantic.navyText else semantic.tealText

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (mode == DailyChartMode.COUNT) {
                    "Transactions by Day"
                } else {
                    "Simulated Amount by Day"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DailyChartMode.entries.forEach { option ->
                    val selected = mode == option
                    FilterChip(
                        selected = selected,
                        onClick = { onModeChange(option) },
                        label = {
                            Text(
                                text = option.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TealAccent,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                dailySeries.forEach { point ->
                    val rawVal = when (mode) {
                        DailyChartMode.COUNT -> point.totalCount.toFloat()
                        DailyChartMode.AMOUNT -> point.successfulAmountPaise.toFloat()
                    }
                    val ratio = (rawVal / maxVal).coerceIn(0f, 1f)
                    val valueLabel = when (mode) {
                        DailyChartMode.COUNT -> "${point.totalCount}"
                        DailyChartMode.AMOUNT -> compactInr(point.successfulAmountPaise)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(64.dp)
                            .semantics {
                                contentDescription = "${point.dayLabel}: $valueLabel"
                            },
                    ) {
                        Text(
                            text = valueLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = barColor,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )
                        Box(
                            modifier = Modifier
                                .height(88.dp)
                                .width(28.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            val trackColor = MaterialTheme.colorScheme.surfaceVariant
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRoundRect(
                                    color = trackColor,
                                    size = size,
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                )
                                if (ratio > 0f) {
                                    val barHeight = (size.height * ratio).coerceAtLeast(8.dp.toPx())
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(0f, size.height - barHeight),
                                        size = Size(size.width, barHeight),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    )
                                }
                            }
                        }
                        Text(
                            text = point.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

private fun formatPct(pct: Float): String =
    String.format(Locale.ENGLISH, "%.1f%%", pct)

private fun compactInr(paise: Long): String {
    val rupees = paise / 100L
    return when {
        rupees >= 100_000L -> String.format(Locale.ENGLISH, "₹%.1fL", rupees / 100_000f)
        rupees >= 1_000L -> String.format(Locale.ENGLISH, "₹%.1fK", rupees / 1_000f)
        else -> "₹$rupees"
    }
}
