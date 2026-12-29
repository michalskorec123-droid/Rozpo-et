package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategoryVisuals
import com.example.data.FinanceFormatters
import com.example.data.IncomeSlot
import com.example.data.PeriodMode
import com.example.data.TransactionEntity
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PeriodSelectorHeader
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.LocalFinanceColors
import com.example.viewmodel.FinanceDashboardState

@Composable
fun OverviewScreen(
    state: FinanceDashboardState,
    userName: String?,
    onPeriodModeChange: (PeriodMode) -> Unit,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onJumpToday: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddIncome: (IncomeSlot?) -> Unit,
    onExportPdf: () -> Unit,
    onOpenCharts: () -> Unit,
    onSeeAllTransactions: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
) {
    val financeColors = LocalFinanceColors.current
    val stats = state.stats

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
            // Greeting header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (!userName.isNullOrBlank()) "Ahoj, ${userName.substringBefore(' ')}" else "Môj rozpočet",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Evidencia príjmov a výdavkov",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onExportPdf,
                        modifier = Modifier.testTag("overview_top_pdf_button"),
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = stringResource(R.string.quick_export_pdf),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            // Period Selector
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

            // Hero Balance Card
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(financeColors.heroStart, financeColors.heroEnd)
                                )
                            ),
                    ) {
                        // Decorative ambient circles
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.06f),
                                radius = size.height * 0.65f,
                                center = Offset(size.width * 0.92f, size.height * 0.12f),
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.04f),
                                radius = size.height * 0.45f,
                                center = Offset(size.width * 0.1f, size.height * 0.95f),
                            )
                        }

                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.balance_net),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = financeColors.onHeroMuted,
                                )
                                Text(
                                    text = FinanceFormatters.formatEuro(
                                        stats.netBalanceCents,
                                        includePlus = stats.netBalanceCents > 0,
                                    ),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = financeColors.onHero,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Income chip
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.13f),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF6EE7B7).copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = null,
                                                tint = Color(0xFF6EE7B7),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = stringResource(R.string.label_income),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = financeColors.onHeroMuted,
                                            )
                                            Text(
                                                text = FinanceFormatters.formatEuroCompact(stats.totalIncomeCents),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = financeColors.onHero,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }

                                // Expense chip
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.13f),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFCA5A5).copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = null,
                                                tint = Color(0xFFFCA5A5),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = stringResource(R.string.label_expenses),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = financeColors.onHeroMuted,
                                            )
                                            Text(
                                                text = FinanceFormatters.formatEuroCompact(stats.totalExpenseCents),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = financeColors.onHero,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            // Savings rate bar
                            if (stats.totalIncomeCents > 0L) {
                                val usedRatio = (stats.totalExpenseCents.toFloat() / stats.totalIncomeCents.toFloat()).coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Využité z príjmov: ${(usedRatio * 100).toInt()} %",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = financeColors.onHeroMuted,
                                        )
                                        Text(
                                            text = "${stringResource(R.string.savings_rate_label)}: ${stats.savingsRatePercent.toInt()} %",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF6EE7B7),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.2f)),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(usedRatio.coerceAtLeast(0.02f))
                                                .height(7.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (usedRatio <= 0.85f) Color(0xFF6EE7B7)
                                                    else Color(0xFFFCA5A5)
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = financeColors.expenseContainer,
                        border = BorderStroke(1.dp, financeColors.expense.copy(alpha = 0.2f)),
                        onClick = onQuickAddExpense,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("quick_add_expense_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = financeColors.expense,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Výdavok",
                                style = MaterialTheme.typography.labelLarge,
                                color = financeColors.expense,
                                maxLines = 1,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = financeColors.incomeContainer,
                        border = BorderStroke(1.dp, financeColors.income.copy(alpha = 0.2f)),
                        onClick = { onQuickAddIncome(null) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("quick_add_income_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = financeColors.income,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Príjem",
                                style = MaterialTheme.typography.labelLarge,
                                color = financeColors.income,
                                maxLines = 1,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = onExportPdf,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(52.dp)
                            .testTag("quick_export_pdf_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "PDF",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Twice-monthly Income Tracker Card (shown in Month mode)
            if (state.periodMode == PeriodMode.MONTH) {
                item {
                    val tracker = stats.incomeHalfTracker
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.monthly_income_tracker_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                val doneCount = (if (tracker.firstCount > 0) 1 else 0) + (if (tracker.secondCount > 0) 1 else 0)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (doneCount == 2) financeColors.incomeContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = "$doneCount / 2",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (doneCount == 2) financeColors.income
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                IncomeSlotCard(
                                    title = stringResource(R.string.income_slot_1_title),
                                    totalCents = tracker.firstTotalCents,
                                    isRecorded = tracker.firstCount > 0,
                                    onClick = { onQuickAddIncome(IncomeSlot.HALF_1) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("slot_card_half_1"),
                                )
                                IncomeSlotCard(
                                    title = stringResource(R.string.income_slot_2_title),
                                    totalCents = tracker.secondTotalCents,
                                    isRecorded = tracker.secondCount > 0,
                                    onClick = { onQuickAddIncome(IncomeSlot.HALF_2) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("slot_card_half_2"),
                                )
                            }
                        }
                    }
                }
            }

            // Mini Category Breakdown Donut preview
            if (stats.expenseBreakdown.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenCharts),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.expense_breakdown_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                TextButton(onClick = onOpenCharts) {
                                    Text(stringResource(R.string.open_charts))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                CategoryDonutChart(
                                    items = stats.expenseBreakdown,
                                    totalCents = stats.totalExpenseCents,
                                    size = 132.dp,
                                    strokeWidth = 18.dp,
                                    centerSubtitle = "Spolu",
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    stats.expenseBreakdown.take(4).forEach { cat ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(CategoryVisuals.colorFromHex(cat.colorHex)),
                                                )
                                                Text(
                                                    text = cat.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Text(
                                                text = "${cat.percentage.toInt()} %",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent transactions header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.recent_transactions),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (state.periodTransactions.size > 5) {
                        TextButton(onClick = onSeeAllTransactions) {
                            Text(stringResource(R.string.see_all))
                        }
                    }
                }
            }

            if (state.periodTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = stringResource(R.string.empty_transactions_title),
                        subtitle = stringResource(R.string.empty_transactions_subtitle),
                        actionLabel = stringResource(R.string.quick_add_expense),
                        onAction = onQuickAddExpense,
                    )
                }
            } else {
                items(
                    items = state.periodTransactions.take(6),
                    key = { it.id },
                ) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        showDate = state.periodMode != PeriodMode.DAY,
                        onClick = { onEditTransaction(tx) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun IncomeSlotCard(
    title: String,
    totalCents: Long,
    isRecorded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val financeColors = LocalFinanceColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isRecorded) financeColors.incomeContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            1.dp,
            if (isRecorded) financeColors.income.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    imageVector = if (isRecorded) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                    contentDescription = null,
                    tint = if (isRecorded) financeColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = if (isRecorded) FinanceFormatters.formatEuro(totalCents)
                else stringResource(R.string.income_slot_missing),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isRecorded) financeColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
