package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.theme.readableOn
import hu.koltsegvetes.app.util.AmountParser
import hu.koltsegvetes.app.util.Calculator
import hu.koltsegvetes.app.util.CategoryShare
import hu.koltsegvetes.app.util.DateUtils
import hu.koltsegvetes.app.util.FrequentItem
import hu.koltsegvetes.app.util.SplitPart
import hu.koltsegvetes.app.util.SpokenEntryParser
import hu.koltsegvetes.app.util.formatCurrency
import hu.koltsegvetes.app.util.formatShortDate
import hu.koltsegvetes.app.util.relativeDay
import hu.koltsegvetes.app.util.splitRemainder

private val keyHeight = 56.dp
private val keyGap = 8.dp
private const val MAX_FREQUENT = 8

/**
 * Tétel felvétele vagy szerkesztése: felül a típus és a kategória, alatta az összeg
 * számológéppel. Kategória nélkül megnyitva a kategóriaválasztóval indul.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntrySheet(
    initial: TransactionEntity?,
    defaultCategory: CategoryEntity?,
    defaultDate: Long,
    categories: List<CategoryEntity>,
    frequent: List<FrequentItem>,
    noteCategories: Map<String, Long>,
    onAddCategory: (TransactionType) -> Unit,
    onAddFrequent: (item: FrequentItem, date: Long) -> Unit,
    onDismiss: () -> Unit,
    onSave: (transactions: List<TransactionEntity>, repeatMonthly: Boolean) -> Unit,
    onDelete: (TransactionEntity) -> Unit
) {
    var type by rememberSaveable {
        mutableStateOf(initial?.type ?: defaultCategory?.type ?: TransactionType.EXPENSE)
    }
    var categoryId by rememberSaveable { mutableStateOf(initial?.categoryId ?: defaultCategory?.id) }
    var isPicking by rememberSaveable { mutableStateOf(initial == null && defaultCategory == null) }
    var expression by rememberSaveable {
        mutableStateOf(initial?.let { AmountParser.toInputText(it.amount) }.orEmpty())
    }
    var date by rememberSaveable { mutableLongStateOf(initial?.date ?: defaultDate) }
    var note by rememberSaveable { mutableStateOf(initial?.note.orEmpty()) }
    var repeatMonthly by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    var isSplitting by rememberSaveable { mutableStateOf(false) }
    var isPickingPart by rememberSaveable { mutableStateOf(false) }
    var splitParts by rememberSaveable { mutableStateOf(emptyList<SplitPart>()) }
    var voiceMessage by rememberSaveable { mutableStateOf<String?>(null) }

    // A korábban külön névvel mentett tételek neve itt továbbra is átírható
    val customTitle = initial?.title?.takeIf { title ->
        title != categories.firstOrNull { it.id == initial.categoryId }?.name
    }
    var title by rememberSaveable { mutableStateOf(customTitle.orEmpty()) }

    val available = categories.filter { it.type == type }
    val category = available.firstOrNull { it.id == categoryId }
    val amount = Calculator.evaluate(expression)
    val accent = category?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary

    fun cancelSplit() {
        isSplitting = false
        isPickingPart = false
        splitParts = emptyList()
    }

    // A fő kategória az eredeti tétel, a szétosztott részek mindig újak
    fun save(main: CategoryEntity, mainAmount: Double, parts: List<SplitPart>) {
        val cleanNote = note.trim().ifEmpty { null }
        val first = TransactionEntity(
            id = initial?.id ?: 0,
            title = title.trim().ifEmpty { main.name },
            amount = mainAmount,
            type = type,
            categoryId = main.id,
            date = date,
            note = cleanNote
        )
        val others = parts.mapNotNull { part ->
            val target = available.firstOrNull { it.id == part.categoryId }
            val partAmount = part.amount
            if (target == null || partAmount == null) {
                null
            } else {
                first.copy(id = 0, title = target.name, amount = partAmount, categoryId = target.id)
            }
        }
        onSave(listOf(first) + others, repeatMonthly)
        onDismiss()
    }

    // A felismert adatok csak kitöltik a panelt; menteni a pipával kell, hátha félreértette
    val startVoiceInput = rememberVoiceInput(
        onHeard = { variants ->
            val heard = SpokenEntryParser.parseBest(variants, categories, noteCategories)
            if (heard != null) {
                heard.type?.let { type = it }
                categoryId = heard.categoryId ?: categoryId
                isPicking = categories.none { it.id == categoryId && it.type == type }
                heard.amount?.let { expression = AmountParser.toInputText(it) }
                if (heard.note.isNotEmpty()) note = heard.note
                heard.daysAgo?.let { date = DateUtils.daysAgo(it) }
                voiceMessage = if (heard.amount == null) {
                    "„${variants.first()}” – nem volt benne összeg, próbáld újra"
                } else {
                    null
                }
            }
        },
        onUnavailable = { voiceMessage = "Ezen a telefonon nincs hangfelismerő" }
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Sok kategóriánál se csússzon az állapotsor alá
        modifier = Modifier.statusBarsPadding(),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            EntryHeader(
                type = type,
                category = category,
                accent = accent,
                onTypeClick = {
                    type = if (type == TransactionType.EXPENSE) TransactionType.INCOME else TransactionType.EXPENSE
                    isPicking = true
                    cancelSplit()
                },
                onCategoryClick = { isPicking = !isPicking || category == null }
            )

            // Amíg nincs beírva összeg, a gyakori tételek egy koppintással felvehetők
            if (initial == null && expression.isEmpty()) {
                VoiceButton(message = voiceMessage, onClick = startVoiceInput)
                val offered = frequent
                    .filter { it.template.type == type }
                    .filter { isPicking || category == null || it.template.categoryId == category.id }
                    .take(MAX_FREQUENT)
                FrequentRow(
                    items = offered,
                    categories = available,
                    onClick = {
                        onAddFrequent(it, date)
                        onDismiss()
                    }
                )
            }

            if (isPicking || category == null) {
                // Bemondás után, ha a kategória nem derült ki
                if (expression.isNotEmpty() && initial == null) {
                    Text(
                        text = listOfNotNull(
                            amount?.let(::formatCurrency),
                            note.takeIf { it.isNotBlank() }
                        ).joinToString(", ") + " – melyik kategória?",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp)
                    )
                }
                CategoryPicker(
                    categories = available,
                    onPick = {
                        categoryId = it.id
                        isPicking = false
                        splitParts = splitParts.filter { part -> part.categoryId != it.id }
                    },
                    onAddCategory = { onAddCategory(type) }
                )
            } else if (isSplitting && amount != null && amount > 0) {
                SplitEditor(
                    total = amount,
                    main = category,
                    parts = splitParts,
                    categories = available,
                    isPickingPart = isPickingPart,
                    onPickingChange = { isPickingPart = it },
                    onPartsChange = { splitParts = it },
                    onAddCategory = { onAddCategory(type) },
                    onCancel = ::cancelSplit,
                    onSave = { save(category, splitRemainder(amount, splitParts), splitParts) }
                )
            } else {
                AmountDisplay(expression = expression, amount = amount, type = type, accent = accent)
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (customTitle != null) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Megnevezés") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateChip(date = date, onClick = { showDatePicker = true })
                        NoteField(note = note, onNoteChange = { note = it }, modifier = Modifier.weight(1f))
                    }
                    Keypad(
                        accent = accent,
                        canSave = amount != null && amount > 0,
                        onKey = { expression = Calculator.press(expression, it) },
                        onThousand = { expression = Calculator.pressThousand(expression) },
                        onBackspace = { expression = expression.dropLast(1) },
                        onDate = { showDatePicker = true },
                        onSave = {
                            if (amount != null && amount > 0) save(category, amount, emptyList())
                        }
                    )
                    TextButton(
                        onClick = {
                            isSplitting = true
                            isPickingPart = true
                        },
                        enabled = amount != null && amount > 0,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CallSplit,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Több kategóriára bontás")
                    }
                    if (initial == null) {
                        RepeatOption(checked = repeatMonthly, onChange = { repeatMonthly = it })
                    } else {
                        TextButton(
                            onClick = {
                                onDelete(initial)
                                onDismiss()
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tétel törlése", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        EntryDatePicker(
            date = date,
            onDismiss = { showDatePicker = false },
            onSelect = { date = it }
        )
    }
}

@Composable
private fun FrequentRow(
    items: List<FrequentItem>,
    categories: List<CategoryEntity>,
    onClick: (FrequentItem) -> Unit
) {
    if (items.isEmpty()) return
    Column(modifier = Modifier.padding(top = 12.dp)) {
        Text(
            text = "Gyakori, koppintásra felveszi",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                val category = categories.firstOrNull { it.id == item.template.categoryId }
                if (category != null) FrequentChip(item, category, onClick = { onClick(item) })
            }
        }
    }
}

@Composable
private fun FrequentChip(item: FrequentItem, category: CategoryEntity, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClickLabel = "Felvétel", role = Role.Button, onClick = onClick)
            .padding(start = 8.dp, top = 7.dp, end = 14.dp, bottom = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(category = category, size = 34.dp)
        Column {
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp)
            )
            Text(
                text = formatCurrency(item.template.amount),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Két színes fél: balra a típus, jobbra a kategória. */
@Composable
private fun EntryHeader(
    type: TransactionType,
    category: CategoryEntity?,
    accent: Color,
    onTypeClick: () -> Unit,
    onCategoryClick: () -> Unit
) {
    val isExpense = type == TransactionType.EXPENSE
    Box(contentAlignment = Alignment.Center) {
        Row(modifier = Modifier.fillMaxWidth()) {
            HeaderHalf(
                label = "Típus",
                value = if (isExpense) "Kiadás" else "Bevétel",
                icon = if (isExpense) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                background = if (isExpense) Color(0xFF1F3A5F) else Color(0xFF0E6B4A),
                clickLabel = "Típus váltása",
                onClick = onTypeClick,
                modifier = Modifier.weight(1f)
            )
            HeaderHalf(
                label = "Kategória",
                value = category?.name ?: "Válassz",
                icon = CategoryIcons.find(category?.iconKey).image,
                background = accent,
                clickLabel = "Kategória választása",
                onClick = onCategoryClick,
                modifier = Modifier.weight(1f)
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun HeaderHalf(
    label: String,
    value: String,
    icon: ImageVector,
    background: Color,
    clickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val content = readableOn(background)
    Row(
        modifier = modifier
            .background(background)
            .clickable(onClickLabel = clickLabel, onClick = onClick)
            .padding(start = 22.dp, top = 14.dp, end = 22.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = content)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(icon, contentDescription = null, tint = content)
    }
}

@Composable
internal fun CategoryPicker(
    categories: List<CategoryEntity>,
    onPick: (CategoryEntity) -> Unit,
    onAddCategory: () -> Unit
) {
    val shares = categories.map { CategoryShare(it, amount = 0.0, fraction = 0f) }
    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
        categoryTiles(categories, shares).forEach { row ->
            CategoryTileRow(
                tiles = row,
                showAmounts = false,
                onCategoryClick = onPick,
                onAddClick = onAddCategory
            )
        }
    }
}

@Composable
private fun AmountDisplay(expression: String, amount: Double?, type: TransactionType, accent: Color) {
    val hasOperation = Calculator.hasOperation(expression)
    val number = when {
        !hasOperation -> Calculator.display(expression).ifEmpty { "0" }
        amount != null -> Calculator.displayResult(amount)
        else -> "–"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = when {
                hasOperation -> Calculator.display(expression)
                type == TransactionType.EXPENSE -> "Kiadás"
                else -> "Bevétel"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "$number Ft",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            // A nagyon világos kategóriaszín a világos háttéren olvashatatlan lenne
            color = if (readableOn(accent) == Color.White) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun DateChip(date: Long, onClick: () -> Unit) {
    val relative = relativeDay(date)?.replaceFirstChar { it.uppercase() }
    Row(
        modifier = Modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClickLabel = "Dátum módosítása", onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.CalendarMonth,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = listOfNotNull(relative, formatShortDate(date)).joinToString(", "),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun NoteField(note: String, onNoteChange: (String) -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Edit, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (note.isEmpty()) {
                Text("Megjegyzés", style = MaterialTheme.typography.bodyLarge, color = color)
            }
            BasicTextField(
                value = note,
                onValueChange = onNoteChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Megjegyzés" }
            )
        }
    }
}

@Composable
private fun Keypad(
    accent: Color,
    canSave: Boolean,
    onKey: (String) -> Unit,
    onThousand: () -> Unit,
    onBackspace: () -> Unit,
    onDate: () -> Unit,
    onSave: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val keyWidth = (maxWidth - keyGap * 4) / 5

        @Composable
        fun digits(vararg keys: String) = keys.forEach { key ->
            TextKey(key, keyWidth, onClick = { onKey(key) })
        }

        Column(verticalArrangement = Arrangement.spacedBy(keyGap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                TextKey("÷", keyWidth, isOperator = true, description = "Osztás", onClick = { onKey("÷") })
                digits("7", "8", "9")
                IconKey(Icons.AutoMirrored.Filled.Backspace, "Törlés", keyWidth, onBackspace)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                TextKey("×", keyWidth, isOperator = true, description = "Szorzás", onClick = { onKey("×") })
                digits("4", "5", "6")
                IconKey(Icons.Default.CalendarMonth, "Dátum", keyWidth, onDate)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                Column(verticalArrangement = Arrangement.spacedBy(keyGap)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                        TextKey("−", keyWidth, isOperator = true, description = "Kivonás", onClick = { onKey("−") })
                        digits("1", "2", "3")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                        TextKey("+", keyWidth, isOperator = true, description = "Összeadás", onClick = { onKey("+") })
                        TextKey("000", keyWidth, description = "Három nulla", onClick = onThousand)
                        digits("0")
                        TextKey(",", keyWidth, description = "Tizedesvessző", onClick = { onKey(",") })
                    }
                }
                SaveKey(accent, canSave, keyWidth, onSave)
            }
        }
    }
}

@Composable
private fun TextKey(
    text: String,
    width: Dp,
    isOperator: Boolean = false,
    description: String = text,
    onClick: () -> Unit
) {
    KeyBox(width = width, isOperator = isOperator, description = description, onClick = onClick) {
        Text(
            text = text,
            style = if (text.length > 1) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.headlineSmall
            },
            color = if (isOperator) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun IconKey(icon: ImageVector, description: String, width: Dp, onClick: () -> Unit) {
    KeyBox(width = width, isOperator = true, description = description, onClick = onClick) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun KeyBox(
    width: Dp,
    isOperator: Boolean,
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(width = width, height = keyHeight)
            .clip(shape)
            .background(if (isOperator) scheme.surfaceVariant else scheme.surfaceContainerLowest)
            .border(1.dp, if (isOperator) scheme.surfaceVariant else scheme.outlineVariant, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun SaveKey(accent: Color, enabled: Boolean, width: Dp, onClick: () -> Unit) {
    val background = if (enabled) accent else MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = Modifier
            .size(width = width, height = keyHeight * 2 + keyGap)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = "Mentés",
            tint = if (enabled) readableOn(accent) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
private fun RepeatOption(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(modifier = Modifier.width(10.dp))
        Text("Ismétlődjön minden hónapban", style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryDatePicker(date: Long, onDismiss: () -> Unit, onSelect: (Long) -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.localDateToUtcMidnight(date)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        onSelect(DateUtils.utcMidnightToLocalDate(it, timeSource = date))
                    }
                    onDismiss()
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
