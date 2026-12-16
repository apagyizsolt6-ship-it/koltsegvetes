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
import hu.koltsegvetes.app.ui.category.CategoriesScreen
import hu.koltsegvetes.app.ui.components.AppBottomBar
import hu.koltsegvetes.app.ui.components.Screen
import hu.koltsegvetes.app.ui.home.HomeScreen
import hu.koltsegvetes.app.ui.recurring.RecurringScreen
import hu.koltsegvetes.app.ui.transactions.TransactionsScreen
import hu.koltsegvetes.app.ui.update.UpdateDialog
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import hu.koltsegvetes.app.viewmodel.UpdateViewModel

@Composable
fun BudgetApp(viewModel: BudgetViewModel, updateViewModel: UpdateViewModel) {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    // Lapváltáskor megmarad a görgetés helye
    val stateHolder = rememberSaveableStateHolder()
    val bottomBar: @Composable () -> Unit = {
        AppBottomBar(current = screen, onSelect = { screen = it })
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.processRecurring()
    }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    stateHolder.SaveableStateProvider(screen.name) {
        when (screen) {
            Screen.HOME -> HomeScreen(
                viewModel = viewModel,
                onCheckForUpdate = updateViewModel::checkManually,
                bottomBar = bottomBar
            )
            Screen.TRANSACTIONS -> TransactionsScreen(viewModel = viewModel, bottomBar = bottomBar)
            Screen.RECURRING -> RecurringScreen(viewModel = viewModel, bottomBar = bottomBar)
            Screen.CATEGORIES -> CategoriesScreen(viewModel = viewModel, bottomBar = bottomBar)
        }
    }

    UpdateDialog(viewModel = updateViewModel)
}
