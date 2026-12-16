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
    0xFF3366CCL, 0xFF5C6BC0L, 0xFF3F51B5L, 0xFF6A4CE2L, 0xFF9C27B0L, 0xFFB0559BL,
    0xFFE0457BL, 0xFFF06292L, 0xFFF44336L, 0xFFB71C1CL, 0xFFE64A19L, 0xFFFF9800L,
    0xFFF2B700L, 0xFFA9A81CL, 0xFF8BC34AL, 0xFF4CAF50L, 0xFF1B8A3AL, 0xFF009688L,
    0xFF22AA99L, 0xFF0099C6L, 0xFF4F9DDEL, 0xFF607D8BL, 0xFF795548L, 0xFF8D5B00L
)

/** Új kategória, vagy [initial] megadásakor átnevezés, ikon, szín és keret módosítása. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryDialog(
    initial: CategoryEntity?,
    defaultType: TransactionType = TransactionType.EXPENSE,
    usedColors: List<Long> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (CategoryEntity) -> Unit
) {
    var type by rememberSaveable { mutableStateOf(initial?.type ?: defaultType) }
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var selectedColor by rememberSaveable {
        mutableLongStateOf(
            initial?.colorHex
                ?: categoryColors.firstOrNull { it !in usedColors }
                ?: categoryColors.first()
        )
    }
    var iconKey by rememberSaveable { mutableStateOf(CategoryIcons.find(initial?.iconKey).key) }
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
                if (type == TransactionType.EXPENSE) {
                    AmountField(
                        text = limitText,
                        onTextChange = { limitText = it },
                        label = "Havi keret (Ft, opcionális)"
                    )
                }
                SectionLabel("Ikon")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIcons.all.forEach { icon ->
                        IconOption(
                            icon = icon,
                            color = Color(selectedColor),
                            isSelected = icon.key == iconKey,
                            onClick = { iconKey = icon.key }
                        )
                    }
                }
                SectionLabel("Szín")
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
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && isLimitValid,
                onClick = {
                    onConfirm(
                        CategoryEntity(
                            id = initial?.id ?: 0,
                            sortOrder = initial?.sortOrder ?: 0,
                            name = name.trim(),
                            colorHex = selectedColor,
                            type = type,
                            monthlyLimit = limit.takeIf { type == TransactionType.EXPENSE },
                            iconKey = iconKey
                        )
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
                tint = iconTintOn(Color(colorHex)),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun IconOption(icon: CategoryIcon, color: Color, isSelected: Boolean, onClick: () -> Unit) {
    val background = if (isSelected) color else MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon.image,
            contentDescription = if (isSelected) "${icon.label}, kiválasztva" else icon.label,
            tint = if (isSelected) iconTintOn(color) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
    }
}
