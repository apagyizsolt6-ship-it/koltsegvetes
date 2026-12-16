package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.util.CategoryShare
import hu.koltsegvetes.app.util.formatCurrency

const val TILE_COLUMNS = 4

/** Egy sor kategóriacsempe; a null elem az „Új” csempe. */
@Composable
fun CategoryTileRow(
    tiles: List<CategoryShare?>,
    showAmounts: Boolean,
    onCategoryClick: (CategoryEntity) -> Unit,
    onAddClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        tiles.forEach { share ->
            val modifier = Modifier.weight(1f)
            if (share == null) {
                AddTile(onClick = onAddClick, modifier = modifier)
            } else {
                CategoryTile(share, showAmounts, onClick = { onCategoryClick(share.category) }, modifier = modifier)
            }
        }
        // A hiányos sor csempéi ne nyúljanak szét
        repeat(TILE_COLUMNS - tiles.size) { Spacer(modifier = Modifier.weight(1f)) }
    }
}

@Composable
private fun CategoryTile(share: CategoryShare, showAmount: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "Új tétel", onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CategoryBadge(category = share.category, size = 46.dp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = share.category.name,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (showAmount) {
            Text(
                text = formatCurrency(share.amount),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (share.amount > 0) FontWeight.Bold else FontWeight.Normal,
                color = if (share.amount > 0) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AddTile(onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "Új kategória", onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("Új", style = MaterialTheme.typography.labelMedium)
    }
}

/**
 * Soronként [TILE_COLUMNS] csempe, a végén az „Új” csempével. A [categories] sorrendjét
 * követi, hogy a csempék helye ne változzon az összegekkel.
 */
fun categoryTiles(
    categories: List<CategoryEntity>,
    shares: List<CategoryShare>
): List<List<CategoryShare?>> {
    val byId = shares.associateBy { it.category.id }
    return (categories.mapNotNull { byId[it.id] } + null).chunked(TILE_COLUMNS)
}
