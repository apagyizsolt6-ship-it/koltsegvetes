package hu.koltsegvetes.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import hu.koltsegvetes.app.ui.category.CategoriesScreen
import hu.koltsegvetes.app.ui.home.HomeScreen
import hu.koltsegvetes.app.ui.recurring.RecurringScreen
import hu.koltsegvetes.app.ui.update.UpdateDialog
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import hu.koltsegvetes.app.viewmodel.UpdateViewModel

private enum class Screen { HOME, CATEGORIES, RECURRING }

@Composable
fun BudgetApp(viewModel: BudgetViewModel, updateViewModel: UpdateViewModel) {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.processRecurring()
    }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    when (screen) {
        Screen.HOME -> HomeScreen(
            viewModel = viewModel,
            onOpenCategories = { screen = Screen.CATEGORIES },
            onOpenRecurring = { screen = Screen.RECURRING },
            onCheckForUpdate = updateViewModel::checkManually
        )
        Screen.CATEGORIES -> CategoriesScreen(
            viewModel = viewModel,
            onBack = { screen = Screen.HOME }
        )
        Screen.RECURRING -> RecurringScreen(
            viewModel = viewModel,
            onBack = { screen = Screen.HOME }
        )
    }

    UpdateDialog(viewModel = updateViewModel)
}
