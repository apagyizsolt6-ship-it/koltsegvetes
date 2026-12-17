package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.util.SplitPart
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.isSplitComplete
import hu.koltsegvetes.app.util.splitRemainder

/** Egy összeg szétosztása: amit a többi kategória nem visz el, a [main] kategóriáé marad. */
@Composable
fun SplitEditor(
    total: Double,
    main: CategoryEntity,
    parts: List<SplitPart>,
    categories: List<CategoryEntity>,
    isPickingPart: Boolean,
    onPickingChange: (Boolean) -> Unit,
    onPartsChange: (List<SplitPart>) -> Unit,
    onAddCategory: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val remainder = splitRemainder(total, parts)
    val unused = categories.filter { category ->
        category.id != main.id && parts.none { it.categoryId == category.id }
    }

    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 10.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${formatCurrency(total)} szétosztása",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCancel) { Text("Mégse") }
        }

        SplitRow(category = main, detail = "Ami a többi után marad") {
            Text(
                text = formatCurrency(remainder),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (remainder > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(end = 12.dp)
            )
        }
        parts.forEach { part ->
            val category = categories.firstOrNull { it.id == part.categoryId } ?: return@forEach
            SplitRow(category = category, detail = null) {
                OutlinedTextField(
                    value = part.amountText,
                    onValueChange = { text ->
                        onPartsChange(parts.map { if (it == part) it.copy(amountText = text) else it })
                    },
                    label = { Text("Összeg") },
                    singleLine = true,
                    isError = part.amountText.isNotBlank() && part.amount == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.width(130.dp)
                )
                IconButton(onClick = { onPartsChange(parts - part) }) {
                    Icon(Icons.Default.Close, contentDescription = "${category.name} kivétele")
                }
            }
        }

        if (remainder <= 0) {
            Text(
                text = "A részek összege kevesebb legyen, mint ${formatCurrency(total)}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        if (isPickingPart) {
            Text(
                text = "Melyik kategóriába menjen még belőle?",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)
            )
            CategoryPicker(
                categories = unused,
                onPick = {
                    onPartsChange(parts + SplitPart(it.id))
                    onPickingChange(false)
                },
                onAddCategory = onAddCategory
            )
        } else {
            TextButton(
                onClick = { onPickingChange(true) },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Másik kategória")
            }
            Button(
                onClick = onSave,
                enabled = isSplitComplete(total, parts),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(54.dp)
            ) {
                Text(
                    text = if (parts.isEmpty()) "Mentés" else "Mentés ${parts.size + 1} tételként",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SplitRow(category: CategoryEntity, detail: String?, trailing: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 6.dp, end = 4.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(category = category, size = 38.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing()
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
