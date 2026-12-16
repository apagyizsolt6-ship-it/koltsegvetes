package hu.koltsegvetes.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

enum class Screen(val label: String, val icon: ImageVector) {
    HOME("Áttekintés", Icons.Default.PieChart),
    TRANSACTIONS("Tételek", Icons.AutoMirrored.Filled.ReceiptLong),
    RECURRING("Ismétlődő", Icons.Default.Repeat),
    CATEGORIES("Kategóriák", Icons.Default.Category)
}

@Composable
fun AppBottomBar(current: Screen, onSelect: (Screen) -> Unit) {
    NavigationBar {
        Screen.entries.forEach { screen ->
            NavigationBarItem(
                selected = screen == current,
                onClick = { onSelect(screen) },
                icon = { Icon(screen.icon, contentDescription = null) },
                label = { Text(screen.label, maxLines = 1) }
            )
        }
    }
}
