package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.util.AmountParser

private val categoryColors = listOf(
    0xFF4CAF50L, // Zöld
    0xFF2196F3L, // Kék
    0xFFFF9800L, // Narancs
    0xFF9C27B0L, // Lila
    0xFFF44336L, // Piros
    0xFF009688L, // Türkiz
    0xFF3F51B5L, // Indigó
    0xFF795548L, // Barna
    0xFF607D8BL, // Kékesszürke
    0xFF8BC34AL  // Világoszöld
)

/** Új kategória, vagy [initial] megadásakor átnevezés, szín és keret módosítása. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryDialog(
    initial: CategoryEntity?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: Long, type: TransactionType, monthlyLimit: Double?) -> Unit
) {
    var type by rememberSaveable { mutableStateOf(initial?.type ?: TransactionType.EXPENSE) }
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var selectedColor by rememberSaveable {
        mutableLongStateOf(initial?.colorHex ?: categoryColors.first())
    }
    var limitText by rememberSaveable {
        mutableStateOf(initial?.monthlyLimit?.let(AmountParser::toInputText).orEmpty())
    }

    val limit = AmountParser.parse(limitText)
    val isLimitValid = type == TransactionType.INCOME || limitText.isBlank() || limit != null
    val colorOptions = (categoryColors + listOfNotNull(initial?.colorHex)).distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Új kategória létrehozása" else "Kategória szerkesztése") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (initial == null) {
                    TransactionTypeSelector(selected = type, onSelect = { type = it })
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Kategória neve (pl. Ruházat)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Kategória színe",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    colorOptions.forEach { colorHex ->
                        ColorOption(
                            colorHex = colorHex,
                            isSelected = selectedColor == colorHex,
                            onClick = { selectedColor = colorHex }
                        )
                    }
                }
                if (type == TransactionType.EXPENSE) {
                    AmountField(
                        text = limitText,
                        onTextChange = { limitText = it },
                        label = "Havi keret (Ft, opcionális)"
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && isLimitValid,
                onClick = {
                    onConfirm(
                        name.trim(),
                        selectedColor,
                        type,
                        limit.takeIf { type == TransactionType.EXPENSE }
                    )
                    onDismiss()
                }
            ) {
                Text(if (initial == null) "Létrehozás" else "Mentés")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Mégse")
            }
        }
    )
}

@Composable
private fun ColorOption(colorHex: Long, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(colorHex))
            .border(
                width = if (isSelected) 2.5.dp else 0.dp,
                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Kiválasztva",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
