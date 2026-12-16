package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.ui.theme.ThemeColors
import hu.koltsegvetes.app.ui.theme.readableOn
import hu.koltsegvetes.app.ui.theme.slotColor
import hu.koltsegvetes.app.util.Period

/** A fejléc keresője és menüje; minden lapon ugyanaz. */
class HeaderActions(
    val isSearching: Boolean,
    val onSearch: () -> Unit,
    val onOpenCategories: () -> Unit,
    val onOpenRecurring: () -> Unit,
    val onOpenColors: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onExport: () -> Unit,
    val onImport: () -> Unit,
    val onCheckForUpdate: () -> Unit
)

/**
 * A négy fő lap közös fejléce: az időszak hossza, kereső, menü és léptető. Ahol az időszak
 * hossza kötött, ott a gombok helyén a [title] áll.
 */
@Composable
fun AppHeader(
    period: Period,
    onPeriodChange: (Period) -> Unit,
    actions: HeaderActions,
    title: String? = null
) {
    var picker by rememberSaveable { mutableStateOf<PeriodPicker?>(null) }

    SlotSurface(ColorSlot.HEADER) { background ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .statusBarsPadding()
                .padding(start = 8.dp, top = 6.dp, end = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (title == null) {
                    PeriodChips(
                        period = period,
                        onPeriodChange = onPeriodChange,
                        onOpenCalendar = { picker = PeriodPicker.DAY },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    )
                }
                IconButton(onClick = actions.onSearch) {
                    Icon(
                        imageVector = if (actions.isSearching) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = if (actions.isSearching) "Keresés bezárása" else "Keresés"
                    )
                }
                HeaderMenuButton(actions)
            }
            PeriodStepper(
                period = period,
                onPeriodChange = onPeriodChange,
                onOpenPicker = { picker = PeriodPicker.MENU }
            )
        }
    }

    // A SlotSurface-en kívül, hogy az ablakok a saját színeiket kapják
    PeriodPickers(
        picker = picker,
        period = period,
        onPickerChange = { picker = it },
        onPeriodChange = onPeriodChange
    )
}

@Composable
private fun HeaderMenuButton(actions: HeaderActions) {
    var isOpen by remember { mutableStateOf(false) }

    @Composable
    fun item(label: String, icon: ImageVector, onClick: () -> Unit) {
        DropdownMenuItem(
            text = { Text(label) },
            leadingIcon = { Icon(icon, contentDescription = null) },
            onClick = {
                isOpen = false
                onClick()
            }
        )
    }

    Box {
        IconButton(onClick = { isOpen = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "További műveletek")
        }
        // A fejlécben a feliratok fehérek, a menünek viszont a téma saját színei kellenek
        ThemeColors {
            DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
                item("Kategóriák szerkesztése", Icons.Default.Category, actions.onOpenCategories)
                item("Ismétlődő tételek", Icons.Default.Repeat, actions.onOpenRecurring)
                item("Színek és témák", Icons.Default.Palette, actions.onOpenColors)
                item("Zár és automatikus mentés", Icons.Default.Settings, actions.onOpenSettings)
                item("Mentés CSV-be", Icons.Default.FileUpload, actions.onExport)
                item("Betöltés CSV-ből", Icons.Default.FileDownload, actions.onImport)
                item("Frissítés keresése", Icons.Default.SystemUpdate, actions.onCheckForUpdate)
            }
        }
    }
}

/** A menüből nyíló képernyők fejléce vissza gombbal. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailTopBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    val background = slotColor(ColorSlot.HEADER)
    val content = readableOn(background)
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Vissza")
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = background,
            scrolledContainerColor = background,
            navigationIconContentColor = content,
            titleContentColor = content,
            actionIconContentColor = content
        )
    )
}
