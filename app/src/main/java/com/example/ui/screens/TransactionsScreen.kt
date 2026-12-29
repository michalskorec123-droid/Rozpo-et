package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategoryVisuals
import com.example.data.FinanceFormatters
import com.example.data.PeriodMode
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PeriodSelectorHeader
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.LocalFinanceColors
import com.example.viewmodel.FinanceDashboardState

@Composable
fun TransactionsScreen(
    state: FinanceDashboardState,
    onPeriodModeChange: (PeriodMode) -> Unit,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onJumpToday: () -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
) {
    val financeColors = LocalFinanceColors.current

    val groupedByDate = remember(state.filteredTransactions) {
        state.filteredTransactions.groupBy { it.dateKey }
            .toSortedMap(compareByDescending { it })
    }

    val chipCategories = remember(state.categories, state.typeFilter) {
        if (state.typeFilter == null) state.categories
        else state.categories.filter { it.parsedType == state.typeFilter }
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.nav_transactions),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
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

            // Search bar
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Vymazať")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transactions_search_input"),
                )
            }

            // Type filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterPill(
                        label = stringResource(R.string.filter_all),
                        selected = state.typeFilter == null,
                        onClick = { onTypeFilterChange(null) },
                        modifier = Modifier.testTag("filter_type_all"),
                    )
                    FilterPill(
                        label = stringResource(R.string.type_expense),
                        selected = state.typeFilter == TransactionType.EXPENSE,
                        onClick = { onTypeFilterChange(TransactionType.EXPENSE) },
                        modifier = Modifier.testTag("filter_type_expense"),
                    )
                    FilterPill(
                        label = stringResource(R.string.type_income),
                        selected = state.typeFilter == TransactionType.INCOME,
                        onClick = { onTypeFilterChange(TransactionType.INCOME) },
                        modifier = Modifier.testTag("filter_type_income"),
                    )
                }
            }

            // Category filter chips
            if (chipCategories.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        chipCategories.forEach { cat ->
                            val selected = state.categoryFilterId == cat.id
                            val catColor = CategoryVisuals.colorFromHex(cat.colorHex)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) catColor.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) catColor else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                onClick = { onCategoryFilterChange(cat.id) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = CategoryVisuals.iconForKey(cat.iconKey),
                                        contentDescription = null,
                                        tint = catColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Summary strip for filtered list
            if (state.filteredTransactions.isNotEmpty()) {
                item {
                    val inc = state.filteredTransactions.filter { it.parsedType == TransactionType.INCOME }.sumOf { it.amountCents }
                    val exp = state.filteredTransactions.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amountCents }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Záznamov: ${state.filteredTransactions.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (inc > 0L) {
                                    Text(
                                        text = FinanceFormatters.formatEuroCompact(inc),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = financeColors.income,
                                    )
                                }
                                if (exp > 0L) {
                                    Text(
                                        text = "-${FinanceFormatters.formatEuroCompact(exp)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = financeColors.expense,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (groupedByDate.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = stringResource(R.string.empty_transactions_title),
                        subtitle = if (state.searchQuery.isNotBlank() || state.typeFilter != null || state.categoryFilterId != null) {
                            "Skúste zmeniť alebo zrušiť aktívne filtre."
                        } else {
                            stringResource(R.string.empty_transactions_subtitle)
                        },
                        actionLabel = stringResource(R.string.quick_add_expense),
                        onAction = onAddTransaction,
                    )
                }
            } else {
                groupedByDate.forEach { (dateKey, dayTransactions) ->
                    item(key = "header_$dateKey") {
                        val dayIncome = dayTransactions.filter { it.parsedType == TransactionType.INCOME }.sumOf { it.amountCents }
                        val dayExpense = dayTransactions.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amountCents }
                        val dayNet = dayIncome - dayExpense

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = FinanceFormatters.formatDateHeader(dateKey),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = FinanceFormatters.formatEuro(dayNet, includePlus = dayNet > 0),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (dayNet >= 0) financeColors.income else financeColors.expense,
                            )
                        }
                    }

                    items(
                        items = dayTransactions,
                        key = { it.id },
                    ) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            showDate = false,
                            onClick = { onEditTransaction(tx) },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick,
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
        )
    }
}
