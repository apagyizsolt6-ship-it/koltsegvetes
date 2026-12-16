package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.slotColor
import hu.koltsegvetes.app.util.DateUtils
import hu.koltsegvetes.app.util.Period
import hu.koltsegvetes.app.util.PeriodType

/** Melyik időszakválasztó ablak van nyitva. */
enum class PeriodPicker { MENU, DAY, RANGE }

private val chipTypes = listOf(
    PeriodType.DAY to "Nap",
    PeriodType.WEEK to "Hét",
    PeriodType.MONTH to "Hó",
    PeriodType.YEAR to "Év"
)

/** Az időszak hossza egy koppintással; a naptár a többi lehetőséget nyitja meg. */
@Composable
fun PeriodChips(
    period: Period,
    onPeriodChange: (Period) -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(start = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PeriodChip(
            isSelected = chipTypes.none { (type, _) -> type == period.type },
            onClick = onOpenPicker,
            modifier = Modifier.weight(1f)
        ) { color ->
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = "Naptár és egyedi időszak",
                tint = color,
                modifier = Modifier.size(20.dp)
            )
        }
        chipTypes.forEach { (type, label) ->
            val isSelected = type == period.type
            PeriodChip(
                isSelected = isSelected,
                onClick = { onPeriodChange(period.switchedTo(type)) },
                modifier = Modifier.weight(1f)
            ) { color ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = color,
                    maxLines = 1
                )
            }
        }
    }
}

/** A kiválasztott gomb kitöltött, a többi csak keretet kap; a színek a fejléchez igazodnak. */
@Composable
private fun PeriodChip(
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    content: @Composable (color: Color) -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val foreground = LocalContentColor.current
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(if (isSelected) foreground else Color.Transparent)
            .border(1.dp, foreground.copy(alpha = if (isSelected) 1f else 0.55f), shape)
            .selectable(selected = isSelected, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content(if (isSelected) slotColor(ColorSlot.HEADER) else foreground)
    }
}

/** Léptethető időszak; a felirat megérintése megnyitja a választót. */
@Composable
fun PeriodStepper(period: Period, onPeriodChange: (Period) -> Unit, onOpenPicker: () -> Unit) {
    val canStep = period.type != PeriodType.ALL

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onPeriodChange(period.shifted(-1)) }, enabled = canStep) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Előző időszak")
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClickLabel = "Időszak választása", onClick = onOpenPicker)
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = period.label(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        IconButton(onClick = { onPeriodChange(period.shifted(1)) }, enabled = canStep) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Következő időszak")
        }
    }
}

@Composable
fun PeriodPickers(
    picker: PeriodPicker?,
    period: Period,
    onPickerChange: (PeriodPicker?) -> Unit,
    onPeriodChange: (Period) -> Unit
) {
    val close = { onPickerChange(null) }
    val select: (Period) -> Unit = {
        onPeriodChange(it)
        close()
    }
    when (picker) {
        PeriodPicker.MENU -> PeriodSheet(
            current = period,
            onSelect = select,
            onPickDay = { onPickerChange(PeriodPicker.DAY) },
            onPickRange = { onPickerChange(PeriodPicker.RANGE) },
            onDismiss = close
        )
        PeriodPicker.DAY -> DayPicker(period, onSelect = select, onDismiss = close)
        PeriodPicker.RANGE -> RangePicker(period, onSelect = select, onDismiss = close)
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodSheet(
    current: Period,
    onSelect: (Period) -> Unit,
    onPickDay: () -> Unit,
    onPickRange: () -> Unit,
    onDismiss: () -> Unit
) {
    val now = System.currentTimeMillis()
    val presets = listOf(
        Triple("Ez a hónap", Icons.Default.CalendarMonth, Period.of(PeriodType.MONTH, now)),
        Triple("Ez a hét", Icons.Default.ViewWeek, Period.of(PeriodType.WEEK, now)),
        Triple("Ma", Icons.Default.Today, Period.of(PeriodType.DAY, now)),
        Triple("Ez az év", Icons.Default.CalendarToday, Period.of(PeriodType.YEAR, now)),
        Triple("Mindig", Icons.Default.AllInclusive, Period.of(PeriodType.ALL, now))
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = "Időszak",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
            )
            presets.forEach { (label, icon, period) ->
                PeriodOption(
                    label = label,
                    detail = period.label().takeIf { it != label },
                    icon = icon,
                    isSelected = period == current,
                    onClick = { onSelect(period) }
                )
            }
            PeriodOption("Egy nap kiválasztása…", null, Icons.Default.Event, false, onPickDay)
            PeriodOption(
                label = "Egyedi időszak…",
                detail = current.label().takeIf { current.type == PeriodType.RANGE },
                icon = Icons.Default.DateRange,
                isSelected = current.type == PeriodType.RANGE,
                onClick = onPickRange
            )
        }
    }
}

@Composable
private fun PeriodOption(
    label: String,
    detail: String?,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (isSelected) Icon(Icons.Default.Check, contentDescription = "Kiválasztva")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayPicker(current: Period, onSelect: (Period) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.localDateToUtcMidnight(current.defaultDate())
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,
                onClick = {
                    state.selectedDateMillis?.let { onSelect(Period.of(PeriodType.DAY, it.toLocalDate())) }
                }
            ) {
                Text("Kiválasztás")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Mégse") } }
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangePicker(current: Period, onSelect: (Period) -> Unit, onDismiss: () -> Unit) {
    val hasBounds = current.type != PeriodType.ALL
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis =
            if (hasBounds) DateUtils.localDateToUtcMidnight(current.start) else null,
        initialSelectedEndDateMillis =
            if (hasBounds) DateUtils.localDateToUtcMidnight(current.end - 1) else null
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedStartDateMillis != null,
                onClick = {
                    state.selectedStartDateMillis?.let { first ->
                        val last = state.selectedEndDateMillis ?: first
                        onSelect(Period.range(first.toLocalDate(), last.toLocalDate()))
                    }
                }
            ) {
                Text("Kiválasztás")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Mégse") } }
    ) {
        // Kötött magasság nélkül a hosszú naptár kiszorítaná a gombokat
        DateRangePicker(state = state, modifier = Modifier.height(460.dp))
    }
}

/** A naptár UTC éjfélt ad vissza; ebből helyi déli időpontot készít. */
private fun Long.toLocalDate(): Long =
    DateUtils.utcMidnightToLocalDate(this, timeSource = DateUtils.dateInMonth(2026, 0, 1))
