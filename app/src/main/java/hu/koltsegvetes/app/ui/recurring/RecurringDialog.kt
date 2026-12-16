package hu.koltsegvetes.app.ui.recurring

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.RecurringTransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.components.AmountField
import hu.koltsegvetes.app.ui.components.CategoryDropdown
import hu.koltsegvetes.app.ui.components.TransactionTypeSelector
import hu.koltsegvetes.app.util.AmountParser
import hu.koltsegvetes.app.util.DateUtils
import hu.koltsegvetes.app.util.RecurringSchedule
import java.util.Calendar

@Composable
fun RecurringDialog(
    initial: RecurringTransactionEntity?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (rule: RecurringTransactionEntity, includeCurrentMonth: Boolean) -> Unit
) {
    var type by rememberSaveable { mutableStateOf(initial?.type ?: TransactionType.EXPENSE) }
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var amountText by rememberSaveable {
        mutableStateOf(initial?.let { AmountParser.toInputText(it.amount) }.orEmpty())
    }
    var dayText by rememberSaveable { mutableStateOf(initial?.dayOfMonth?.toString().orEmpty()) }
    var note by rememberSaveable { mutableStateOf(initial?.note.orEmpty()) }
    var categoryId by rememberSaveable { mutableStateOf(initial?.categoryId) }
    var includeCurrentMonth by rememberSaveable { mutableStateOf(false) }

    val availableCategories = categories.filter { it.type == type }
    val category = availableCategories.firstOrNull { it.id == categoryId }
        ?: availableCategories.firstOrNull()
    val amount = AmountParser.parse(amountText)
    val day = dayText.trim().toIntOrNull()?.takeIf { it in 1..31 }
    val recordedThisMonth = initial != null &&
        initial.lastGeneratedMonth >= DateUtils.monthIndex(Calendar.getInstance())
    val canIncludeCurrentMonth = day != null && !recordedThisMonth &&
        (initial == null || initial.isActive) && RecurringSchedule.isDueThisMonth(day)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Új ismétlődő tétel" else "Ismétlődő tétel szerkesztése") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionTypeSelector(selected = type, onSelect = { type = it })
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Megnevezés (pl. Albérlet)") },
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
                OutlinedTextField(
                    value = dayText,
                    onValueChange = { dayText = it },
                    label = { Text("A hónap napja (1–31)") },
                    supportingText = { Text("Rövidebb hónapban az utolsó napon.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = dayText.isNotBlank() && day == null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (canIncludeCurrentMonth) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { includeCurrentMonth = !includeCurrentMonth },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeCurrentMonth,
                            onCheckedChange = { includeCurrentMonth = it }
                        )
                        Text("Az e havi tételt is rögzítse most")
                    }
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
                enabled = title.isNotBlank() && amount != null && day != null && category != null,
                onClick = {
                    if (amount != null && day != null && category != null) {
                        onSave(
                            RecurringTransactionEntity(
                                id = initial?.id ?: 0,
                                title = title.trim(),
                                amount = amount,
                                type = type,
                                categoryId = category.id,
                                dayOfMonth = day,
                                note = note.trim().ifEmpty { null },
                                // A tényleges kiindulópontot a repository számolja ki.
                                lastGeneratedMonth = initial?.lastGeneratedMonth ?: 0
                            ),
                            canIncludeCurrentMonth && includeCurrentMonth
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
}
