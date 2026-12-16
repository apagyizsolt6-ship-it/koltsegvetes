package hu.koltsegvetes.app.ui.colors

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.ui.components.DetailTopBar
import hu.koltsegvetes.app.ui.theme.AppTheme
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.SlotSurface
import hu.koltsegvetes.app.ui.theme.defaultSlotColor
import hu.koltsegvetes.app.util.HslColor
import hu.koltsegvetes.app.viewmodel.ColorsViewModel
import kotlin.math.roundToInt

private val presets = listOf(
    0xFFA5D6A7L, 0xFF2E7D32L, 0xFF80CBC4L, 0xFF00796BL, 0xFF90CAF9L, 0xFF1565C0L,
    0xFFB39DDBL, 0xFF5E35B1L, 0xFFF48FB1L, 0xFFC2185BL, 0xFFEF9A9AL, 0xFFC62828L,
    0xFFFFCC80L, 0xFFEF6C00L, 0xFFFFF59DL, 0xFFBCAAA4L, 0xFFCFD8DCL, 0xFF37474FL
)

private const val THEME_COLUMNS = 3

@Composable
fun ColorsScreen(viewModel: ColorsViewModel, onBack: () -> Unit) {
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val colors by viewModel.colors.collectAsStateWithLifecycle()
    var openSlot by rememberSaveable { mutableStateOf<ColorSlot?>(null) }

    Scaffold(
        topBar = { DetailTopBar(title = "Színek és témák", onBack = onBack) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "themes") {
                SectionTitle(
                    title = "Kész témák",
                    hint = "Az egész appot átszínezi, az egyenként beállított színek törlődnek."
                )
            }
            items(items = AppTheme.entries.chunked(THEME_COLUMNS), key = { it.first().key }) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { option ->
                        ThemeOption(
                            theme = option,
                            isSelected = option == theme,
                            onClick = { viewModel.selectTheme(option) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            item(key = "slots") {
                SectionTitle(
                    title = "Egyenként is állítható",
                    hint = "Koppints egy elemre. A feliratok színe magától igazodik."
                )
            }
            items(items = ColorSlot.entries, key = { it.key }) { slot ->
                val isOpen = slot == openSlot
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SlotPreview(
                        slot = slot,
                        isOpen = isOpen,
                        onClick = { openSlot = if (isOpen) null else slot }
                    )
                    if (isOpen) {
                        ColorEditor(
                            argb = colors[slot] ?: defaultSlotColor(slot).toLongArgb(),
                            isCustom = slot in colors,
                            onChange = { viewModel.setColor(slot, it) },
                            onReset = { viewModel.reset(slot) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, hint: String) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ThemeOption(theme: AppTheme, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(
                    width = if (isSelected) 3.dp else 0.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                    shape = shape
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(Color(theme.main))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .background(Color(theme.band))
            )
        }
        Text(
            text = theme.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(vertical = 5.dp)
        )
    }
}

@Composable
private fun SlotPreview(slot: ColorSlot, isOpen: Boolean, onClick: () -> Unit) {
    SlotSurface(slot) { background ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(background)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slot.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(text = slot.where, style = MaterialTheme.typography.bodySmall)
            }
            Icon(
                imageVector = if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (isOpen) "Bezárás" else "Szerkesztés"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorEditor(
    argb: Long,
    isCustom: Boolean,
    onChange: (Long) -> Unit,
    onReset: () -> Unit
) {
    // A csúszkák állása külön él: szürkénél vagy feketénél a színből már nem lenne visszafejthető
    val initial = remember { HslColor.fromArgb(argb) }
    var hue by rememberSaveable { mutableFloatStateOf(initial.hue) }
    var saturation by rememberSaveable { mutableFloatStateOf(initial.saturation) }
    var lightness by rememberSaveable { mutableFloatStateOf(initial.lightness) }

    fun show(value: Long) {
        val color = HslColor.fromArgb(value)
        hue = color.hue
        saturation = color.saturation
        lightness = color.lightness
    }

    // Visszaállítás vagy témaváltás után a csúszkák is az alapszínre ugranak
    LaunchedEffect(if (isCustom) null else argb) {
        if (!isCustom) show(argb)
    }

    fun publish() = onChange(HslColor(hue, saturation, lightness).toArgb())

    Column(modifier = Modifier.padding(horizontal = 8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(preset))
                        .border(
                            width = if (isCustom && preset == argb) 3.dp else 1.dp,
                            color = if (isCustom && preset == argb) {
                                LocalContentColor.current
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            shape = CircleShape
                        )
                        .clickable(onClickLabel = "Szín kiválasztása") {
                            show(preset)
                            onChange(preset)
                        }
                )
            }
        }
        ColorSlider(
            label = "Színárnyalat",
            valueText = "${hue.roundToInt()}°",
            value = hue,
            range = 0f..360f,
            gradient = (0..6).map { Color(HslColor(it * 60f, 0.8f, 0.5f).toArgb()) },
            onChange = {
                hue = it
                // Szürke színnél az árnyalatnak nem lenne látható hatása
                if (saturation < 0.05f) saturation = 0.5f
                publish()
            }
        )
        ColorSlider(
            label = "Telítettség",
            valueText = "${(saturation * 100).roundToInt()}%",
            value = saturation,
            range = 0f..1f,
            gradient = listOf(0f, 1f).map { Color(HslColor(hue, it, 0.5f).toArgb()) },
            onChange = {
                saturation = it
                publish()
            }
        )
        ColorSlider(
            label = "Világosság",
            valueText = "${(lightness * 100).roundToInt()}%",
            value = lightness,
            range = 0f..1f,
            gradient = listOf(0f, 0.5f, 1f).map { Color(HslColor(hue, saturation, it).toArgb()) },
            onChange = {
                lightness = it
                publish()
            }
        )
        TextButton(
            enabled = isCustom,
            onClick = onReset,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Alaphelyzet")
        }
    }
}

@Composable
private fun ColorSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    gradient: List<Color>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(top = 12.dp)) {
        Row {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f)
            )
            Text(text = valueText, style = MaterialTheme.typography.labelLarge)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Brush.horizontalGradient(gradient))
        )
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

private fun Color.toLongArgb(): Long = toArgb().toLong() and 0xFFFFFFFFL
