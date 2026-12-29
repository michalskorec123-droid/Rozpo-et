package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TransactionType(val labelSk: String) {
    EXPENSE("Výdavok"),
    INCOME("Príjem");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class IncomeSlot(val labelSk: String) {
    HALF_1("1. príjem"),
    HALF_2("2. príjem"),
    OTHER("Iný príjem");

    companion object {
        fun fromRaw(raw: String?): IncomeSlot? =
            if (raw.isNullOrBlank()) null else entries.firstOrNull { it.name == raw }
    }
}

enum class PeriodMode(val labelSk: String) {
    DAY("Deň"),
    MONTH("Mesiac"),
    YEAR("Rok"),
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class CategoryEntity(
    @DocumentId val id: String = "",
    val name: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val iconKey: String = "category",
    val colorHex: String = "#16A34A",
    val defaultCategory: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedType: TransactionType
        get() = TransactionType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class TransactionEntity(
    @DocumentId val id: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val amountCents: Long = 0L,
    val categoryId: String = "",
    val categoryName: String = "",
    val categoryColorHex: String = "#16A34A",
    val categoryIconKey: String = "category",
    val note: String? = null,
    val dateKey: String = "",
    val monthKey: String = "",
    val year: Long = 2026L,
    val slot: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedType: TransactionType
        get() = TransactionType.fromRaw(type)

    val parsedSlot: IncomeSlot?
        get() = IncomeSlot.fromRaw(slot)
}

data class CategorySeed(
    val docId: String,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: String,
    val sortOrder: Long,
)

object DefaultCategories {
    val all: List<CategorySeed> = listOf(
        // Výdavky podľa zadania používateľa
        CategorySeed("exp_potraviny", "Potraviny", TransactionType.EXPENSE, "shopping_cart", "#16A34A", 0),
        CategorySeed("exp_drogeria", "Drogéria", TransactionType.EXPENSE, "spa", "#0891B2", 1),
        CategorySeed("exp_lieky", "Lieky", TransactionType.EXPENSE, "medication", "#DC2626", 2),
        CategorySeed("exp_vylety", "Výlety", TransactionType.EXPENSE, "flight_takeoff", "#D97706", 3),
        CategorySeed("exp_energie", "Energie", TransactionType.EXPENSE, "bolt", "#7C3AED", 4),
        CategorySeed("exp_najomne", "Nájomné", TransactionType.EXPENSE, "home", "#1E293B", 5),
        CategorySeed("exp_ostatne", "Ostatné", TransactionType.EXPENSE, "category", "#64748B", 6),
        // Príjmy (2× mesačne workflow + ostatné)
        CategorySeed("inc_vyplata", "Výplata", TransactionType.INCOME, "payments", "#0F766E", 10),
        CategorySeed("inc_zaloha", "Záloha / 2. príjem", TransactionType.INCOME, "account_balance_wallet", "#15803D", 11),
        CategorySeed("inc_ostatne", "Ostatný príjem", TransactionType.INCOME, "trending_up", "#0284C7", 12),
    )
}

data class CategorySummary(
    val categoryId: String,
    val name: String,
    val colorHex: String,
    val iconKey: String,
    val amountCents: Long,
    val count: Int,
    val percentage: Float,
)

data class MonthlyBarData(
    val monthIndex: Int, // 0..11
    val label: String,
    val incomeCents: Long,
    val expenseCents: Long,
)

data class DailyBarData(
    val dateKey: String,
    val shortLabel: String,
    val expenseCents: Long,
    val incomeCents: Long,
)

data class IncomeHalfTracker(
    val firstTotalCents: Long,
    val firstCount: Int,
    val secondTotalCents: Long,
    val secondCount: Int,
    val otherTotalCents: Long,
)

data class PeriodStats(
    val totalIncomeCents: Long,
    val totalExpenseCents: Long,
    val netBalanceCents: Long,
    val savingsRatePercent: Float,
    val avgDailyExpenseCents: Long,
    val topExpenseCategory: CategorySummary?,
    val transactionCount: Int,
    val expenseBreakdown: List<CategorySummary>,
    val incomeBreakdown: List<CategorySummary>,
    val incomeHalfTracker: IncomeHalfTracker,
    val monthlySeries: List<MonthlyBarData>,
    val rollingSevenDays: List<DailyBarData>,
)
