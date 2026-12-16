package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.util.AmountParser
import hu.koltsegvetes.app.util.DateUtils
import hu.koltsegvetes.app.util.formatDate

/** Új tétel rögzítése, vagy [initial] megadásakor annak szerkesztése. */
@Composable
fun TransactionDialog(
    initial: TransactionEntity?,
    defaultDate: Long,
    categories: List<CategoryEntity>,
    defaultCategory: CategoryEntity? = null,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit
) {
    var type by rememberSaveable {
        mutableStateOf(initial?.type ?: defaultCategory?.type ?: TransactionType.EXPENSE)
    }
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var amountText by rememberSaveable {
        mutableStateOf(initial?.let { AmountParser.toInputText(it.amount) }.orEmpty())
    }
    var note by rememberSaveable { mutableStateOf(initial?.note.orEmpty()) }
    var categoryId by rememberSaveable { mutableStateOf(initial?.categoryId ?: defaultCategory?.id) }
    var date by rememberSaveable { mutableLongStateOf(initial?.date ?: defaultDate) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    val availableCategories = categories.filter { it.type == type }
    val category = availableCategories.firstOrNull { it.id == categoryId }
        ?: availableCategories.firstOrNull()
    val amount = AmountParser.parse(amountText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Új tétel rögzítése" else "Tétel szerkesztése") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionTypeSelector(selected = type, onSelect = { type = it })
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Megnevezés (üresen: a kategória neve)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                AmountField(
                    text = amountText,
                    onTextChange = { amountText = it },
                    label = "Összeg (Ft)"
                )
                CategoryDropdown(
                    categories = availableCategories,
                    selected = category,
                    onSelect = { categoryId = it.id }
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Dátum: ${formatDate(date)}")
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Megjegyzés (opcionális)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = amount != null && category != null,
                onClick = {
                    if (amount != null && category != null) {
                        onSave(
                            TransactionEntity(
                                id = initial?.id ?: 0,
                                title = title.trim().ifEmpty { category.name },
                                amount = amount,
                                type = type,
                                categoryId = category.id,
                                date = date,
                                note = note.trim().ifEmpty { null }
                            )
                        )
                        onDismiss()
                    }
                }
            ) {
                Text("Mentés")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Mégse")
            }
        }
    )

    if (showDatePicker) {
        TransactionDatePicker(
            date = date,
            onDismiss = { showDatePicker = false },
            onSelect = { date = it }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionDatePicker(
    date: Long,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.localDateToUtcMidnight(date)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        onSelect(DateUtils.utcMidnightToLocalDate(it, timeSource = date))
                    }
                    onDismiss()
                }
            ) {
                Text("Kiválasztás")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Mégse")
            }
        }
    ) {
        DatePicker(state = state)
    }
}
