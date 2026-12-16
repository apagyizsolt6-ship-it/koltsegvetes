package hu.koltsegvetes.app.ui.recurring

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.RecurringWithCategory
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.util.RecurringSchedule
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.formatDate
import hu.koltsegvetes.app.viewmodel.BudgetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(viewModel: BudgetViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        snackbarHost = { StatusSnackbarHost(uiState.statusMessage, viewModel) },
        topBar = {
            TopAppBar(
                title = { Text("Ismétlődő tételek", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Új ismétlődő tétel")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (uiState.recurring.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "Még nincs ismétlődő tétel. Vedd fel például a fizetést, a rezsit vagy " +
                            "az előfizetéseket, és az app minden hónapban rögzíti őket.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(
                items = uiState.recurring,
                key = { it.recurring.id }
            ) { item ->
                RecurringRow(
                    item = item,
                    onEdit = { editingId = item.recurring.id },
                    onToggle = { viewModel.setRecurringActive(item.recurring.id, it) },
                    onDelete = { deletingId = item.recurring.id }
                )
            }
        }
    }

    if (showAddDialog) {
        RecurringDialog(
            initial = null,
            categories = uiState.categories,
            onDismiss = { showAddDialog = false },
            onSave = viewModel::saveRecurring
        )
    }

    uiState.recurring.firstOrNull { it.recurring.id == editingId }?.let { item ->
        RecurringDialog(
            initial = item.recurring,
            categories = uiState.categories,
            onDismiss = { editingId = null },
            onSave = viewModel::saveRecurring
        )
    }

    uiState.recurring.firstOrNull { it.recurring.id == deletingId }?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingId = null },
            title = { Text("Törlöd: ${item.recurring.title}?") },
            text = { Text("A már rögzített tételek megmaradnak, csak újak nem készülnek.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteRecurring(item.recurring)
                        deletingId = null
                    }
                ) {
                    Text("Törlés")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingId = null }) {
                    Text("Mégse")
                }
            }
        )
    }
}

@Composable
private fun RecurringRow(
    item: RecurringWithCategory,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val rule = item.recurring
    val sign = if (rule.type == TransactionType.EXPENSE) "-" else "+"

    SlotSurface(ColorSlot.ITEM_CARD) { background ->
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Szerkesztés", onClick = onEdit),
            colors = CardDefaults.cardColors(containerColor = background)
        ) {
            Row(
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(category = item.category)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rule.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$sign${formatCurrency(rule.amount)} • ${item.category.name}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = if (rule.isActive) {
                            val next = RecurringSchedule.nextDate(rule.lastGeneratedMonth, rule.dayOfMonth)
                            "Következő: ${formatDate(next)}"
                        } else {
                            "Szünetel"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = rule.isActive, onCheckedChange = onToggle)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "${rule.title} törlése")
                }
            }
        }
    }
}
