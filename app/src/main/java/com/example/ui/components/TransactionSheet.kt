package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CategoryEntity
import com.example.data.CategoryVisuals
import com.example.data.FinanceFormatters
import com.example.data.IncomeSlot
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.theme.LocalFinanceColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    categories: List<CategoryEntity>,
    initialType: TransactionType,
    initialDateKey: String,
    initialSlot: IncomeSlot?,
    editingTransaction: TransactionEntity?,
    isSaving: Boolean,
    onSave: (
        existingId: String?,
        type: TransactionType,
        amountCents: Long,
        category: CategoryEntity,
        dateKey: String,
        note: String?,
        slot: IncomeSlot?,
    ) -> Unit,
    onDelete: (String) -> Unit,
    onAddCategoryRequest: (TransactionType) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val financeColors = LocalFinanceColors.current

    var type by remember(editingTransaction, initialType) {
        mutableStateOf(editingTransaction?.parsedType ?: initialType)
    }
    var amountText by remember(editingTransaction) {
        mutableStateOf(
            if (editingTransaction != null) FinanceFormatters.formatCentsForInput(editingTransaction.amountCents)
            else ""
        )
    }
    var dateKey by remember(editingTransaction, initialDateKey) {
        mutableStateOf(editingTransaction?.dateKey ?: initialDateKey)
    }
    var note by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.note.orEmpty())
    }
    var slot by remember(editingTransaction, initialSlot) {
        mutableStateOf(editingTransaction?.parsedSlot ?: initialSlot ?: IncomeSlot.HALF_1)
    }
    var selectedCategoryId by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.categoryId)
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val availableCategories = remember(categories, type) {
        categories.filter { it.parsedType == type }
    }

    LaunchedEffect(availableCategories) {
        if (availableCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = availableCategories.firstOrNull()?.id
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = FinanceFormatters.utcMillisFromDateKey(dateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dateKey = FinanceFormatters.dateKeyFromUtcMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) { Text("Vybrať") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (editingTransaction == null) R.string.sheet_new_entry else R.string.sheet_edit_entry
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = onDismiss, enabled = !isSaving) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            // Segmented Type Toggle: Výdavok | Príjem
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TransactionType.entries.forEach { entryType ->
                        val selected = type == entryType
                        val activeBg = if (entryType == TransactionType.EXPENSE) financeColors.expense
                        else financeColors.income
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) activeBg else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_type_${entryType.name.lowercase()}"),
                            onClick = {
                                type = entryType
                                validationError = null
                            },
                        ) {
                            Box(
                                modifier = Modifier.height(44.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = entryType.labelSk,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == ',' || it == '.' }
                    if (filtered.length <= 12) {
                        amountText = filtered
                        validationError = null
                    }
                },
                label = { Text(stringResource(R.string.field_amount)) },
                placeholder = { Text("0,00") },
                trailingIcon = {
                    Text(
                        text = "€",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                },
                textStyle = MaterialTheme.typography.headlineMedium,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amount_input"),
            )

            // Twice-monthly Income Slot pills
            if (type == TransactionType.INCOME) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.field_income_slot),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IncomeSlot.entries.forEach { slotOption ->
                            val selected = slot == slotOption
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) financeColors.incomeContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (selected) BorderStroke(1.5.dp, financeColors.income) else null,
                                modifier = Modifier.testTag("income_slot_${slotOption.name.lowercase()}"),
                                onClick = { slot = slotOption },
                            ) {
                                Text(
                                    text = slotOption.labelSk,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) financeColors.income
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Category picker grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.field_category),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextButton(
                        onClick = { onAddCategoryRequest(type) },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.new_category_short))
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    availableCategories.forEach { cat ->
                        val selected = cat.id == selectedCategoryId
                        val catColor = CategoryVisuals.colorFromHex(cat.colorHex)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) catColor.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = if (selected) BorderStroke(1.5.dp, catColor)
                            else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("category_chip_${cat.id}"),
                            onClick = {
                                selectedCategoryId = cat.id
                                validationError = null
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = CategoryVisuals.iconForKey(cat.iconKey),
                                    contentDescription = null,
                                    tint = catColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Date selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.field_date),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                        .testTag("date_picker_field"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = FinanceFormatters.formatDateHeader(dateKey),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Note input
            OutlinedTextField(
                value = note,
                onValueChange = {
                    if (it.length <= 200) {
                        note = it
                        validationError = null
                    }
                },
                label = { Text(stringResource(R.string.field_note)) },
                placeholder = { Text(stringResource(R.string.field_note_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_input"),
            )

            if (validationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (editingTransaction != null) {
                    OutlinedButton(
                        onClick = { onDelete(editingTransaction.id) },
                        enabled = !isSaving,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("delete_transaction_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
                    }
                }

                Button(
                    onClick = {
                        val cents = FinanceFormatters.parseAmountToCents(amountText)
                        val selectedCat = availableCategories.firstOrNull { it.id == selectedCategoryId }
                        when {
                            cents == null -> validationError = "Zadajte platnú sumu väčšiu ako 0 €."
                            selectedCat == null -> validationError = "Vyberte kategóriu."
                            note.length > 200 -> validationError = "Poznámka môže mať najviac 200 znakov."
                            else -> onSave(
                                editingTransaction?.id,
                                type,
                                cents,
                                selectedCat,
                                dateKey,
                                note.trim().takeIf { it.isNotEmpty() },
                                if (type == TransactionType.INCOME) slot else null,
                            )
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_transaction_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.save_entry),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
