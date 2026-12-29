package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pre prácu s dátami sa musíte prihlásiť cez Google.")

    private fun categoriesRef(uid: String) =
        db.collection("users").document(uid).collection("categories")

    private fun transactionsRef(uid: String) =
        db.collection("users").document(uid).collection("transactions")

    fun observeCategories(userId: String): Flow<List<CategoryEntity>> = flow {
        require(userId.isNotBlank()) { "User ID nesmie byť prázdne." }
        val path = "users/$userId/categories"
        emitAll(
            categoriesRef(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CategoryEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(compareBy<CategoryEntity> { it.sortOrder }.thenBy { it.name.lowercase() })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<TransactionEntity>> = flow {
        require(userId.isNotBlank()) { "User ID nesmie byť prázdne." }
        val path = "users/$userId/transactions"
        emitAll(
            transactionsRef(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TransactionEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<TransactionEntity> { it.dateKey }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                            .thenByDescending { it.createdAt?.nanoseconds ?: 0 }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun seedDefaultCategoriesIfEmpty(userId: String): Result<Unit> {
        val path = "users/$userId/categories"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Prihlásený účet sa zmenil." }
            val existing = categoriesRef(uid).limit(1).get().await()
            if (existing.isEmpty) {
                val batch = db.batch()
                DefaultCategories.all.forEach { seed ->
                    val docRef = categoriesRef(uid).document(seed.docId)
                    val payload = mapOf(
                        "name" to seed.name,
                        "type" to seed.type.name,
                        "iconKey" to seed.iconKey,
                        "colorHex" to seed.colorHex,
                        "defaultCategory" to true,
                        "sortOrder" to seed.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    batch.set(docRef, payload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addCategory(
        userId: String,
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: String,
        sortOrder: Long,
    ): Result<String> {
        var docPath = "users/$userId/categories"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Prihlásený účet sa zmenil." }
            val trimmedName = name.trim()
            require(trimmedName.length in 1..40) { "Názov kategórie musí mať 1 až 40 znakov." }
            val normalizedColor = colorHex.trim().uppercase()
            require(Regex("^#[0-9A-F]{6}$").matches(normalizedColor)) { "Neplatná farba kategórie." }

            val docRef = categoriesRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "name" to trimmedName,
                "type" to type.name,
                "iconKey" to iconKey.take(30),
                "colorHex" to normalizedColor,
                "defaultCategory" to false,
                "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCategory(
        userId: String,
        categoryId: String,
        name: String,
        iconKey: String,
        colorHex: String,
        sortOrder: Long,
    ): Result<Unit> {
        val docPath = "users/$userId/categories/$categoryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Prihlásený účet sa zmenil." }
            require(categoryId.isNotBlank()) { "Chýba identifikátor kategórie." }
            val trimmedName = name.trim()
            require(trimmedName.length in 1..40) { "Názov kategórie musí mať 1 až 40 znakov." }
            val normalizedColor = colorHex.trim().uppercase()
            require(Regex("^#[0-9A-F]{6}$").matches(normalizedColor)) { "Neplatná farba kategórie." }

            val payload = mapOf(
                "name" to trimmedName,
                "iconKey" to iconKey.take(30),
                "colorHex" to normalizedColor,
                "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            categoriesRef(uid).document(categoryId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(userId: String, categoryId: String): Result<Unit> {
        val docPath = "users/$userId/categories/$categoryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Prihlásený účet sa zmenil." }
            require(categoryId.isNotBlank()) { "Chýba identifikátor kategórie." }
            categoriesRef(uid).document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTransaction(
        userId: String,
        type: TransactionType,
        amountCents: Long,
        category: CategoryEntity,
        dateKey: String,
        note: String?,
        slot: IncomeSlot?,
    ): Result<Unit> {
        var docPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Prihlásený účet sa zmenil." }
            require(amountCents in 1L..10_000_000_000L) { "Suma musí byť väčšia ako 0 €." }
            require(category.id.isNotBlank()) { "Vyberte platnú kategóriu." }
            require(Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey)) { "Neplatný dátum." }
            val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
            require((trimmedNote?.length ?: 0) <= 200) { "Poznámka môže mať najviac 200 znakov." }

            val monthKey = FinanceFormatters.monthKeyFromDateKey(dateKey)
            val year = FinanceFormatters.yearFromDateKey(dateKey).coerceIn(2000L, 2100L)

            val docRef = transactionsRef(uid).document()
            docPath = docRef.path
            val rawPayload: Map<String, Any?> = mapOf(
                "type" to type.name,
                "amountCents" to amountCents,
                "categoryId" to category.id,
                "categoryName" to category.name.take(40),
                "categoryColorHex" to category.colorHex.uppercase(),
                "categoryIconKey" to category.iconKey.take(30),
                "note" to trimmedNote,
                "dateKey" to dateKey,
                "monthKey" to monthKey,
                "year" to year,
                "slot" to if (type == TransactionType.INCOME) slot?.name else null,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawPayload.filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        userId: String,
        transactionId: String,
        type: TransactionType,
        amountCents: Long,
        category: CategoryEntity,
        dateKey: String,
        note: String?,
        slot: IncomeSlot?,
    ): Result<Unit> {
        val docPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Prihlásený účet sa zmenil." }
            require(transactionId.isNotBlank()) { "Chýba identifikátor záznamu." }
            require(amountCents in 1L..10_000_000_000L) { "Suma musí byť väčšia ako 0 €." }
            require(category.id.isNotBlank()) { "Vyberte platnú kategóriu." }
            require(Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey)) { "Neplatný dátum." }
            val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
            require((trimmedNote?.length ?: 0) <= 200) { "Poznámka môže mať najviac 200 znakov." }

            val monthKey = FinanceFormatters.monthKeyFromDateKey(dateKey)
            val year = FinanceFormatters.yearFromDateKey(dateKey).coerceIn(2000L, 2100L)

            val payload = mapOf<String, Any>(
                "type" to type.name,
                "amountCents" to amountCents,
                "categoryId" to category.id,
                "categoryName" to category.name.take(40),
                "categoryColorHex" to category.colorHex.uppercase(),
                "categoryIconKey" to category.iconKey.take(30),
                "note" to (trimmedNote ?: FieldValue.delete()),
                "dateKey" to dateKey,
                "monthKey" to monthKey,
                "year" to year,
                "slot" to if (type == TransactionType.INCOME && slot != null) slot.name else FieldValue.delete(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            transactionsRef(uid).document(transactionId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit> {
        val docPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Prihlásený účet sa zmenil." }
            require(transactionId.isNotBlank()) { "Chýba identifikátor záznamu." }
            transactionsRef(uid).document(transactionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
