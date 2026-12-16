package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.util.AmountParser

@Composable
fun EditCategoryLimitDialog(
    category: CategoryEntity,
    onDismiss: () -> Unit,
    onSaveLimit: (newLimit: Double?) -> Unit
) {
    var limitText by rememberSaveable(category.id) {
        mutableStateOf(category.monthlyLimit?.let(AmountParser::toInputText).orEmpty())
    }
    val limit = AmountParser.parse(limitText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Havi keret: ${category.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Állítsd be a havi kiadási limitet forintban. Üresen hagyva a keret törlődik.")
                AmountField(
                    text = limitText,
                    onTextChange = { limitText = it },
                    label = "Havi keret (Ft)"
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = limitText.isBlank() || limit != null,
                onClick = {
                    onSaveLimit(limit)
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
