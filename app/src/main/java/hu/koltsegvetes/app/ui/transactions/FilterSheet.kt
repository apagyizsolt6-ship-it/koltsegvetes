package hu.koltsegvetes.app.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.components.AmountField
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.SegmentedSelector
import hu.koltsegvetes.app.util.AmountParser
import hu.koltsegvetes.app.util.TransactionFilter
import hu.koltsegvetes.app.util.TransactionOrder

/** A szűrő beállításai. Minden módosítás azonnal érvényes, a gomb csak bezárja a panelt. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    filter: TransactionFilter,
    categories: List<CategoryEntity>,
    periodLabel: String,
    foundCount: Int,
    onFilterChange: (TransactionFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var minText by rememberSaveable {
        mutableStateOf(filter.minAmount?.let(AmountParser::toInputText).orEmpty())
    }
    var maxText by rememberSaveable {
        mutableStateOf(filter.maxAmount?.let(AmountParser::toInputText).orEmpty())
    }
    // Elöl a kiadások, azon belül a saját sorrend
    val offered = categories
        .filter { filter.type == null || it.type == filter.type }
        .sortedBy { it.type == TransactionType.INCOME }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Sok kategóriánál se csússzon az állapotsor alá
        modifier = Modifier.statusBarsPadding(),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(modifier = Modifier.imePadding()) {
            Row(
                modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Szűrés",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Időszak: $periodLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = {
                        minText = ""
                        maxText = ""
                        onFilterChange(TransactionFilter())
                    },
                    enabled = filter.isActive || minText.isNotEmpty() || maxText.isNotEmpty()
                ) {
                    Text("Törlés")
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                FilterSection("Típus") {
                    SegmentedSelector(
                        options = listOf(
                            null to "Mind",
                            TransactionType.EXPENSE to "Kiadás",
                            TransactionType.INCOME to "Bevétel"
                        ),
                        selected = filter.type,
                        onSelect = { onFilterChange(filter.withType(it, categories)) }
                    )
                }
                FilterSection("Kategória") {
                    CategoryChips(
                        categories = offered,
                        selectedIds = filter.categoryIds,
                        onToggle = { onFilterChange(filter.toggled(it)) }
                    )
                }
                FilterSection("Összeg") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            AmountField(
                                text = minText,
                                onTextChange = {
                                    minText = it
                                    onFilterChange(filter.copy(minAmount = AmountParser.parse(it)))
                                },
                                label = "Legalább"
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            AmountField(
                                text = maxText,
                                onTextChange = {
                                    maxText = it
                                    onFilterChange(filter.copy(maxAmount = AmountParser.parse(it)))
                                },
                                label = "Legfeljebb"
                            )
                        }
                    }
                }
                FilterSection("Sorrend") {
                    SegmentedSelector(
                        options = listOf(
                            TransactionOrder.NEWEST to "Legújabb elöl",
                            TransactionOrder.LARGEST to "Legnagyobb elöl"
                        ),
                        selected = filter.order,
                        onSelect = { onFilterChange(filter.copy(order = it)) }
                    )
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(54.dp)
            ) {
                Text(
                    text = if (foundCount == 0) "Nincs ilyen tétel" else "$foundCount tétel mutatása",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryChips(
    categories: List<CategoryEntity>,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        categories.forEach { category ->
            CategoryChip(
                category = category,
                isSelected = category.id in selectedIds,
                onToggle = { onToggle(category.id) }
            )
        }
    }
}

@Composable
private fun CategoryChip(category: CategoryEntity, isSelected: Boolean, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(shape)
            .background(if (isSelected) scheme.primaryContainer else scheme.surfaceContainerLowest)
            .border(2.dp, if (isSelected) scheme.primary else scheme.outlineVariant, shape)
            .toggleable(value = isSelected, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = 6.dp, end = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(category = category, size = 32.dp)
        Text(
            text = category.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 220.dp)
        )
    }
}
