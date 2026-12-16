package hu.koltsegvetes.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.koltsegvetes.app.ui.BudgetApp
import hu.koltsegvetes.app.ui.theme.KoltsegvetesTheme
import hu.koltsegvetes.app.viewmodel.BudgetViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KoltsegvetesTheme {
                Surface {
                    val budgetViewModel: BudgetViewModel = viewModel()
                    BudgetApp(viewModel = budgetViewModel)
                }
            }
        }
    }
}
