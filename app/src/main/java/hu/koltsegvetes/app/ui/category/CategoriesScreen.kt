package hu.koltsegvetes.app.ui.category

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.CategoryDialog
import hu.koltsegvetes.app.ui.components.CategoryDropdown
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.viewmodel.BudgetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(viewModel: BudgetViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDeleteUnused by rememberSaveable { mutableStateOf(false) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        snackbarHost = { StatusSnackbarHost(uiState.statusMessage, viewModel) },
        topBar = {
            TopAppBar(
                title = { Text("Kategóriák", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza")
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteUnused = true }) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = "Nem használt kategóriák törlése"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Új kategória")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            // Alul hely marad, hogy a lebegő gomb ne takarja az utolsó sort
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                TransactionType.EXPENSE to "Kiadások",
                TransactionType.INCOME to "Bevételek"
            ).forEach { (type, label) ->
                item(key = "header_$type") {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(
                    items = uiState.categories.filter { it.type == type },
                    key = { it.id }
                ) { category ->
                    CategoryRow(
                        category = category,
                        usageCount = uiState.categoryUsage[category.id] ?: 0,
                        onEdit = { editingId = category.id },
                        onDelete = { deletingId = category.id }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        CategoryDialog(
            initial = null,
            usedColors = uiState.categories.map { it.colorHex },
            onDismiss = { showAddDialog = false },
            onConfirm = viewModel::saveCategory
        )
    }

    uiState.categories.firstOrNull { it.id == editingId }?.let { category ->
        CategoryDialog(
            initial = category,
            onDismiss = { editingId = null },
            onConfirm = viewModel::saveCategory
        )
    }

    uiState.categories.firstOrNull { it.id == deletingId }?.let { category ->
        DeleteCategoryDialog(
            category = category,
            usageCount = uiState.categoryUsage[category.id] ?: 0,
            targets = uiState.categories.filter { it.type == category.type && it.id != category.id },
            onDismiss = { deletingId = null },
            onConfirm = { moveToId -> viewModel.deleteCategory(category, moveToId) }
        )
    }

    if (showDeleteUnused) {
        val unused = uiState.categories.filter { (uiState.categoryUsage[it.id] ?: 0) == 0 }
        AlertDialog(
            onDismissRequest = { showDeleteUnused = false },
            title = { Text("Nem használt kategóriák") },
            text = {
                Text(
                    if (unused.isEmpty()) {
                        "Minden kategóriához tartozik tétel."
                    } else {
                        "Törlöd ezt a ${unused.size} kategóriát? Egyikhez sem tartozik tétel.\n\n" +
                            unused.joinToString(", ") { it.name }
                    }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = unused.isNotEmpty(),
                    onClick = {
                        viewModel.deleteUnusedCategories()
                        showDeleteUnused = false
                    }
                ) {
                    Text("Törlés")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteUnused = false }) {
                    Text("Mégse")
                }
            }
        )
    }
}

@Composable
private fun CategoryRow(
    category: CategoryEntity,
    usageCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Szerkesztés", onClick = onEdit)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryBadge(category = category)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                val details = listOfNotNull(
                    "$usageCount tétel",
                    category.monthlyLimit?.let { "keret: ${formatCurrency(it)}" }
                )
                Text(
                    text = details.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "${category.name} törlése")
            }
        }
    }
}

@Composable
private fun DeleteCategoryDialog(
    category: CategoryEntity,
    usageCount: Int,
    targets: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirm: (moveToId: Long?) -> Unit
) {
    var targetId by rememberSaveable(category.id) { mutableStateOf<Long?>(null) }
    val target = targets.firstOrNull { it.id == targetId } ?: targets.firstOrNull()
    val needsTarget = usageCount > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Törlöd: ${category.name}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    !needsTarget -> Text("A kategóriához nem tartozik tétel.")
                    target == null -> Text(
                        "$usageCount tétel tartozik hozzá, és nincs másik ilyen típusú kategória. " +
                            "Előbb hozz létre egyet, ahová átkerülhetnek."
                    )
                    else -> {
                        Text("$usageCount tétel tartozik hozzá (az ismétlődőkkel együtt). Ide kerülnek át:")
                        CategoryDropdown(
                            categories = targets,
                            selected = target,
                            onSelect = { targetId = it.id },
                            label = "Új kategória"
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !needsTarget || target != null,
                onClick = {
                    onConfirm(if (needsTarget) target?.id else null)
                    onDismiss()
                }
            ) {
                Text(if (needsTarget) "Áthelyezés és törlés" else "Törlés")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Mégse")
            }
        }
    )
}
