package hu.koltsegvetes.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.koltsegvetes.app.ui.BudgetApp
import hu.koltsegvetes.app.ui.theme.KoltsegvetesTheme
import hu.koltsegvetes.app.ui.theme.LocalSlotColors
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import hu.koltsegvetes.app.viewmodel.ColorsViewModel
import hu.koltsegvetes.app.viewmodel.UpdateViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KoltsegvetesTheme {
                val colorsViewModel: ColorsViewModel = viewModel()
                val colors by colorsViewModel.colors.collectAsStateWithLifecycle()
                CompositionLocalProvider(LocalSlotColors provides colors) {
                    Surface {
                        val budgetViewModel: BudgetViewModel = viewModel()
                        val updateViewModel: UpdateViewModel = viewModel()
                        BudgetApp(budgetViewModel, updateViewModel, colorsViewModel)
                    }
                }
            }
        }
    }
}
