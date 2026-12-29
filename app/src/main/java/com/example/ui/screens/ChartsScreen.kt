package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategoryVisuals
import com.example.data.FinanceFormatters
import com.example.data.PeriodMode
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.DailyTrendBarChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseCompareBars
import com.example.ui.components.PeriodSelectorHeader
import com.example.ui.components.YearlyComparisonBarChart
import com.example.ui.theme.LocalFinanceColors
import com.example.viewmodel.FinanceDashboardState

@Composable
fun ChartsScreen(
    state: FinanceDashboardState,
    onPeriodModeChange: (PeriodMode) -> Unit,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onJumpToday: () -> Unit,
    onExportPdf: () -> Unit,
) {
    val stats = state.stats
    val financeColors = LocalFinanceColors.current
    var selectedCategoryId by remember(state.periodMode, state.anchorDateKey) {
        mutableStateOf<String?>(null)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.nav_charts),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onExportPdf,
                        modifier = Modifier.testTag("charts_export_pdf_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "PDF",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            item {
                PeriodSelectorHeader(
                    periodMode = state.periodMode,
                    periodTitle = state.periodTitle,
                    onPeriodModeChange = onPeriodModeChange,
                    onPrevPeriod = onPrevPeriod,
                    onNextPeriod = onNextPeriod,
                    onJumpToday = onJumpToday,
                )
            }

            // Donut Chart Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.charts_donut_title),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            if (selectedCategoryId != null) {
                                Text(
                                    text = stringResource(R.string.charts_all_categories),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clickable { selectedCategoryId = null }
                                        .padding(6.dp),
                                )
                            }
                        }

                        if (stats.expenseBreakdown.isEmpty()) {
                            EmptyStateCard(
                                title = "Žiadne výdavky",
                                subtitle = stringResource(R.string.charts_empty_expenses),
                                icon = Icons.Rounded.PieChart,
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CategoryDonutChart(
                                    items = stats.expenseBreakdown,
                                    totalCents = stats.totalExpenseCents,
                                    selectedCategoryId = selectedCategoryId,
                                    onSliceSelected = { picked -> selectedCategoryId = picked?.categoryId },
                                    size = 216.dp,
                                    strokeWidth = 30.dp,
                                    centerSubtitle = "Výdavky spolu",
                                )
                            }

                            Text(
                                text = "Ťuknite na výsek grafu alebo kategóriu pre zvýraznenie.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            // Breakdown bars list
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                stats.expenseBreakdown.forEach { cat ->
                                    val isHighlighted = selectedCategoryId == null || selectedCategoryId == cat.categoryId
                                    val catColor = CategoryVisuals.colorFromHex(cat.colorHex)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selectedCategoryId == cat.categoryId) catColor.copy(alpha = 0.09f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedCategoryId = if (selectedCategoryId == cat.categoryId) null
                                                else cat.categoryId
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            CategoryIconBadge(
                                                iconKey = cat.iconKey,
                                                colorHex = cat.colorHex,
                                                size = 38.dp,
                                                iconSize = 20.dp,
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        text = cat.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface.copy(
                                                            alpha = if (isHighlighted) 1f else 0.45f
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = FinanceFormatters.formatEuro(cat.amountCents),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(7.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.outlineVariant),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth((cat.percentage / 100f).coerceIn(0.02f, 1f))
                                                                .height(7.dp)
                                                                .clip(CircleShape)
                                                                .background(catColor.copy(alpha = if (isHighlighted) 1f else 0.35f)),
                                                        )
                                                    }
                                                    Text(
                                                        text = "${cat.percentage.toInt()} %",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.width(34.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Comparison / Trend Chart Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (state.periodMode) {
                            PeriodMode.YEAR -> {
                                Text(
                                    text = stringResource(R.string.charts_comparison_year),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                YearlyComparisonBarChart(data = stats.monthlySeries)
                            }
                            PeriodMode.MONTH -> {
                                Text(
                                    text = stringResource(R.string.charts_comparison_month),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                IncomeExpenseCompareBars(
                                    incomeCents = stats.totalIncomeCents,
                                    expenseCents = stats.totalExpenseCents,
                                    firstHalfIncomeCents = stats.incomeHalfTracker.firstTotalCents,
                                    secondHalfIncomeCents = stats.incomeHalfTracker.secondTotalCents,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.charts_comparison_day),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                DailyTrendBarChart(
                                    data = stats.rollingSevenDays,
                                    anchorDateKey = state.anchorDateKey,
                                )
                            }
                            PeriodMode.DAY -> {
                                Text(
                                    text = stringResource(R.string.charts_comparison_day),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                DailyTrendBarChart(
                                    data = stats.rollingSevenDays,
                                    anchorDateKey = state.anchorDateKey,
                                )
                            }
                        }
                    }
                }
            }

            // Key Stats Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.charts_stats_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            StatTile(
                                label = stringResource(R.string.stat_avg_daily),
                                value = FinanceFormatters.formatEuroCompact(stats.avgDailyExpenseCents),
                                accentColor = financeColors.expense,
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                label = stringResource(R.string.stat_entry_count),
                                value = stats.transactionCount.toString(),
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        StatTile(
                            label = stringResource(R.string.stat_top_category),
                            value = stats.topExpenseCategory?.let {
                                "${it.name} · ${FinanceFormatters.formatEuro(it.amountCents)}"
                            } ?: "—",
                            accentColor = stats.topExpenseCategory?.let { CategoryVisuals.colorFromHex(it.colorHex) }
                                ?: MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Yearly monthly breakdown table
            if (state.periodMode == PeriodMode.YEAR) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Mesačné súčty roka ${state.periodTitle}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            stats.monthlySeries.forEachIndexed { idx, month ->
                                val net = month.incomeCents - month.expenseCents
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = FinanceFormatters.monthNamesNominative[idx],
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        modifier = Modifier.weight(1.1f),
                                    )
                                    Text(
                                        text = FinanceFormatters.formatEuroCompact(month.incomeCents),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = financeColors.income,
                                        modifier = Modifier.weight(0.9f),
                                    )
                                    Text(
                                        text = FinanceFormatters.formatEuroCompact(month.expenseCents),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = financeColors.expense,
                                        modifier = Modifier.weight(0.9f),
                                    )
                                    Text(
                                        text = FinanceFormatters.formatEuroCompact(net),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (net >= 0) MaterialTheme.colorScheme.primary else financeColors.expense,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.pdf_export_title))
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
