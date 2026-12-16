package hu.koltsegvetes.app.ui.budget

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.ui.components.AmountField
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.PeriodBar
import hu.koltsegvetes.app.ui.components.ProgressLine
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.util.AmountParser
import hu.koltsegvetes.app.util.CategoryShare
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.formatPercent
import hu.koltsegvetes.app.viewmodel.BudgetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(viewModel: BudgetViewModel, bottomBar: @Composable () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val (limited, unlimited) = uiState.budgetShares.partition { it.category.monthlyLimit != null }

    Scaffold(
        snackbarHost = { StatusSnackbarHost(uiState.statusMessage, viewModel) },
        topBar = { TopAppBar(title = { Text("Havi keretek", fontWeight = FontWeight.Bold) }) },
        bottomBar = bottomBar
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "period") {
                // A keret mindig egy hónapra szól, ezért itt hónapokat lehet léptetni
                PeriodBar(period = uiState.budgetMonth, onPeriodChange = viewModel::selectPeriod)
            }
            if (limited.isNotEmpty()) {
                item(key = "total") {
                    TotalBudgetCard(
                        spent = limited.sumOf { it.amount },
                        limit = limited.sumOf { it.category.monthlyLimit ?: 0.0 }
                    )
                }
            }
            items(items = limited, key = { it.category.id }) { share ->
                BudgetRow(share = share, onClick = { editingId = share.category.id })
            }
            if (unlimited.isNotEmpty()) {
                item(key = "unlimited") {
                    Text(
                        text = "Keret nélkül – koppints a beállításhoz",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
            items(items = unlimited, key = { it.category.id }) { share ->
                BudgetRow(share = share, onClick = { editingId = share.category.id })
            }
        }
    }

    uiState.categories.firstOrNull { it.id == editingId }?.let { category ->
        LimitDialog(
            category = category,
            onDismiss = { editingId = null },
            onSave = { viewModel.saveCategory(category.copy(monthlyLimit = it)) }
        )
    }
}

@Composable
private fun TotalBudgetCard(spent: Double, limit: Double) {
    SlotSurface(ColorSlot.INFO_CARD) { background ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = background)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val left = limit - spent
                Text(
                    text = if (left >= 0) "Még elkölthető" else "Túllépés",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatCurrency(kotlin.math.abs(left)),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (left >= 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(8.dp))
                ProgressLine(
                    fraction = (spent / limit).toFloat(),
                    color = if (left >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${formatCurrency(spent)} / ${formatCurrency(limit)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun BudgetRow(share: CategoryShare, onClick: () -> Unit) {
    val limit = share.category.monthlyLimit
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "Keret szerkesztése", onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(category = share.category)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row {
                Text(
                    text = share.category.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (limit == null) {
                        formatCurrency(share.amount)
                    } else {
                        "${formatCurrency(share.amount)} / ${formatCurrency(limit)}"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (limit != null) {
                val used = (share.amount / limit).toFloat()
                val statusColor = if (share.isOverLimit) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Spacer(modifier = Modifier.height(6.dp))
                ProgressLine(
                    fraction = used,
                    color = if (share.isOverLimit) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                Text(
                    text = if (share.isOverLimit) {
                        "${formatPercent(used)} – túllépve: ${formatCurrency(share.amount - limit)}"
                    } else {
                        "${formatPercent(used)} – maradt: ${formatCurrency(limit - share.amount)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun LimitDialog(
    category: CategoryEntity,
    onDismiss: () -> Unit,
    onSave: (Double?) -> Unit
) {
    var text by rememberSaveable(category.id) {
        mutableStateOf(category.monthlyLimit?.let(AmountParser::toInputText).orEmpty())
    }
    val limit = AmountParser.parse(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Havi keret: ${category.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Üresen hagyva a keret törlődik.")
                AmountField(text = text, onTextChange = { text = it }, label = "Havi keret (Ft)")
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isBlank() || limit != null,
                onClick = {
                    onSave(limit)
                    onDismiss()
                }
            ) {
                Text("Mentés")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Mégse") } }
    )
}
