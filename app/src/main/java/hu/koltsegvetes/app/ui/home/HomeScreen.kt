package hu.koltsegvetes.app.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.CategoryDialog
import hu.koltsegvetes.app.ui.components.CategoryDonut
import hu.koltsegvetes.app.ui.components.MonthSelectorCard
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.ui.components.TransactionDialog
import hu.koltsegvetes.app.ui.components.TransactionTypeSelector
import hu.koltsegvetes.app.util.CategoryShare
import hu.koltsegvetes.app.util.DateUtils
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.formatPercent
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: BudgetViewModel,
    onCheckForUpdate: () -> Unit,
    bottomBar: @Composable () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showAddCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var shownType by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    // A listában megérintett kategória, amelyhez új tétel készül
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
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "További műveletek")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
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
        bottomBar = bottomBar,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Új tétel")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            // Alul hely marad, hogy a lebegő gomb ne takarja az utolsó tételt
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MonthSelectorCard(
                    monthLabel = uiState.monthLabel,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onCurrentMonthClick = viewModel::jumpToCurrentMonth
                )
            }

            item {
                BalanceSummaryCard(
                    balance = uiState.totalBalance,
                    monthlyIncome = uiState.monthlyIncome,
                    monthlyExpense = uiState.monthlyExpense
                )
            }

            item {
                TransactionTypeSelector(selected = shownType, onSelect = { shownType = it })
            }

            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CategoryDonut(
                        shares = shares,
                        total = if (isExpense) uiState.monthlyExpense else uiState.monthlyIncome,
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

            items(items = shares, key = { it.category.id }) { share ->
                CategoryShareRow(
                    share = share,
                    onClick = { quickAddCategoryId = share.category.id }
                )
            }

            item {
                TextButton(
                    onClick = { showAddCategoryDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Új kategória")
                }
            }
        }
    }

    if (showAddDialog) {
        TransactionDialog(
            initial = null,
            defaultDate = DateUtils.defaultDateFor(uiState.selectedYear, uiState.selectedMonth),
            categories = uiState.categories,
            onDismiss = { showAddDialog = false },
            onSave = viewModel::saveTransaction
        )
    }

    uiState.categories.firstOrNull { it.id == quickAddCategoryId }?.let { category ->
        TransactionDialog(
            initial = null,
            defaultDate = DateUtils.defaultDateFor(uiState.selectedYear, uiState.selectedMonth),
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
private fun CategoryShareRow(share: CategoryShare, onClick: () -> Unit) {
    val category = share.category
    val limit = category.monthlyLimit

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "Új tétel: ${category.name}", onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(category = category)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatCurrency(share.amount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatPercent(share.fraction),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(48.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(share.fraction.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(category.colorHex))
                )
            }
            if (limit != null) {
                val usedPercent = formatPercent((share.amount / limit).toFloat())
                Text(
                    text = if (share.isOverLimit) {
                        "Keret túllépve: ${formatCurrency(limit)} ($usedPercent)"
                    } else {
                        "Keret: ${formatCurrency(limit)} ($usedPercent)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (share.isOverLimit) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun BalanceSummaryCard(balance: Double, monthlyIncome: Double, monthlyExpense: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Összesített egyenleg",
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
                        tint = Color(0xFF2E7D32),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("Havi bevétel", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = formatCurrency(monthlyIncome),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = Color(0xFFC62828),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("Havi kiadás", style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = formatCurrency(monthlyExpense),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
