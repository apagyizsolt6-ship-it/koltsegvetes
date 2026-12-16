package hu.koltsegvetes.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import hu.koltsegvetes.app.ui.budget.BudgetScreen
import hu.koltsegvetes.app.ui.category.CategoriesScreen
import hu.koltsegvetes.app.ui.colors.ColorsScreen
import hu.koltsegvetes.app.ui.components.AppBottomBar
import hu.koltsegvetes.app.ui.components.Tab
import hu.koltsegvetes.app.ui.home.HomeScreen
import hu.koltsegvetes.app.ui.recurring.RecurringScreen
import hu.koltsegvetes.app.ui.stats.StatisticsScreen
import hu.koltsegvetes.app.ui.transactions.TransactionsScreen
import hu.koltsegvetes.app.ui.update.UpdateDialog
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import hu.koltsegvetes.app.viewmodel.ColorsViewModel
import hu.koltsegvetes.app.viewmodel.UpdateViewModel

/** A lapok fölött megnyíló, vissza gombbal bezárható képernyők. */
private enum class Detail { CATEGORIES, RECURRING, COLORS }

@Composable
fun BudgetApp(
    viewModel: BudgetViewModel,
    updateViewModel: UpdateViewModel,
    colorsViewModel: ColorsViewModel
) {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var detail by rememberSaveable { mutableStateOf<Detail?>(null) }
    // Null: a keresőmező zárva van
    var searchQuery by rememberSaveable { mutableStateOf<String?>(null) }
    // Lapváltáskor megmarad a görgetés helye
    val stateHolder = rememberSaveableStateHolder()
    val bottomBar: @Composable () -> Unit = {
        AppBottomBar(current = tab, onSelect = { tab = it })
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.processRecurring()
    }

    BackHandler(enabled = detail != null || tab != Tab.HOME) {
        when {
            detail != null -> detail = null
            tab == Tab.TRANSACTIONS && searchQuery != null -> searchQuery = null
            else -> tab = Tab.HOME
        }
    }

    stateHolder.SaveableStateProvider(detail?.name ?: tab.name) {
        when (detail) {
            Detail.CATEGORIES -> CategoriesScreen(viewModel = viewModel, onBack = { detail = null })
            Detail.RECURRING -> RecurringScreen(viewModel = viewModel, onBack = { detail = null })
            Detail.COLORS -> ColorsScreen(viewModel = colorsViewModel, onBack = { detail = null })
            null -> when (tab) {
                Tab.HOME -> HomeScreen(
                    viewModel = viewModel,
                    onOpenCategories = { detail = Detail.CATEGORIES },
                    onOpenRecurring = { detail = Detail.RECURRING },
                    onOpenColors = { detail = Detail.COLORS },
                    onCheckForUpdate = updateViewModel::checkManually,
                    bottomBar = bottomBar
                )
                Tab.TRANSACTIONS -> TransactionsScreen(
                    viewModel = viewModel,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    onOpenRecurring = { detail = Detail.RECURRING },
                    bottomBar = bottomBar
                )
                Tab.BUDGET -> BudgetScreen(viewModel = viewModel, bottomBar = bottomBar)
                Tab.STATISTICS -> StatisticsScreen(
                    viewModel = viewModel,
                    onOpenCategory = { category ->
                        searchQuery = category.name
                        tab = Tab.TRANSACTIONS
                    },
                    bottomBar = bottomBar
                )
            }
        }
    }

    UpdateDialog(viewModel = updateViewModel)
}
