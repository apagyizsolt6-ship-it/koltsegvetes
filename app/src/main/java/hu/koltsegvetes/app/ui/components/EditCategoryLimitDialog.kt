package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.viewmodel.CategoryBudgetProgress

@Composable
fun EditCategoryLimitDialog(
    budgetItem: CategoryBudgetProgress,
    onDismiss: () -> Unit,
    onSaveLimit: (categoryId: Long, newLimit: Double?) -> Unit
) {
    val initialText = budgetItem.monthlyLimit?.toLong()?.toString() ?: ""
    var limitText by remember(budgetItem.category.id) { mutableStateOf(initialText) }

    val parsedLimit = limitText.trim().replace(",", ".").toDoubleOrNull()
    val isBlankInput = limitText.isBlank()
    val isValid = isBlankInput || (parsedLimit != null && parsedLimit > 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Havi keret: ${budgetItem.category.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Állítsd be a havi kiadási limitet forintban. Üresen hagyva a keret törlődik."
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Havi keret (Ft)") },
                    placeholder = { Text("pl. 120000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = !isValid,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid,
                onClick = {
                    val finalLimit = if (isBlankInput) null else parsedLimit
                    onSaveLimit(budgetItem.category.id, finalLimit)
                    onDismiss()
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
