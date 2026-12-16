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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import hu.koltsegvetes.app.ui.components.CategoryDialog
import hu.koltsegvetes.app.ui.components.EditCategoryLimitDialog
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.ui.components.TransactionDialog
import hu.koltsegvetes.app.util.DateUtils
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.formatDate
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import hu.koltsegvetes.app.viewmodel.CategoryBudgetProgress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: BudgetViewModel,
    onOpenCategories: () -> Unit,
    onOpenRecurring: () -> Unit,
    onCheckForUpdate: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showAddCategoryDialog by rememberSaveable { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var editingLimitId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingTransactionId by rememberSaveable { mutableStateOf<Long?>(null) }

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
                    IconButton(onClick = onOpenRecurring) {
                        Icon(Icons.Default.Repeat, contentDescription = "Ismétlődő tételek")
                    }
                    IconButton(onClick = onOpenCategories) {
                        Icon(Icons.Default.Category, contentDescription = "Kategóriák")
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Havi kategóriakeretek (${uiState.monthLabel})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showAddCategoryDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kategória")
                    }
                }
            }

            items(
                items = uiState.categoryBudgets,
                // A két lista közös LazyColumnban van, ezért az azonosítók előtagot kapnak
                key = { "category_${it.category.id}" }
            ) { budgetItem ->
                CategoryBudgetCard(
                    budgetItem = budgetItem,
                    onEditClick = { editingLimitId = budgetItem.category.id }
                )
            }

            item {
                Text(
                    text = "Hónap tételei (${uiState.monthLabel})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (uiState.transactions.isEmpty()) {
                item {
                    Text(
                        text = "Ebben a hónapban még nincsenek rögzített tételek.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(
                    items = uiState.transactions,
                    key = { "transaction_${it.transaction.id}" }
                ) { item ->
                    TransactionItemCard(
                        item = item,
                        onEdit = { editingTransactionId = item.transaction.id },
                        onDelete = { viewModel.deleteTransaction(item.transaction) }
                    )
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

    uiState.transactions
        .firstOrNull { it.transaction.id == editingTransactionId }
        ?.let { item ->
            TransactionDialog(
                initial = item.transaction,
                defaultDate = item.transaction.date,
                categories = uiState.categories,
                onDismiss = { editingTransactionId = null },
                onSave = viewModel::saveTransaction
            )
        }

    if (showAddCategoryDialog) {
        CategoryDialog(
            initial = null,
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = viewModel::addCustomCategory
        )
    }

    uiState.categories.firstOrNull { it.id == editingLimitId }?.let { category ->
        EditCategoryLimitDialog(
            category = category,
            onDismiss = { editingLimitId = null },
            onSaveLimit = { viewModel.updateCategoryLimit(category.id, it) }
        )
    }
}

@Composable
fun MonthSelectorCard(
    monthLabel: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onCurrentMonthClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Előző hónap"
                )
            }

            Text(
                text = monthLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onCurrentMonthClick)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )

            IconButton(onClick = onNextMonth) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Következő hónap"
                )
            }
        }
    }
}

@Composable
fun CategoryBudgetCard(
    budgetItem: CategoryBudgetProgress,
    onEditClick: () -> Unit
) {
    val hasLimit = budgetItem.monthlyLimit != null && budgetItem.monthlyLimit > 0.0
    val barColor = when {
        !hasLimit -> Color(budgetItem.category.colorHex)
        budgetItem.isOverLimit -> Color(0xFFD32F2F)
        budgetItem.progressFraction >= 0.8f -> Color(0xFFF57C00)
        else -> Color(0xFF2E7D32)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color(budgetItem.category.colorHex))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = budgetItem.category.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                val statusText = if (hasLimit) {
                    "${formatCurrency(budgetItem.spentThisMonth)} / ${formatCurrency(budgetItem.monthlyLimit!!)}"
                } else {
                    "${formatCurrency(budgetItem.spentThisMonth)} (nincs keret)"
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (budgetItem.isOverLimit) FontWeight.Bold else FontWeight.Normal,
                    color = if (budgetItem.isOverLimit) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant
                )

                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Keret szerkesztése",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (hasLimit) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { budgetItem.progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = barColor,
                    trackColor = barColor.copy(alpha = 0.18f)
                )
                val percent = (budgetItem.progressFraction * 100).toInt()
                Text(
                    text = if (budgetItem.isOverLimit) {
                        "Keret túllépve ($percent%)"
                    } else {
                        "Felhasznált keret: $percent%"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (budgetItem.isOverLimit) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun BalanceSummaryCard(balance: Double, monthlyIncome: Double, monthlyExpense: Double) {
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

@Composable
fun TransactionItemCard(
    item: TransactionWithCategory,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isExpense = item.transaction.type == TransactionType.EXPENSE
    val amountColor = if (isExpense) Color(0xFFD32F2F) else Color(0xFF388E3C)
    val prefix = if (isExpense) "-" else "+"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Szerkesztés", onClick = onEdit),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(item.category.colorHex).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(item.category.colorHex))
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.transaction.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${item.category.name} • ${formatDate(item.transaction.date)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!item.transaction.note.isNullOrBlank()) {
                    Text(
                        text = item.transaction.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "$prefix${formatCurrency(item.transaction.amount)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "${item.transaction.title} törlése",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
