package hu.koltsegvetes.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.koltsegvetes.app.ui.BudgetApp
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.KoltsegvetesTheme
import hu.koltsegvetes.app.ui.theme.LocalSlotColors
import hu.koltsegvetes.app.ui.theme.readableOn
import hu.koltsegvetes.app.ui.theme.slotColor
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import hu.koltsegvetes.app.viewmodel.ColorsViewModel
import hu.koltsegvetes.app.viewmodel.UpdateViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colorsViewModel: ColorsViewModel = viewModel()
            val theme by colorsViewModel.theme.collectAsStateWithLifecycle()
            val colors by colorsViewModel.colors.collectAsStateWithLifecycle()

            KoltsegvetesTheme(theme) {
                CompositionLocalProvider(LocalSlotColors provides colors) {
                    // A fejléc a rendszer állapotsora alá is benyúlik, az óra ahhoz igazodik
                    val needsDarkIcons = readableOn(slotColor(ColorSlot.HEADER)) != Color.White
                    SideEffect {
                        WindowCompat.getInsetsController(window, window.decorView)
                            .isAppearanceLightStatusBars = needsDarkIcons
                    }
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
