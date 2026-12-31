package hu.koltsegvetes.app.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import hu.koltsegvetes.app.ui.components.AppHeader
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.HeaderActions
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.ui.theme.usesSingleTextColor
import hu.koltsegvetes.app.util.Period
import hu.koltsegvetes.app.util.PeriodType
import hu.koltsegvetes.app.util.TransactionFilter
import hu.koltsegvetes.app.util.TransactionOrder
import hu.koltsegvetes.app.util.balanceOf
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.formatDate
import hu.koltsegvetes.app.util.formatDayNumber
import hu.koltsegvetes.app.util.formatMonth
import hu.koltsegvetes.app.util.formatShortDate
import hu.koltsegvetes.app.util.formatSigned
import hu.koltsegvetes.app.util.formatWeekday
import hu.koltsegvetes.app.util.matchesSearch
import hu.koltsegvetes.app.util.relativeDay
import hu.koltsegvetes.app.viewmodel.BudgetViewModel

@Composable
fun TransactionsScreen(
    viewModel: BudgetViewModel,
    headerActions: HeaderActions,
    searchQuery: String?,
    onSearchChange: (String) -> Unit,
    filter: TransactionFilter,
    onFilterChange: (TransactionFilter) -> Unit,
    onEdit: (TransactionEntity) -> Unit,
    bottomBar: @Composable () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isFilterOpen by rememberSaveable { mutableStateOf(false) }
    // Betöltés közben még nincs kategória, olyankor a szűrő változatlan marad
    val activeFilter =
        if (uiState.categories.isEmpty()) filter else filter.withoutMissing(uiState.categories)
    val found = uiState.transactions.filter {
        activeFilter.matches(it.transaction) && matchesSearch(
            searchQuery.orEmpty(),
            it.transaction.title,
            it.category.name,
            it.transaction.note
        )
    }
    val openFilter = { isFilterOpen = true }

    Scaffold(
        snackbarHost = { StatusSnackbarHost(uiState.statusMessage, viewModel) },
        topBar = {
            AppHeader(
                period = uiState.period,
                onPeriodChange = viewModel::selectPeriod,
                actions = headerActions
            )
        },
        bottomBar = bottomBar
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .daySwipe(uiState.period, viewModel::selectPeriod),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (searchQuery != null) {
                item(key = "search") {
                    Column(
                        modifier = Modifier.padding(start = 16.dp, top = 10.dp, end = 4.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                label = { Text("Név, kategória vagy megjegyzés") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FilterButton(onClick = openFilter)
                        }
                        // Bekapcsolt szűrőnél az összesítés a szűrő sávjában áll
                        if (!activeFilter.isActive) {
                            Text(text = summaryOf(found), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
            if (activeFilter.isActive) {
                item(key = "filter") {
                    FilterStrip(
                        description = activeFilter.describe(uiState.categories),
                        summary = summaryOf(found),
                        onEdit = openFilter,
                        onClear = { onFilterChange(TransactionFilter()) }
                    )
                }
            } else if (searchQuery == null) {
                item(key = "balance") {
                    BalanceStrip(
                        periodType = uiState.period.type,
                        totalBalance = uiState.totalBalance,
                        monthBalance = uiState.monthBalance,
                        periodBalance = uiState.periodBalance,
                        onOpenFilter = openFilter
                    )
                }
            }
            if (found.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = if (searchQuery.isNullOrBlank() && !activeFilter.isActive) {
                            "Ebben az időszakban még nincs tétel. A plusz gombbal vehetsz fel újat."
                        } else {
                            "Nincs találat ebben az időszakban. Próbáld hosszabb időszakkal."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
                    )
                }
            }
            if (activeFilter.order == TransactionOrder.LARGEST) {
                // Összeg szerint nincsenek napi sávok, a dátum a sorokba kerül
                items(
                    items = found.sortedByDescending { it.transaction.amount },
                    key = { it.transaction.id }
                ) { item ->
                    SwipeToDelete(onDelete = { viewModel.deleteTransaction(item.transaction) }) {
                        TransactionRow(item = item, showDate = true, onClick = { onEdit(item.transaction) })
                    }
                }
            } else {
                found.groupBy { formatDate(it.transaction.date) }.forEach { (day, dayItems) ->
                    item(key = "day_$day") {
                        DayHeader(
                            date = dayItems.first().transaction.date,
                            balance = balanceOf(dayItems.map { it.transaction })
                        )
                    }
                    items(items = dayItems, key = { it.transaction.id }) { item ->
                        SwipeToDelete(onDelete = { viewModel.deleteTransaction(item.transaction) }) {
                            TransactionRow(item = item, showDate = false, onClick = { onEdit(item.transaction) })
                        }
                    }
                }
            }
        }
    }

    if (isFilterOpen) {
        FilterSheet(
            filter = activeFilter,
            categories = uiState.categories,
            periodLabel = uiState.period.label(),
            foundCount = found.size,
            onFilterChange = onFilterChange,
            onDismiss = { isFilterOpen = false }
        )
    }
}

/**
 * Nap nézetben a lista üres részén balra húzva a következő, jobbra húzva az előző nap jön.
 * A tételsorok a saját húzásukat elnyelik, így ott nem vált napot.
 */
private fun Modifier.daySwipe(period: Period, onPeriodChange: (Period) -> Unit): Modifier =
    if (period.type != PeriodType.DAY) {
        this
    } else {
        pointerInput(period) {
            var dragged = 0f
            detectHorizontalDragGestures(
                onDragStart = { dragged = 0f },
                onHorizontalDrag = { _, amount -> dragged += amount },
                onDragEnd = {
                    val threshold = 72.dp.toPx()
                    when {
                        dragged < -threshold -> onPeriodChange(period.shifted(1))
                        dragged > threshold -> onPeriodChange(period.shifted(-1))
                    }
                }
            )
        }
    }

/** Jobbra húzva azonnal törli a tételt; a lenti üzenetben visszavonható. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDelete(onDelete: () -> Unit, content: @Composable () -> Unit) {
    val currentOnDelete by rememberUpdatedState(onDelete)
    var isDeleted by remember { mutableStateOf(false) }
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd && !isDeleted) {
                isDeleted = true
                currentOnDelete()
            }
            true
        }
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromEndToStart = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.error)
            )
        }
    ) {
        content()
    }
}

private fun summaryOf(items: List<TransactionWithCategory>): String =
    "${items.size} találat, összesen ${formatSigned(balanceOf(items.map { it.transaction }))}"

@Composable
private fun FilterButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Default.FilterAlt, contentDescription = "Szűrés")
    }
}

/** A bekapcsolt szűrő leírása; koppintásra módosítható, az X kikapcsolja. */
@Composable
private fun FilterStrip(
    description: String,
    summary: String,
    onEdit: () -> Unit,
    onClear: () -> Unit
) {
    SlotSurface(ColorSlot.INFO_CARD) { background ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .clickable(onClickLabel = "Szűrő módosítása", onClick = onEdit)
                .padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.FilterAlt, contentDescription = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(text = summary, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onClear) {
                Icon(Icons.Default.Close, contentDescription = "Szűrő kikapcsolása")
            }
        }
    }
}

/** Bal oldalon a havi, jobb oldalon a kiválasztott időszak egyenlege. */
@Composable
private fun BalanceStrip(
    periodType: PeriodType,
    totalBalance: Double,
    monthBalance: Double,
    periodBalance: Double,
    onOpenFilter: () -> Unit
) {
    SlotSurface(ColorSlot.INFO_CARD) { background ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Havi nézetben a két oldal ugyanazt mutatná, ott az első a teljes egyenleg
            if (periodType == PeriodType.MONTH) {
                BalanceNumber("Teljes egyenleg", totalBalance, Modifier.weight(1f))
            } else {
                BalanceNumber("Havi egyenleg", monthBalance, Modifier.weight(1f))
            }
            BalanceNumber(balanceLabel(periodType), periodBalance, Modifier.weight(1f))
            FilterButton(onClick = onOpenFilter)
        }
    }
}

@Composable
private fun BalanceNumber(label: String, amount: Double, modifier: Modifier) {
    Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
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

private fun balanceLabel(type: PeriodType): String = when (type) {
    PeriodType.DAY -> "Napi egyenleg"
    PeriodType.WEEK -> "Heti egyenleg"
    PeriodType.MONTH -> "Havi egyenleg"
    PeriodType.YEAR -> "Éves egyenleg"
    PeriodType.ALL -> "Teljes egyenleg"
    PeriodType.RANGE -> "Időszak egyenlege"
}

/** Kiemelt napi sáv: a nap száma, neve és egyenlege. */
@Composable
private fun DayHeader(date: Long, balance: Double) {
    SlotSurface(ColorSlot.DAY_HEADER) { background ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatDayNumber(date),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.widthIn(min = 42.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = listOfNotNull(formatWeekday(date), relativeDay(date)).joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(text = formatMonth(date), style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = formatSigned(balance),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TransactionRow(item: TransactionWithCategory, showDate: Boolean, onClick: () -> Unit) {
    val transaction = item.transaction
    val isExpense = transaction.type == TransactionType.EXPENSE
    val incomeColor = if (isSystemInDarkTheme()) Color(0xFF8FD6AE) else Color(0xFF0E6B4A)
    val hasSingleColor = usesSingleTextColor(ColorSlot.ITEM_CARD)

    SlotSurface(ColorSlot.ITEM_CARD) { background ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .clickable(onClickLabel = "Szerkesztés", onClick = onClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(category = item.category, size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = transaction.title, style = MaterialTheme.typography.titleMedium)
                    // Megnevezés nélküli tételnél a cím már a kategória neve
                    val details = listOfNotNull(
                        formatShortDate(transaction.date).takeIf { showDate },
                        item.category.name.takeIf { it != transaction.title },
                        transaction.note?.takeIf { it.isNotBlank() }
                    )
                    if (details.isNotEmpty()) {
                        Text(
                            text = details.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = formatSigned(if (isExpense) -transaction.amount else transaction.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isExpense || hasSingleColor) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        incomeColor
                    }
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
