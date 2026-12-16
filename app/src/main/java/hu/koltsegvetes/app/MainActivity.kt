package hu.koltsegvetes.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.koltsegvetes.app.ui.home.HomeScreen
import hu.koltsegvetes.app.viewmodel.BudgetViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface {
                    val budgetViewModel: BudgetViewModel = viewModel()
                    HomeScreen(viewModel = budgetViewModel)
                }
            }
        }
    }
}
