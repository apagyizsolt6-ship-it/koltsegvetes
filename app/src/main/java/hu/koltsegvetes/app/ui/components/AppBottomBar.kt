package hu.koltsegvetes.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Kategóriák", Icons.Default.PieChart),
    TRANSACTIONS("Tételek", Icons.AutoMirrored.Filled.ReceiptLong),
    BUDGET("Keretek", Icons.Default.Speed),
    STATISTICS("Statisztika", Icons.Default.BarChart)
}

@Composable
fun AppBottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    SlotSurface(ColorSlot.BOTTOM_BAR) { background ->
        NavigationBar(containerColor = background) {
            Tab.entries.forEach { tab ->
                NavigationBarItem(
                    selected = tab == current,
                    onClick = { onSelect(tab) },
                    icon = { Icon(tab.icon, contentDescription = null) },
                    label = { Text(tab.label, maxLines = 1) }
                )
            }
        }
    }
}
