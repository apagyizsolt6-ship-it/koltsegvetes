package hu.koltsegvetes.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import hu.koltsegvetes.app.ui.components.AppHeader
import hu.koltsegvetes.app.ui.components.CategoryDonut
import hu.koltsegvetes.app.ui.components.CategoryTileRow
import hu.koltsegvetes.app.ui.components.HeaderActions
import hu.koltsegvetes.app.ui.components.ProgressLine
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.ui.components.TransactionTypeSelector
import hu.koltsegvetes.app.ui.components.categoryTiles
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.util.CategoryShare
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.formatPercent
import hu.koltsegvetes.app.viewmodel.BudgetViewModel

@Composable
fun HomeScreen(
    viewModel: BudgetViewModel,
    headerActions: HeaderActions,
    onNewInCategory: (CategoryEntity) -> Unit,
    onAddCategory: (TransactionType) -> Unit,
    bottomBar: @Composable () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var shownType by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    val isExpense = shownType == TransactionType.EXPENSE
    val shares = if (isExpense) uiState.expenseShares else uiState.incomeShares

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
                .padding(paddingValues),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "summary") {
                PeriodSummary(
                    shares = shares,
                    isExpense = isExpense,
                    income = uiState.periodIncome,
                    expense = uiState.periodExpense,
                    totalBalance = uiState.totalBalance
                )
            }
            item(key = "type") {
                TransactionTypeSelector(
                    selected = shownType,
                    onSelect = { shownType = it },
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 6.dp)
                )
            }
            items(items = categoryTiles(uiState.categories, shares)) { row ->
                Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                    CategoryTileRow(
                        tiles = row,
                        showAmounts = true,
                        onCategoryClick = onNewInCategory,
                        onAddClick = { onAddCategory(shownType) }
                    )
                }
            }
        }
    }
}

/** Kördiagram, mellette a bevétel, a maradék és az elköltött arány. */
@Composable
private fun PeriodSummary(
    shares: List<CategoryShare>,
    isExpense: Boolean,
    income: Double,
    expense: Double,
    totalBalance: Double
) {
    SlotSurface(ColorSlot.INFO_CARD) { background ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryDonut(
                shares = shares,
                total = if (isExpense) expense else income,
                label = if (isExpense) "Kiadás" else "Bevétel"
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (isExpense) {
                    SummaryNumber("Bevétel", income)
                } else {
                    SummaryNumber("Kiadás", expense)
                }
                SummaryNumber(if (income >= expense) "Maradt" else "Hiány", income - expense)
                SummaryNumber("Teljes egyenleg", totalBalance)
                if (income > 0) {
                    val spent = (expense / income).toFloat()
                    Column {
                        Text(
                            text = "A bevételből elment: ${formatPercent(spent)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        ProgressLine(
                            fraction = spent,
                            color = if (spent > 1f) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryNumber(label: String, amount: Double) {
    Column {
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
