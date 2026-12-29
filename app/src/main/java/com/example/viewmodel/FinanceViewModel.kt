package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CategoryEntity
import com.example.data.CategorySummary
import com.example.data.DailyBarData
import com.example.data.FinanceFormatters
import com.example.data.FinanceRepository
import com.example.data.IncomeHalfTracker
import com.example.data.IncomeSlot
import com.example.data.MonthlyBarData
import com.example.data.PeriodMode
import com.example.data.PeriodStats
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FinanceDashboardState(
    val periodMode: PeriodMode = PeriodMode.MONTH,
    val anchorDateKey: String = FinanceFormatters.todayDateKey(),
    val periodTitle: String = FinanceFormatters.formatPeriodTitle(FinanceFormatters.todayDateKey(), PeriodMode.MONTH),
    val categories: List<CategoryEntity> = emptyList(),
    val allTransactions: List<TransactionEntity> = emptyList(),
    val periodTransactions: List<TransactionEntity> = emptyList(),
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val typeFilter: TransactionType? = null,
    val categoryFilterId: String? = null,
    val searchQuery: String = "",
    val stats: PeriodStats = emptyStats(),
)

private fun emptyStats() = PeriodStats(
    totalIncomeCents = 0L,
    totalExpenseCents = 0L,
    netBalanceCents = 0L,
    savingsRatePercent = 0f,
    avgDailyExpenseCents = 0L,
    topExpenseCategory = null,
    transactionCount = 0,
    expenseBreakdown = emptyList(),
    incomeBreakdown = emptyList(),
    incomeHalfTracker = IncomeHalfTracker(0L, 0, 0L, 0, 0L),
    monthlySeries = List(12) { idx -> MonthlyBarData(idx, FinanceFormatters.monthNamesShort[idx], 0L, 0L) },
    rollingSevenDays = emptyList(),
)

private data class FilterControls(
    val periodMode: PeriodMode,
    val anchorDateKey: String,
    val typeFilter: TransactionType?,
    val categoryFilterId: String?,
    val searchQuery: String,
)

class FinanceViewModel(
    private val repository: FinanceRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _periodMode = MutableStateFlow(PeriodMode.MONTH)
    private val _anchorDateKey = MutableStateFlow(FinanceFormatters.todayDateKey())
    private val _typeFilter = MutableStateFlow<TransactionType?>(null)
    private val _categoryFilterId = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val categoriesState: StateFlow<UiState<List<CategoryEntity>>> =
        repository.observeCategories(currentUserId)
            .map<List<CategoryEntity>, UiState<List<CategoryEntity>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing categories", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Nepodarilo sa načítať kategórie."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val transactionsState: StateFlow<UiState<List<TransactionEntity>>> =
        repository.observeTransactions(currentUserId)
            .map<List<TransactionEntity>, UiState<List<TransactionEntity>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing transactions", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Nepodarilo sa načítať záznamy."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val filterControls = combine(
        _periodMode,
        _anchorDateKey,
        _typeFilter,
        _categoryFilterId,
        _searchQuery,
    ) { mode, anchor, typeFilter, catFilter, query ->
        FilterControls(mode, anchor, typeFilter, catFilter, query)
    }

    val uiState: StateFlow<UiState<FinanceDashboardState>> = combine(
        categoriesState,
        transactionsState,
        filterControls,
    ) { catState, txState, filters ->
        when {
            catState is UiState.Error -> UiState.Error(catState.message)
            txState is UiState.Error -> UiState.Error(txState.message)
            catState is UiState.Success && txState is UiState.Success -> {
                UiState.Success(
                    computeDashboardState(
                        categories = catState.data,
                        allTransactions = txState.data,
                        filters = filters,
                    )
                )
            }
            else -> UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
    )

    init {
        viewModelScope.launch {
            repository.seedDefaultCategoriesIfEmpty(currentUserId)
                .onFailure { e ->
                    Log.w(TAG, "Default category seeding failed: ${e.message}")
                }
        }
    }

    fun setPeriodMode(mode: PeriodMode) {
        _periodMode.value = mode
    }

    fun shiftPeriod(delta: Int) {
        _anchorDateKey.value = FinanceFormatters.shiftPeriod(_anchorDateKey.value, _periodMode.value, delta)
    }

    fun jumpToToday() {
        _anchorDateKey.value = FinanceFormatters.todayDateKey()
    }

    fun setTypeFilter(type: TransactionType?) {
        _typeFilter.value = type
        if (type != null && _categoryFilterId.value != null) {
            _categoryFilterId.value = null
        }
    }

    fun setCategoryFilter(categoryId: String?) {
        _categoryFilterId.value = if (_categoryFilterId.value == categoryId) null else categoryId
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun saveTransaction(
        existingId: String?,
        type: TransactionType,
        amountCents: Long,
        category: CategoryEntity,
        dateKey: String,
        note: String?,
        slot: IncomeSlot?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (existingId.isNullOrBlank()) {
                repository.addTransaction(currentUserId, type, amountCents, category, dateKey, note, slot)
            } else {
                repository.updateTransaction(currentUserId, existingId, type, amountCents, category, dateKey, note, slot)
            }
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(if (existingId.isNullOrBlank()) "Záznam bol uložený." else "Záznam bol upravený.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Nepodarilo sa uložiť záznam.")
            }
        }
    }

    fun deleteTransaction(transactionId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteTransaction(currentUserId, transactionId)
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Záznam bol odstránený.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Nepodarilo sa odstrániť záznam.")
            }
        }
    }

    fun saveCategory(
        existing: CategoryEntity?,
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: String,
        nextSortOrder: Long,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (existing == null) {
                repository.addCategory(currentUserId, name, type, iconKey, colorHex, nextSortOrder)
                    .map { }
            } else {
                repository.updateCategory(currentUserId, existing.id, name, iconKey, colorHex, existing.sortOrder)
            }
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(if (existing == null) "Kategória bola vytvorená." else "Kategória bola upravená.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Nepodarilo sa uložiť kategóriu.")
            }
        }
    }

    fun deleteCategory(categoryId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteCategory(currentUserId, categoryId)
            _isSaving.value = false
            result.onSuccess {
                if (_categoryFilterId.value == categoryId) {
                    _categoryFilterId.value = null
                }
                _snackbarEvents.tryEmit("Kategória bola odstránená.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Nepodarilo sa odstrániť kategóriu.")
            }
        }
    }

    fun notifyMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private fun computeDashboardState(
        categories: List<CategoryEntity>,
        allTransactions: List<TransactionEntity>,
        filters: FilterControls,
    ): FinanceDashboardState {
        val anchorMonthKey = FinanceFormatters.monthKeyFromDateKey(filters.anchorDateKey)
        val anchorYear = FinanceFormatters.yearFromDateKey(filters.anchorDateKey)

        val periodTx = when (filters.periodMode) {
            PeriodMode.DAY -> allTransactions.filter { it.dateKey == filters.anchorDateKey }
            PeriodMode.MONTH -> allTransactions.filter { it.monthKey == anchorMonthKey }
            PeriodMode.YEAR -> allTransactions.filter { it.year == anchorYear }
        }

        val query = filters.searchQuery.trim().lowercase()
        val filteredTx = periodTx.filter { tx ->
            val typeOk = filters.typeFilter == null || tx.parsedType == filters.typeFilter
            val catOk = filters.categoryFilterId == null || tx.categoryId == filters.categoryFilterId
            val searchOk = query.isEmpty() ||
                tx.categoryName.lowercase().contains(query) ||
                tx.note.orEmpty().lowercase().contains(query)
            typeOk && catOk && searchOk
        }

        val totalIncome = periodTx.filter { it.parsedType == TransactionType.INCOME }.sumOf { it.amountCents }
        val totalExpense = periodTx.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amountCents }
        val netBalance = totalIncome - totalExpense
        val savingsRate = if (totalIncome > 0L) {
            ((netBalance.toFloat() / totalIncome.toFloat()) * 100f).coerceIn(-999f, 100f)
        } else {
            0f
        }

        val expenseBreakdown = buildBreakdown(
            periodTx.filter { it.parsedType == TransactionType.EXPENSE },
            totalExpense,
            categories,
        )
        val incomeBreakdown = buildBreakdown(
            periodTx.filter { it.parsedType == TransactionType.INCOME },
            totalIncome,
            categories,
        )

        val dayDivisor = when (filters.periodMode) {
            PeriodMode.DAY -> 1
            PeriodMode.MONTH -> {
                val today = FinanceFormatters.todayDateKey()
                val todayMonth = FinanceFormatters.monthKeyFromDateKey(today)
                if (anchorMonthKey == todayMonth) FinanceFormatters.dayOfMonth(today).coerceAtLeast(1)
                else FinanceFormatters.daysInMonth(filters.anchorDateKey).coerceAtLeast(1)
            }
            PeriodMode.YEAR -> {
                val today = FinanceFormatters.todayDateKey()
                if (anchorYear == FinanceFormatters.yearFromDateKey(today)) {
                    FinanceFormatters.calendarFromDateKey(today).get(java.util.Calendar.DAY_OF_YEAR).coerceAtLeast(1)
                } else {
                    365
                }
            }
        }
        val avgDailyExpense = if (totalExpense > 0L) totalExpense / dayDivisor else 0L

        // Twice-monthly income tracker (always computed for anchorMonthKey so Overview/Charts show current month)
        val monthIncomeTx = allTransactions.filter {
            it.monthKey == anchorMonthKey && it.parsedType == TransactionType.INCOME
        }
        var firstSum = 0L
        var firstCount = 0
        var secondSum = 0L
        var secondCount = 0
        var otherSum = 0L
        monthIncomeTx.forEach { tx ->
            when (tx.parsedSlot) {
                IncomeSlot.HALF_1 -> {
                    firstSum += tx.amountCents
                    firstCount++
                }
                IncomeSlot.HALF_2 -> {
                    secondSum += tx.amountCents
                    secondCount++
                }
                else -> otherSum += tx.amountCents
            }
        }

        // 12-month series for anchorYear
        val yearTx = allTransactions.filter { it.year == anchorYear }
        val monthlySeries = (0..11).map { idx ->
            val mKey = "%04d-%02d".format(anchorYear, idx + 1)
            val mTx = yearTx.filter { it.monthKey == mKey }
            MonthlyBarData(
                monthIndex = idx,
                label = FinanceFormatters.monthNamesShort[idx],
                incomeCents = mTx.filter { it.parsedType == TransactionType.INCOME }.sumOf { it.amountCents },
                expenseCents = mTx.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amountCents },
            )
        }

        // 7-day rolling series ending at anchorDateKey
        val sevenKeys = FinanceFormatters.rollingSevenDateKeys(filters.anchorDateKey)
        val rollingSeven = sevenKeys.map { dk ->
            val dTx = allTransactions.filter { it.dateKey == dk }
            DailyBarData(
                dateKey = dk,
                shortLabel = FinanceFormatters.shortDayLabel(dk),
                expenseCents = dTx.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amountCents },
                incomeCents = dTx.filter { it.parsedType == TransactionType.INCOME }.sumOf { it.amountCents },
            )
        }

        val stats = PeriodStats(
            totalIncomeCents = totalIncome,
            totalExpenseCents = totalExpense,
            netBalanceCents = netBalance,
            savingsRatePercent = savingsRate,
            avgDailyExpenseCents = avgDailyExpense,
            topExpenseCategory = expenseBreakdown.firstOrNull(),
            transactionCount = periodTx.size,
            expenseBreakdown = expenseBreakdown,
            incomeBreakdown = incomeBreakdown,
            incomeHalfTracker = IncomeHalfTracker(firstSum, firstCount, secondSum, secondCount, otherSum),
            monthlySeries = monthlySeries,
            rollingSevenDays = rollingSeven,
        )

        return FinanceDashboardState(
            periodMode = filters.periodMode,
            anchorDateKey = filters.anchorDateKey,
            periodTitle = FinanceFormatters.formatPeriodTitle(filters.anchorDateKey, filters.periodMode),
            categories = categories,
            allTransactions = allTransactions,
            periodTransactions = periodTx,
            filteredTransactions = filteredTx,
            typeFilter = filters.typeFilter,
            categoryFilterId = filters.categoryFilterId,
            searchQuery = filters.searchQuery,
            stats = stats,
        )
    }

    private fun buildBreakdown(
        transactions: List<TransactionEntity>,
        totalCents: Long,
        categories: List<CategoryEntity>,
    ): List<CategorySummary> {
        if (transactions.isEmpty() || totalCents <= 0L) return emptyList()
        val catLookup = categories.associateBy { it.id }
        return transactions
            .groupBy { it.categoryId.ifBlank { it.categoryName } }
            .map { (key, list) ->
                val sample = list.first()
                val liveCat = catLookup[sample.categoryId]
                val sum = list.sumOf { it.amountCents }
                CategorySummary(
                    categoryId = key,
                    name = liveCat?.name ?: sample.categoryName,
                    colorHex = liveCat?.colorHex ?: sample.categoryColorHex,
                    iconKey = liveCat?.iconKey ?: sample.categoryIconKey,
                    amountCents = sum,
                    count = list.size,
                    percentage = (sum.toFloat() / totalCents.toFloat()) * 100f,
                )
            }
            .sortedByDescending { it.amountCents }
    }

    /** Computes stats for any chosen export period without mutating current UI filters. */
    fun buildExportSnapshot(
        state: FinanceDashboardState,
        mode: PeriodMode,
        anchorDateKey: String = state.anchorDateKey,
    ): Pair<PeriodStats, List<TransactionEntity>> {
        val controls = FilterControls(mode, anchorDateKey, null, null, "")
        val snap = computeDashboardState(state.categories, state.allTransactions, controls)
        return snap.stats to snap.periodTransactions
    }

    companion object {
        private const val TAG = "FinanceVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
