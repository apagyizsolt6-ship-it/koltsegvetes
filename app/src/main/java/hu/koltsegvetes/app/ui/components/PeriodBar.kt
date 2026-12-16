package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.util.DateUtils
import hu.koltsegvetes.app.util.Period
import hu.koltsegvetes.app.util.PeriodType

private enum class PeriodPicker { MENU, DAY, RANGE }

/** Léptethető időszak; a felirat megérintése megnyitja az időszakválasztót. */
@Composable
fun PeriodBar(period: Period, onPeriodChange: (Period) -> Unit) {
    var picker by rememberSaveable { mutableStateOf<PeriodPicker?>(null) }
    val canStep = period.type != PeriodType.ALL

    SlotSurface(ColorSlot.PERIOD_BAR) { background ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onPeriodChange(period.shifted(-1)) }, enabled = canStep) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Előző időszak")
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClickLabel = "Időszak választása") { picker = PeriodPicker.MENU }
                        .padding(vertical = 8.dp),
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
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Következő időszak")
                }
            }
        }
    }

    val select: (Period) -> Unit = {
        onPeriodChange(it)
        picker = null
    }
    when (picker) {
        PeriodPicker.MENU -> PeriodSheet(
            current = period,
            onSelect = select,
            onPickDay = { picker = PeriodPicker.DAY },
            onPickRange = { picker = PeriodPicker.RANGE },
            onDismiss = { picker = null }
        )
        PeriodPicker.DAY -> DayPicker(period, onSelect = select, onDismiss = { picker = null })
        PeriodPicker.RANGE -> RangePicker(period, onSelect = select, onDismiss = { picker = null })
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
