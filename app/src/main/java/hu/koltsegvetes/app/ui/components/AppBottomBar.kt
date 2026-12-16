package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.ui.theme.readableOn
import hu.koltsegvetes.app.ui.theme.slotColor

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Kategóriák", Icons.Default.PieChart),
    TRANSACTIONS("Tételek", Icons.AutoMirrored.Filled.ReceiptLong),
    BUDGET("Keretek", Icons.Default.Speed),
    STATISTICS("Statisztika", Icons.Default.BarChart)
}

/** Alsó menüsor, középen az új tétel gombjával. */
@Composable
fun AppBottomBar(current: Tab, onSelect: (Tab) -> Unit, onAdd: () -> Unit) {
    SlotSurface(ColorSlot.BOTTOM_BAR) { background ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabButton(Tab.HOME, current, onSelect, Modifier.weight(1f))
                TabButton(Tab.TRANSACTIONS, current, onSelect, Modifier.weight(1f))
                AddButton(onAdd)
                TabButton(Tab.BUDGET, current, onSelect, Modifier.weight(1f))
                TabButton(Tab.STATISTICS, current, onSelect, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TabButton(tab: Tab, current: Tab, onSelect: (Tab) -> Unit, modifier: Modifier) {
    val isSelected = tab == current
    val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) })
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(tab.icon, contentDescription = null, tint = color)
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun AddButton(onClick: () -> Unit) {
    val background = slotColor(ColorSlot.ADD_BUTTON)
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .offset(y = (-12).dp)
            .size(56.dp)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Új tétel",
            tint = readableOn(background),
            modifier = Modifier.size(28.dp)
        )
    }
}
