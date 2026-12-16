package hu.koltsegvetes.app.ui.category

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.components.CategoryBadge
import hu.koltsegvetes.app.ui.components.DetailTopBar
import hu.koltsegvetes.app.ui.components.TransactionTypeSelector
import hu.koltsegvetes.app.util.draggedSteps
import hu.koltsegvetes.app.util.moved
import hu.koltsegvetes.app.viewmodel.BudgetViewModel

private val rowHeight = 58.dp

/** A kategóriák sorrendje húzással; a csempék is ezt követik. */
@Composable
fun CategoryOrderScreen(viewModel: BudgetViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var type by rememberSaveable { mutableStateOf(TransactionType.EXPENSE) }

    Scaffold(
        topBar = { DetailTopBar(title = "Kategóriák sorrendje", onBack = onBack) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            TransactionTypeSelector(
                selected = type,
                onSelect = { type = it },
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)
            )
            Text(
                text = "Húzd a jobb oldali jelnél fogva a helyére.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
            key(type) {
                ReorderableCategories(
                    categories = uiState.categories.filter { it.type == type },
                    onReorder = viewModel::saveCategoryOrder
                )
            }
        }
    }
}

@Composable
private fun ReorderableCategories(
    categories: List<CategoryEntity>,
    onReorder: (List<Long>) -> Unit
) {
    // Húzás közben a helyi sorrend él; mentés után az adatbázisé ugyanez lesz
    var order by remember(categories) { mutableStateOf(categories) }
    var draggedId by remember { mutableStateOf<Long?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var viewportHeight by remember { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()
    val rowPixels = with(LocalDensity.current) { rowHeight.toPx() }
    val currentOnReorder by rememberUpdatedState(onReorder)

    fun applyDrag() {
        val from = order.indexOfFirst { it.id == draggedId }
        if (from < 0) return
        val to = (from + draggedSteps(dragOffset, rowPixels)).coerceIn(order.indices)
        if (to != from) {
            order = order.moved(from, to)
            dragOffset -= (to - from) * rowPixels
        }
    }

    fun move(id: Long, step: Int): Boolean {
        val from = order.indexOfFirst { it.id == id }
        val changed = order.moved(from, from + step)
        if (changed === order) return false
        order = changed
        currentOnReorder(changed.map { it.id })
        return true
    }

    // A képernyő széléhez érve a lista magától görög tovább
    LaunchedEffect(draggedId) {
        while (draggedId != null) {
            withFrameNanos { }
            val index = order.indexOfFirst { it.id == draggedId }
            val top = index * rowPixels + dragOffset - scrollState.value
            val step = rowPixels / 6
            val delta = when {
                top < rowPixels / 2 -> -step
                top + rowPixels > viewportHeight - rowPixels / 2 -> step
                else -> 0f
            }
            if (delta != 0f) {
                dragOffset += scrollState.scrollBy(delta)
                applyDrag()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { viewportHeight = it.height }
            .verticalScroll(scrollState)
    ) {
        order.forEach { category ->
            key(category.id) {
                val isDragged = category.id == draggedId
                OrderRow(
                    category = category,
                    isDragged = isDragged,
                    offset = if (isDragged) dragOffset else 0f,
                    onDragStart = {
                        draggedId = category.id
                        dragOffset = 0f
                    },
                    onDrag = {
                        dragOffset += it
                        applyDrag()
                    },
                    onDragEnd = {
                        draggedId = null
                        dragOffset = 0f
                        if (order != categories) currentOnReorder(order.map { it.id })
                    },
                    onMove = { step -> move(category.id, step) }
                )
            }
        }
    }
}

@Composable
private fun OrderRow(
    category: CategoryEntity,
    isDragged: Boolean,
    offset: Float,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onMove: (step: Int) -> Boolean
) {
    val currentStart by rememberUpdatedState(onDragStart)
    val currentDrag by rememberUpdatedState(onDrag)
    val currentEnd by rememberUpdatedState(onDragEnd)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .zIndex(if (isDragged) 1f else 0f)
            .graphicsLayer {
                translationY = offset
                shadowElevation = if (isDragged) 8.dp.toPx() else 0f
            }
            .background(
                if (isDragged) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryBadge(category = category, size = 38.dp)
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .semantics {
                        contentDescription = "${category.name} áthelyezése"
                        customActions = listOf(
                            CustomAccessibilityAction("Feljebb") { onMove(-1) },
                            CustomAccessibilityAction("Lejjebb") { onMove(1) }
                        )
                    }
                    .pointerInput(category.id) {
                        detectDragGestures(
                            onDragStart = { currentStart() },
                            onDragEnd = { currentEnd() },
                            onDragCancel = { currentEnd() },
                            onDrag = { change, amount ->
                                change.consume()
                                currentDrag(amount.y)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
