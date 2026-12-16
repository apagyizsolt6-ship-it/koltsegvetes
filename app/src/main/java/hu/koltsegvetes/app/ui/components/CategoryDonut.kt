package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.util.CategoryShare
import hu.koltsegvetes.app.util.formatCurrency
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val MAX_SLICES = 9
private const val MIN_FRACTION_FOR_ICON = 0.06f
private const val GAP_DEGREES = 1.4f

private val donutSize = 248.dp
private val ringWidth = 46.dp

private class Slice(val color: Color, val fraction: Float, val share: CategoryShare?)

/**
 * A hónap megoszlása. A legnagyobb kategóriák külön szeletet kapnak, a többi egy
 * semleges színűt; a pontos értékek az alatta lévő listában vannak.
 */
@Composable
fun CategoryDonut(shares: List<CategoryShare>, total: Double, label: String) {
    val slices = buildSlices(shares, otherColor = MaterialTheme.colorScheme.outline)
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = Modifier.size(donutSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(donutSize)) {
            val stroke = ringWidth.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(size.width - stroke, size.height - stroke)
            if (slices.isEmpty()) {
                drawArc(emptyColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            }
            val gap = if (slices.size > 1) GAP_DEGREES else 0f
            var start = -90f
            slices.forEach { slice ->
                val sweep = slice.fraction * 360f
                drawArc(
                    color = slice.color,
                    startAngle = start + gap / 2,
                    sweepAngle = (sweep - gap).coerceAtLeast(0.5f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke)
                )
                start += sweep
            }
        }

        var passed = 0f
        slices.forEach { slice ->
            val middle = passed + slice.fraction / 2
            passed += slice.fraction
            if (slice.share != null && slice.fraction >= MIN_FRACTION_FOR_ICON) {
                val angle = middle * 2 * PI - PI / 2
                val radius = (donutSize - ringWidth) / 2
                Icon(
                    imageVector = CategoryIcons.find(slice.share.category.iconKey).image,
                    contentDescription = null,
                    tint = iconTintOn(slice.color),
                    modifier = Modifier
                        .offset(x = radius * cos(angle).toFloat(), y = radius * sin(angle).toFloat())
                        .size(22.dp)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatCurrency(total),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun buildSlices(shares: List<CategoryShare>, otherColor: Color): List<Slice> {
    val used = shares.filter { it.fraction > 0f }
    val shown = if (used.size <= MAX_SLICES) used else used.take(MAX_SLICES - 1)
    val slices = shown.map { Slice(Color(it.category.colorHex), it.fraction, it) }
    val rest = used.drop(shown.size)
    return if (rest.isEmpty()) {
        slices
    } else {
        slices + Slice(otherColor, rest.sumOf { it.fraction.toDouble() }.toFloat(), null)
    }
}
