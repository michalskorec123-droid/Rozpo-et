package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.CategorySummary
import com.example.data.CategoryVisuals
import com.example.data.DailyBarData
import com.example.data.FinanceFormatters
import com.example.data.MonthlyBarData
import com.example.ui.theme.LocalFinanceColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun CategoryDonutChart(
    items: List<CategorySummary>,
    totalCents: Long,
    selectedCategoryId: String? = null,
    onSliceSelected: ((CategorySummary?) -> Unit)? = null,
    size: Dp = 200.dp,
    strokeWidth: Dp = 28.dp,
    centerSubtitle: String = "Výdavky spolu",
    modifier: Modifier = Modifier,
) {
    var animationTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(items) {
        animationTarget = 1f
    }
    val progress by animateFloatAsState(
        targetValue = animationTarget,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "donut_sweep",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val selectedItem = remember(items, selectedCategoryId) {
        items.firstOrNull { it.categoryId == selectedCategoryId }
    }

    // Precompute angle ranges for tap hit-testing
    val sliceRanges = remember(items, totalCents) {
        if (totalCents <= 0L || items.isEmpty()) emptyList()
        else {
            var start = -90f
            items.map { item ->
                val sweep = (item.amountCents.toFloat() / totalCents.toFloat()) * 360f
                val range = Triple(item, start, sweep)
                start += sweep
                range
            }
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (onSliceSelected != null && sliceRanges.isNotEmpty()) {
                        Modifier.pointerInput(sliceRanges, selectedCategoryId) {
                            detectTapGestures { offset ->
                                val cx = this.size.width / 2f
                                val cy = this.size.height / 2f
                                val dx = offset.x - cx
                                val dy = offset.y - cy
                                val radius = minOf(cx, cy)
                                val dist = hypot(dx, dy)
                                val ringInner = radius - strokeWidth.toPx() * 1.4f
                                if (dist < ringInner || dist > radius) {
                                    onSliceSelected(null)
                                } else {
                                    var angle = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                                    if (angle < -90f) angle += 360f
                                    val hit = sliceRanges.firstOrNull { (_, start, sweep) ->
                                        angle >= start && angle <= start + sweep
                                    }?.first
                                    if (hit?.categoryId == selectedCategoryId) {
                                        onSliceSelected(null)
                                    } else {
                                        onSliceSelected(hit)
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                ),
        ) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Base ring
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx),
            )

            if (sliceRanges.isNotEmpty()) {
                val gapAngle = if (sliceRanges.size > 1) 2.2f else 0f
                sliceRanges.forEach { (item, startAngle, rawSweep) ->
                    val sweep = (rawSweep - gapAngle).coerceAtLeast(0.5f) * progress
                    val isSelected = selectedCategoryId == null || selectedCategoryId == item.categoryId
                    val activeStroke = if (selectedCategoryId == item.categoryId) strokePx + 6.dp.toPx() else strokePx
                    drawArc(
                        color = CategoryVisuals.colorFromHex(item.colorHex).copy(
                            alpha = if (isSelected) 1f else 0.28f
                        ),
                        startAngle = startAngle + gapAngle / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = activeStroke, cap = StrokeCap.Butt),
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = strokeWidth + 12.dp),
        ) {
            Text(
                text = selectedItem?.name ?: centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = FinanceFormatters.formatEuroCompact(selectedItem?.amountCents ?: totalCents),
                style = if (size >= 180.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            if (selectedItem != null) {
                Text(
                    text = "${selectedItem.percentage.toInt()} %",
                    style = MaterialTheme.typography.labelMedium,
                    color = CategoryVisuals.colorFromHex(selectedItem.colorHex),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun YearlyComparisonBarChart(
    data: List<MonthlyBarData>,
    modifier: Modifier = Modifier,
) {
    val financeColors = LocalFinanceColors.current
    val maxVal = remember(data) {
        data.maxOfOrNull { maxOf(it.incomeCents, it.expenseCents) }?.coerceAtLeast(100L) ?: 100L
    }
    var animTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(data) { animTarget = 1f }
    val progress by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "yearly_bars",
    )
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChartLegendDot(color = financeColors.income, label = "Príjmy")
            ChartLegendDot(color = financeColors.expense, label = "Výdavky")
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                // 3 horizontal subtle guide lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val yLine = h * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, yLine),
                        end = Offset(w, yLine),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                val groupWidth = w / data.size.coerceAtLeast(1)
                val barW = (groupWidth * 0.28f).coerceAtLeast(4.dp.toPx())
                val gap = (groupWidth * 0.08f).coerceAtLeast(1.5.dp.toPx())

                data.forEachIndexed { idx, month ->
                    val cx = groupWidth * idx + groupWidth / 2f
                    val incH = (month.incomeCents.toFloat() / maxVal.toFloat()) * (h - 6.dp.toPx()) * progress
                    val expH = (month.expenseCents.toFloat() / maxVal.toFloat()) * (h - 6.dp.toPx()) * progress

                    if (incH > 1f) {
                        drawRoundRect(
                            color = financeColors.income,
                            topLeft = Offset(cx - barW - gap / 2f, h - incH),
                            size = Size(barW, incH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                    }
                    if (expH > 1f) {
                        drawRoundRect(
                            color = financeColors.expense,
                            topLeft = Offset(cx + gap / 2f, h - expH),
                            size = Size(barW, expH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEach { month ->
                Text(
                    text = month.label.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Max. mesačná hodnota: ${FinanceFormatters.formatEuroCompact(maxVal)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun DailyTrendBarChart(
    data: List<DailyBarData>,
    anchorDateKey: String,
    modifier: Modifier = Modifier,
) {
    val financeColors = LocalFinanceColors.current
    val maxVal = remember(data) {
        data.maxOfOrNull { it.expenseCents }?.coerceAtLeast(100L) ?: 100L
    }
    var animTarget by remember { mutableStateOf(0f) }
    LaunchedEffect(data) { animTarget = 1f }
    val progress by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "daily_bars",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                val groupWidth = w / data.size.coerceAtLeast(1)
                val barW = (groupWidth * 0.52f).coerceAtMost(28.dp.toPx())

                data.forEachIndexed { idx, day ->
                    val x = groupWidth * idx + (groupWidth - barW) / 2f
                    // Track bar
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 4.dp.toPx()),
                        size = Size(barW, h - 4.dp.toPx()),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                    val barH = if (day.expenseCents > 0L) {
                        ((day.expenseCents.toFloat() / maxVal.toFloat()) * (h - 8.dp.toPx()) * progress)
                            .coerceAtLeast(6.dp.toPx())
                    } else 0f

                    if (barH > 0f) {
                        drawRoundRect(
                            color = if (day.dateKey == anchorDateKey) financeColors.expense
                            else financeColors.expense.copy(alpha = 0.45f),
                            topLeft = Offset(x, h - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEach { day ->
                val isSelected = day.dateKey == anchorDateKey
                Text(
                    text = day.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun IncomeExpenseCompareBars(
    incomeCents: Long,
    expenseCents: Long,
    firstHalfIncomeCents: Long,
    secondHalfIncomeCents: Long,
    modifier: Modifier = Modifier,
) {
    val financeColors = LocalFinanceColors.current
    val maxVal = maxOf(incomeCents, expenseCents, 100L)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalMetricBar(
            label = "Príjmy spolu",
            amountCents = incomeCents,
            fraction = (incomeCents.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f),
            barColor = financeColors.income,
        )
        HorizontalMetricBar(
            label = "Výdavky spolu",
            amountCents = expenseCents,
            fraction = (expenseCents.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f),
            barColor = financeColors.expense,
        )
        if (firstHalfIncomeCents > 0L || secondHalfIncomeCents > 0L) {
            val maxSlot = maxOf(firstHalfIncomeCents, secondHalfIncomeCents, 100L)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    HorizontalMetricBar(
                        label = "1. príjem",
                        amountCents = firstHalfIncomeCents,
                        fraction = (firstHalfIncomeCents.toFloat() / maxSlot.toFloat()).coerceIn(0f, 1f),
                        barColor = financeColors.income.copy(alpha = 0.85f),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    HorizontalMetricBar(
                        label = "2. príjem",
                        amountCents = secondHalfIncomeCents,
                        fraction = (secondHalfIncomeCents.toFloat() / maxSlot.toFloat()).coerceIn(0f, 1f),
                        barColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalMetricBar(
    label: String,
    amountCents: Long,
    fraction: Float,
    barColor: Color,
) {
    val animatedFrac by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "metric_bar",
    )
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = FinanceFormatters.formatEuro(amountCents),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (animatedFrac > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFrac.coerceAtLeast(0.02f))
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
        }
    }
}

@Composable
fun ChartLegendDot(
    color: Color,
    label: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
