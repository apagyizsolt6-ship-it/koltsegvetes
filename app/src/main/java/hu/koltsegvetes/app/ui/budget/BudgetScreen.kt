package hu.koltsegvetes.app.ui.budget

import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.ui.components.AmountField
import hu.koltsegvetes.app.ui.components.AppHeader
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.HeaderActions
import hu.koltsegvetes.app.ui.components.ProgressLine
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.ui.theme.usesSingleTextColor
import hu.koltsegvetes.app.util.AmountParser
import hu.koltsegvetes.app.util.CategoryShare
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import kotlin.math.abs

@Composable
fun BudgetScreen(
    viewModel: BudgetViewModel,
    headerActions: HeaderActions,
    bottomBar: @Composable () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val (limited, unlimited) = uiState.budgetShares.partition { it.category.monthlyLimit != null }

    Scaffold(
        snackbarHost = { StatusSnackbarHost(uiState.statusMessage, viewModel) },
        // A keret mindig egy hónapra szól, ezért itt hónapokat lehet léptetni
        topBar = {
            AppHeader(
                balance = uiState.totalBalance,
                period = uiState.budgetMonth,
                onPeriodChange = viewModel::selectPeriod,
                actions = headerActions
            )
        },
        bottomBar = bottomBar
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (limited.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "Még nincs havi keret. Koppints egy kategóriára, és állítsd be, " +
                            "mennyit szánsz rá.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                item(key = "total") {
                    RemainingSummary(
                        spent = limited.sumOf { it.amount },
                        limit = limited.sumOf { it.category.monthlyLimit ?: 0.0 },
                        remainingDays = uiState.remainingDays
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
            items(items = limited, key = { it.category.id }) { share ->
                BudgetRow(share = share, onClick = { editingId = share.category.id })
            }
            if (unlimited.isNotEmpty()) {
                item(key = "unlimited") {
                    Text(
                        text = "Keret nélküli kategóriák",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 18.dp, bottom = 6.dp)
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

/** A folyó hónapban a naponta elkölthető összeg, más hónapnál a teljes maradék. */
@Composable
private fun RemainingSummary(spent: Double, limit: Double, remainingDays: Int?) {
    val left = limit - spent
    val color = if (left < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    SlotSurface(ColorSlot.INFO_CARD) { background ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .padding(16.dp)
        ) {
            Text(
                text = when {
                    left < 0 -> "Túllépted a kereteket"
                    remainingDays != null -> "Naponta még ennyit költhetsz"
                    else -> "Ennyi maradt a keretekből"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatCurrency(
                    if (left >= 0 && remainingDays != null) left / remainingDays else abs(left)
                ),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = if (usesSingleTextColor(ColorSlot.INFO_CARD)) LocalContentColor.current else color
            )
            Spacer(modifier = Modifier.height(8.dp))
            ProgressLine(
                fraction = (spent / limit).toFloat(),
                color = if (usesSingleTextColor(ColorSlot.INFO_CARD)) LocalContentColor.current else color,
                height = 10.dp
            )
            if (remainingDays != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (remainingDays == 1) {
                        "Ma van a hónap utolsó napja"
                    } else {
                        "A hónapból még $remainingDays nap van hátra"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BudgetRow(share: CategoryShare, onClick: () -> Unit) {
    val limit = share.category.monthlyLimit
    SlotSurface(ColorSlot.ITEM_CARD) { background ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .clickable(onClickLabel = "Keret szerkesztése", onClick = onClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(category = share.category, size = 38.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row {
                        Text(
                            text = share.category.name,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        LimitStatus(share)
                    }
                    if (limit != null) {
                        Spacer(modifier = Modifier.height(7.dp))
                        ProgressLine(
                            fraction = (share.amount / limit).toFloat(),
                            color = if (share.isOverLimit) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun LimitStatus(share: CategoryShare) {
    val limit = share.category.monthlyLimit
    Text(
        text = when {
            limit == null -> "Beállítás"
            share.isOverLimit -> "túllépve ${formatCurrency(share.amount - limit)}"
            else -> "maradt ${formatCurrency(limit - share.amount)}"
        },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = if (share.isOverLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    )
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
