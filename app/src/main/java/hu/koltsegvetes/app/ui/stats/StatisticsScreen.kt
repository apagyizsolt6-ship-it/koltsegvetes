package hu.koltsegvetes.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.components.AppHeader
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.HeaderActions
import hu.koltsegvetes.app.ui.components.ProgressLine
import hu.koltsegvetes.app.ui.components.StatusSnackbarHost
import hu.koltsegvetes.app.ui.components.TransactionTypeSelector
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.util.CategoryShare
import hu.koltsegvetes.app.util.MonthTotal
import hu.koltsegvetes.app.util.Period
import hu.koltsegvetes.app.util.formatCompact
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.formatPercent
import hu.koltsegvetes.app.util.monthNumber
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import kotlin.math.abs

private val shortMonths = listOf(
    "jan.", "febr.", "márc.", "ápr.", "máj.", "jún.",
    "júl.", "aug.", "szept.", "okt.", "nov.", "dec."
)

@Composable
fun StatisticsScreen(
    viewModel: BudgetViewModel,
    headerActions: HeaderActions,
    onOpenCategory: (CategoryEntity) -> Unit,
    bottomBar: @Composable () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var type by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }
    val isExpense = type == TransactionType.EXPENSE
    val total = if (isExpense) uiState.periodExpense else uiState.periodIncome
    val shares = (if (isExpense) uiState.expenseShares else uiState.incomeShares).filter { it.amount > 0 }

    Scaffold(
        snackbarHost = { StatusSnackbarHost(uiState.statusMessage, viewModel) },
        topBar = {
            AppHeader(
                balance = uiState.totalBalance,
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
            item(key = "type") {
                TransactionTypeSelector(
                    selected = type,
                    onSelect = { type = it },
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)
                )
            }
            item(key = "trend") {
                TrendSummary(
                    total = total,
                    isExpense = isExpense,
                    dailyAverage = total / uiState.elapsedDays,
                    months = if (isExpense) uiState.expenseTrend else uiState.incomeTrend,
                    period = uiState.period,
                    onSelect = viewModel::selectPeriod
                )
            }
            if (shares.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "Ebben az időszakban nincs ilyen tétel.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            items(items = shares, key = { it.category.id }) { share ->
                ShareRow(share = share, largest = shares.first().fraction, onClick = { onOpenCategory(share.category) })
            }
        }
    }
}

/** Az időszak összege és az utolsó hat hónap; egy oszlop megérintése arra a hónapra vált. */
@Composable
private fun TrendSummary(
    total: Double,
    isExpense: Boolean,
    dailyAverage: Double,
    months: List<MonthTotal>,
    period: Period,
    onSelect: (Period) -> Unit
) {
    Column(modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 12.dp)) {
        Text(
            text = "${if (isExpense) "Kiadás" else "Bevétel"}: ${formatCurrency(total)}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        val comparison = months.getOrNull(months.size - 2)
            ?.takeIf { period == months.last().month }
            ?.let { compareWithPrevious(total - it.amount) }
        Text(
            text = listOfNotNull(comparison, "Napi átlag: ${formatCurrency(dailyAverage)}").joinToString("\n"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            val highest = months.maxOfOrNull { it.amount } ?: 0.0
            months.forEach { item ->
                MonthBar(
                    item = item,
                    fraction = if (highest > 0) (item.amount / highest).toFloat() else 0f,
                    isSelected = item.month == period,
                    onClick = { onSelect(item.month) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun compareWithPrevious(difference: Double): String = when {
    abs(difference) < 1 -> "Ugyanannyi, mint az előző hónapban"
    difference > 0 -> "${formatCurrency(difference)} több, mint az előző hónapban"
    else -> "${formatCurrency(-difference)} kevesebb, mint az előző hónapban"
}

@Composable
private fun MonthBar(
    item: MonthTotal,
    fraction: Float,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClickLabel = item.month.label(), onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = formatCompact(item.amount),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(2.dp + 88.dp * fraction)
                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isSelected) 1f else 0.4f))
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = shortMonths[monthNumber(item.month)],
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** A csík a legnagyobb kategóriához mér, hogy a kisebbek is összevethetők legyenek. */
@Composable
private fun ShareRow(share: CategoryShare, largest: Float, onClick: () -> Unit) {
    SlotSurface(ColorSlot.INFO_CARD) { background ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .clickable(onClickLabel = "Tételek megnyitása", onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryBadge(category = share.category, size = 34.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row {
                    Text(
                        text = share.category.name,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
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
                        modifier = Modifier.width(46.dp)
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                ProgressLine(
                    fraction = share.fraction / largest,
                    color = Color(share.category.colorHex)
                )
            }
        }
    }
}
