package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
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

private const val MAX_SLICES = 9
private const val GAP_DEGREES = 1.4f

private val donutSize = 176.dp
private val ringWidth = 25.dp

private class Slice(val color: Color, val fraction: Float)

/**
 * Az időszak megoszlása. A legnagyobb kategóriák külön szeletet kapnak, a többi egy
 * semleges színűt; a pontos értékek mellette és alatta olvashatók.
 */
@Composable
fun CategoryDonut(shares: List<CategoryShare>, total: Double, label: String) {
    val slices = buildSlices(shares, otherColor = LocalContentColor.current.copy(alpha = 0.45f))
    val emptyColor = LocalContentColor.current.copy(alpha = 0.12f)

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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatCurrency(total),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private fun buildSlices(shares: List<CategoryShare>, otherColor: Color): List<Slice> {
    val used = shares.filter { it.fraction > 0f }
    val shown = if (used.size <= MAX_SLICES) used else used.take(MAX_SLICES - 1)
    val slices = shown.map { Slice(Color(it.category.colorHex), it.fraction) }
    val rest = used.drop(shown.size)
    return if (rest.isEmpty()) {
        slices
    } else {
        slices + Slice(otherColor, rest.sumOf { it.fraction.toDouble() }.toFloat())
    }
}
