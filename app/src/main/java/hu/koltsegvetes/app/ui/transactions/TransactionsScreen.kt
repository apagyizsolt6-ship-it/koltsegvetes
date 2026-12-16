package hu.koltsegvetes.app.ui.transactions

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.CategoryDialog
import hu.koltsegvetes.app.ui.components.PeriodBar
import hu.koltsegvetes.app.ui.components.QuickAddSheet
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.ui.components.TransactionDialog
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.LocalSlotColors
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.ui.theme.readableOn
import hu.koltsegvetes.app.ui.theme.slotColor
import hu.koltsegvetes.app.util.Period
import hu.koltsegvetes.app.util.PeriodType
import hu.koltsegvetes.app.util.balanceOf
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.formatDate
import hu.koltsegvetes.app.util.formatSigned
import hu.koltsegvetes.app.util.matchesSearch
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    viewModel: BudgetViewModel,
    searchQuery: String?,
    onSearchChange: (String?) -> Unit,
    onOpenRecurring: () -> Unit,
    bottomBar: @Composable () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showQuickAdd by rememberSaveable { mutableStateOf(false) }
    var newInCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var newCategoryType by rememberSaveable { mutableStateOf<TransactionType?>(null) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val found = uiState.transactions.filter {
        matchesSearch(
            searchQuery.orEmpty(),
            it.transaction.title,
            it.category.name,
            it.transaction.note
        )
    }
    val days = found.groupBy { formatDate(it.transaction.date) }

    Scaffold(
        snackbarHost = { StatusSnackbarHost(uiState.statusMessage, viewModel) },
        topBar = {
            TopAppBar(
                title = { Text("Tételek", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenRecurring) {
                        Icon(Icons.Default.Repeat, contentDescription = "Ismétlődő tételek")
                    }
                    IconButton(onClick = { onSearchChange(if (searchQuery == null) "" else null) }) {
                        Icon(
                            imageVector = if (searchQuery == null) Icons.Default.Search else Icons.Default.Close,
                            contentDescription = if (searchQuery == null) "Keresés" else "Keresés bezárása"
                        )
                    }
                }
            )
        },
        bottomBar = bottomBar,
        floatingActionButton = {
            val buttonColor = slotColor(ColorSlot.ADD_BUTTON)
            FloatingActionButton(
                onClick = { showQuickAdd = true },
                containerColor = buttonColor,
                contentColor = readableOn(buttonColor)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Új tétel")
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
            item(key = "period") {
                PeriodBar(period = uiState.period, onPeriodChange = viewModel::selectPeriod)
            }
            if (searchQuery != null) {
                item(key = "search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        label = { Text("Keresés név, kategória vagy megjegyzés szerint") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item(key = "result") {
                    Text(
                        text = "${found.size} találat • ${formatSigned(balanceOf(found.map { it.transaction }))}",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            } else {
                item(key = "balance") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Havi nézetben a két doboz ugyanazt mutatná, ott az első a teljes egyenleg
                        if (uiState.period.type == PeriodType.MONTH) {
                            BalanceCard("Teljes egyenleg", uiState.totalBalance, Modifier.weight(1f))
                        } else {
                            BalanceCard("Havi egyenleg", uiState.monthBalance, Modifier.weight(1f))
                        }
                        BalanceCard(
                            label = balanceLabel(uiState.period.type),
                            amount = uiState.periodBalance,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (days.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = if (searchQuery.isNullOrBlank()) {
                            "Ebben az időszakban még nincsenek rögzített tételek."
                        } else {
                            "Nincs találat ebben az időszakban. Próbáld hosszabb időszakkal."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
            days.forEach { (day, dayItems) ->
                item(key = "day_$day") {
                    DayHeader(
                        date = dayItems.first().transaction.date,
                        balance = balanceOf(dayItems.map { it.transaction })
                    )
                }
                items(items = dayItems, key = { it.transaction.id }) { item ->
                    TransactionItemCard(
                        item = item,
                        onEdit = { editingId = item.transaction.id },
                        onDelete = { viewModel.deleteTransaction(item.transaction) }
                    )
                }
            }
        }
    }

    if (showQuickAdd) {
        QuickAddSheet(
            categories = uiState.categories,
            expenseShares = uiState.expenseShares,
            incomeShares = uiState.incomeShares,
            onCategoryClick = {
                showQuickAdd = false
                newInCategoryId = it.id
            },
            onAddCategory = {
                showQuickAdd = false
                newCategoryType = it
            },
            onDismiss = { showQuickAdd = false }
        )
    }

    uiState.categories.firstOrNull { it.id == newInCategoryId }?.let { category ->
        TransactionDialog(
            initial = null,
            defaultDate = uiState.period.defaultDate(),
            categories = uiState.categories,
            defaultCategory = category,
            onDismiss = { newInCategoryId = null },
            onSave = viewModel::saveTransaction
        )
    }

    newCategoryType?.let { type ->
        CategoryDialog(
            initial = null,
            defaultType = type,
            usedColors = uiState.categories.map { it.colorHex },
            onDismiss = { newCategoryType = null },
            onConfirm = viewModel::saveCategory
        )
    }

    uiState.transactions.firstOrNull { it.transaction.id == editingId }?.let { item ->
        TransactionDialog(
            initial = item.transaction,
            defaultDate = item.transaction.date,
            categories = uiState.categories,
            onDismiss = { editingId = null },
            onSave = viewModel::saveTransaction
        )
    }
}

@Composable
private fun TransactionItemCard(
    item: TransactionWithCategory,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isExpense = item.transaction.type == TransactionType.EXPENSE
    val amountColor = when {
        // Egyedi háttéren a piros vagy a zöld olvashatatlan lehetne; az előjel ott is látszik
        ColorSlot.ITEM_CARD in LocalSlotColors.current -> readableOn(slotColor(ColorSlot.ITEM_CARD))
        isExpense -> Color(0xFFD32F2F)
        else -> Color(0xFF388E3C)
    }
    val prefix = if (isExpense) "-" else "+"

    SlotSurface(ColorSlot.ITEM_CARD) { background ->
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Szerkesztés", onClick = onEdit),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(category = item.category)

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.transaction.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    // Megnevezés nélküli tételnél a cím már a kategória neve
                    if (item.transaction.title != item.category.name) {
                        Text(
                            text = item.category.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
}

/** Kiemelt napi fejléc: dátum, a hét napja és a nap egyenlege. */
@Composable
private fun DayHeader(date: Long, balance: Double) {
    SlotSurface(ColorSlot.DAY_HEADER) { background ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(background)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatDate(date),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = dayName(date),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = formatSigned(balance),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun dayName(date: Long): String {
    val today = Period.of(PeriodType.DAY, System.currentTimeMillis())
    return when (date) {
        in today -> "Ma"
        in today.shifted(-1) -> "Tegnap"
        in today.shifted(1) -> "Holnap"
        else -> SimpleDateFormat("EEEE", Locale("hu", "HU")).format(Date(date))
    }
}

private fun balanceLabel(type: PeriodType): String = when (type) {
    PeriodType.DAY -> "Napi egyenleg"
    PeriodType.WEEK -> "Heti egyenleg"
    PeriodType.MONTH -> "Havi egyenleg"
    PeriodType.YEAR -> "Éves egyenleg"
    PeriodType.ALL -> "Teljes egyenleg"
    PeriodType.RANGE -> "Időszak egyenlege"
}

@Composable
private fun BalanceCard(label: String, amount: Double, modifier: Modifier) {
    SlotSurface(ColorSlot.INFO_CARD) { background ->
        Card(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = background)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatCurrency(amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (amount < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
