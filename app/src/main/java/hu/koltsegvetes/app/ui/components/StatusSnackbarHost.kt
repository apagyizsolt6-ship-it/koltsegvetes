package hu.koltsegvetes.app.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import hu.koltsegvetes.app.viewmodel.StatusMessage

/** A ViewModel üzeneteit mutatja; törölt tételnél visszavonás gombbal. */
@Composable
fun StatusSnackbarHost(message: StatusMessage?, viewModel: BudgetViewModel) {
    val hostState = remember { SnackbarHostState() }

    LaunchedEffect(message?.id) {
        if (message != null) {
            val undo = message.undoTransaction
            val result = hostState.showSnackbar(
                message = message.text,
                actionLabel = if (undo != null) "Visszavonás" else null,
                duration = if (undo != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (undo != null && result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete(undo)
            }
            viewModel.clearStatusMessage(message.id)
        }
    }

    SnackbarHost(hostState = hostState)
}
