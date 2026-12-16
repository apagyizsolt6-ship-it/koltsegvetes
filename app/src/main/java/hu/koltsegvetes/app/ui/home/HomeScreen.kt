package hu.koltsegvetes.app.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.components.CategoryDialog
import hu.koltsegvetes.app.ui.components.CategoryDonut
import hu.koltsegvetes.app.ui.components.CategoryTileRow
import hu.koltsegvetes.app.ui.components.PeriodBar
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.ui.components.TransactionDialog
import hu.koltsegvetes.app.ui.components.TransactionTypeSelector
import hu.koltsegvetes.app.ui.components.categoryTiles
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.LocalSlotColors
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: BudgetViewModel,
    onOpenCategories: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenColors: () -> Unit,
    onCheckForUpdate: () -> Unit,
    bottomBar: @Composable () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var shownType by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    // A megérintett kategória, amelyhez új tétel készül
    var quickAddCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }

    val isExpense = shownType == TransactionType.EXPENSE
    val shares = if (isExpense) uiState.expenseShares else uiState.incomeShares

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsv(uri)
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCsv(uri)
        }
    }

    Scaffold(
        snackbarHost = { StatusSnackbarHost(uiState.statusMessage, viewModel) },
        topBar = {
            TopAppBar(
                title = { Text("Otthoni Költségvetés", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenCategories) {
                        Icon(Icons.Default.Edit, contentDescription = "Kategóriák szerkesztése")
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "További műveletek")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Ismétlődő tételek") },
                                leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onOpenRecurring()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Színek") },
                                leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onOpenColors()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Mentés CSV-be") },
                                leadingIcon = {
                                    Icon(Icons.Default.FileUpload, contentDescription = null)
                                },
                                onClick = {
                                    showMenu = false
                                    val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
                                    exportCsvLauncher.launch("koltsegvetes_$dateStamp.csv")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Betöltés CSV-ből") },
                                leadingIcon = {
                                    Icon(Icons.Default.FileDownload, contentDescription = null)
                                },
                                onClick = {
                                    showMenu = false
                                    importCsvLauncher.launch(
                                        arrayOf(
                                            "text/csv",
                                            "text/comma-separated-values",
                                            "text/plain",
                                            "application/vnd.ms-excel",
                                            "application/octet-stream"
                                        )
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Frissítés keresése") },
                                leadingIcon = {
                                    Icon(Icons.Default.SystemUpdate, contentDescription = null)
                                },
                                onClick = {
                                    showMenu = false
                                    onCheckForUpdate()
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = bottomBar
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PeriodBar(period = uiState.period, onPeriodChange = viewModel::selectPeriod)
            }

            item {
                BalanceSummaryCard(
                    balance = uiState.totalBalance,
                    income = uiState.periodIncome,
                    expense = uiState.periodExpense
                )
            }

            item {
                TransactionTypeSelector(selected = shownType, onSelect = { shownType = it })
            }

            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CategoryDonut(
                        shares = shares,
                        total = if (isExpense) uiState.periodExpense else uiState.periodIncome,
                        label = if (isExpense) "Kiadás" else "Bevétel"
                    )
                }
            }

            item {
                Text(
                    text = "Koppints egy kategóriára, ha új tételt vennél fel hozzá.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(items = categoryTiles(uiState.categories, shares)) { row ->
                CategoryTileRow(
                    tiles = row,
                    onCategoryClick = { quickAddCategoryId = it.id },
                    onAddClick = { showAddCategoryDialog = true }
                )
            }
        }
    }

    uiState.categories.firstOrNull { it.id == quickAddCategoryId }?.let { category ->
        TransactionDialog(
            initial = null,
            defaultDate = uiState.period.defaultDate(),
            categories = uiState.categories,
            defaultCategory = category,
            onDismiss = { quickAddCategoryId = null },
            onSave = viewModel::saveTransaction
        )
    }

    if (showAddCategoryDialog) {
        CategoryDialog(
            initial = null,
            defaultType = shownType,
            usedColors = uiState.categories.map { it.colorHex },
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = viewModel::saveCategory
        )
    }
}

@Composable
private fun BalanceSummaryCard(balance: Double, income: Double, expense: Double) {
    val isCustom = ColorSlot.BALANCE_CARD in LocalSlotColors.current
    SlotSurface(ColorSlot.BALANCE_CARD) { background ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = background)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Teljes egyenleg",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Text(
                    text = formatCurrency(balance),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = null,
                            tint = if (isCustom) LocalContentColor.current else Color(0xFF2E7D32),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("Bevétel", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = formatCurrency(income),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = if (isCustom) LocalContentColor.current else Color(0xFFC62828),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("Kiadás", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = formatCurrency(expense),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
