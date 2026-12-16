package hu.koltsegvetes.app.ui.stats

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.CategoryDonut
import hu.koltsegvetes.app.ui.components.PeriodBar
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

private val shortMonths = listOf(
    "jan.", "febr.", "márc.", "ápr.", "máj.", "jún.",
    "júl.", "aug.", "szept.", "okt.", "nov.", "dec."
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: BudgetViewModel,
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
        topBar = { TopAppBar(title = { Text("Statisztika", fontWeight = FontWeight.Bold) }) },
        bottomBar = bottomBar
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "period") {
                PeriodBar(period = uiState.period, onPeriodChange = viewModel::selectPeriod)
            }
            item(key = "type") {
                TransactionTypeSelector(selected = type, onSelect = { type = it })
            }
            item(key = "numbers") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberCard("Összesen", total, Modifier.weight(1f))
                    NumberCard("Napi átlag", total / uiState.elapsedDays, Modifier.weight(1f))
                }
            }
            item(key = "trend") {
                TrendCard(
                    title = if (isExpense) "Kiadás havonta" else "Bevétel havonta",
                    months = if (isExpense) uiState.expenseTrend else uiState.incomeTrend,
                    selected = uiState.period,
                    onSelect = viewModel::selectPeriod
                )
            }
            item(key = "donut") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CategoryDonut(
                        shares = shares,
                        total = total,
                        label = if (isExpense) "Kiadás" else "Bevétel"
                    )
                }
            }
            if (shares.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "Ebben az időszakban nincs ilyen tétel.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(items = shares, key = { it.category.id }) { share ->
                ShareRow(share = share, onClick = { onOpenCategory(share.category) })
            }
        }
    }
}

@Composable
private fun NumberCard(label: String, amount: Double, modifier: Modifier) {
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
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Hat hónap oszlopai; egy oszlop megérintése arra a hónapra vált. */
@Composable
private fun TrendCard(
    title: String,
    months: List<MonthTotal>,
    selected: Period,
    onSelect: (Period) -> Unit
) {
    val highest = months.maxOfOrNull { it.amount } ?: 0.0
    SlotSurface(ColorSlot.INFO_CARD) { background ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = background)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    months.forEach { item ->
                        val isSelected = item.month == selected
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClickLabel = item.month.label()) { onSelect(item.month) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = formatCompact(item.amount),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val fraction = if (highest > 0) (item.amount / highest).toFloat() else 0f
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(2.dp + 98.dp * fraction)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (isSelected) 1f else 0.45f)
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = shortMonths[monthNumber(item.month)],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareRow(share: CategoryShare, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "Tételek megnyitása", onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(category = share.category)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row {
                Text(
                    text = share.category.name,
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
            ProgressLine(fraction = share.fraction, color = Color(share.category.colorHex))
        }
    }
}
