package hu.koltsegvetes.app.ui

import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.ui.budget.BudgetScreen
import hu.koltsegvetes.app.ui.category.CategoriesScreen
import hu.koltsegvetes.app.ui.category.CategoryOrderScreen
import hu.koltsegvetes.app.ui.colors.ColorsScreen
import hu.koltsegvetes.app.ui.components.AppBottomBar
import hu.koltsegvetes.app.ui.components.CategoryDialog
import hu.koltsegvetes.app.ui.components.EntrySheet
import hu.koltsegvetes.app.ui.components.HeaderActions
import hu.koltsegvetes.app.ui.components.Tab
import hu.koltsegvetes.app.ui.home.HomeScreen
import hu.koltsegvetes.app.ui.lock.DeviceAuth
import hu.koltsegvetes.app.ui.recurring.RecurringScreen
import hu.koltsegvetes.app.ui.settings.SettingsScreen
import hu.koltsegvetes.app.ui.stats.StatisticsScreen
import hu.koltsegvetes.app.ui.transactions.TransactionsScreen
import hu.koltsegvetes.app.ui.update.UpdateDialog
import hu.koltsegvetes.app.util.TransactionFilter
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import hu.koltsegvetes.app.viewmodel.ColorsViewModel
import hu.koltsegvetes.app.viewmodel.LockViewModel
import hu.koltsegvetes.app.viewmodel.SettingsViewModel
import hu.koltsegvetes.app.viewmodel.UpdateViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A lapok fölött megnyíló, vissza gombbal bezárható képernyők. */
private enum class Detail { CATEGORIES, CATEGORY_ORDER, RECURRING, COLORS, SETTINGS }

private val csvMimeTypes = arrayOf(
    "text/csv",
    "text/comma-separated-values",
    "text/plain",
    "application/vnd.ms-excel",
    "application/octet-stream"
)

@Composable
fun BudgetApp(
    viewModel: BudgetViewModel,
    updateViewModel: UpdateViewModel,
    colorsViewModel: ColorsViewModel,
    settingsViewModel: SettingsViewModel,
    lockViewModel: LockViewModel,
    deviceAuth: DeviceAuth,
    incomingCsv: Uri?,
    onIncomingCsvHandled: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var detail by rememberSaveable { mutableStateOf<Detail?>(null) }
    // Null: a keresőmező zárva van
    var searchQuery by rememberSaveable { mutableStateOf<String?>(null) }

    var filter by rememberSaveable { mutableStateOf(TransactionFilter()) }

    // A beviteli panel: új tétel (esetleg előre választott kategóriával) vagy egy meglévő
    var isEntryOpen by rememberSaveable { mutableStateOf(false) }
    var entryCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editedTransactionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var newCategoryType by rememberSaveable { mutableStateOf<TransactionType?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) viewModel.exportCsv(uri) }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importCsv(uri) }

    fun openNewEntry(categoryId: Long?) {
        entryCategoryId = categoryId
        editedTransactionId = null
        isEntryOpen = true
    }

    val isSearching = tab == Tab.TRANSACTIONS && searchQuery != null
    val headerActions = HeaderActions(
        isSearching = isSearching,
        onSearch = {
            searchQuery = if (isSearching) null else ""
            tab = Tab.TRANSACTIONS
        },
        onOpenCategories = { detail = Detail.CATEGORIES },
        onOpenRecurring = { detail = Detail.RECURRING },
        onOpenColors = { detail = Detail.COLORS },
        onOpenSettings = { detail = Detail.SETTINGS },
        onExport = {
            val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
            exportLauncher.launch("koltsegvetes_$dateStamp.csv")
        },
        onImport = { importLauncher.launch(csvMimeTypes) },
        onCheckForUpdate = updateViewModel::checkManually
    )
    val bottomBar: @Composable () -> Unit = {
        AppBottomBar(current = tab, onSelect = { tab = it }, onAdd = { openNewEntry(null) })
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.processRecurring()
    }

    BackHandler(enabled = detail != null || tab != Tab.HOME) {
        when {
            detail == Detail.CATEGORY_ORDER -> detail = Detail.CATEGORIES
            detail != null -> detail = null
            isSearching -> searchQuery = null
            tab == Tab.TRANSACTIONS && filter.isActive -> filter = TransactionFilter()
            else -> tab = Tab.HOME
        }
    }

    // Lapváltáskor megmarad a görgetés helye
    val stateHolder = rememberSaveableStateHolder()
    stateHolder.SaveableStateProvider(detail?.name ?: tab.name) {
        when (detail) {
            Detail.CATEGORIES -> CategoriesScreen(
                viewModel = viewModel,
                onOpenOrder = { detail = Detail.CATEGORY_ORDER },
                onBack = { detail = null }
            )
            Detail.CATEGORY_ORDER -> CategoryOrderScreen(
                viewModel = viewModel,
                onBack = { detail = Detail.CATEGORIES }
            )
            Detail.SETTINGS -> SettingsScreen(
                viewModel = settingsViewModel,
                lockViewModel = lockViewModel,
                deviceAuth = deviceAuth,
                onBack = { detail = null }
            )
            Detail.RECURRING -> RecurringScreen(viewModel = viewModel, onBack = { detail = null })
            Detail.COLORS -> ColorsScreen(viewModel = colorsViewModel, onBack = { detail = null })
            null -> when (tab) {
                Tab.HOME -> HomeScreen(
                    viewModel = viewModel,
                    headerActions = headerActions,
                    onNewInCategory = { openNewEntry(it.id) },
                    onAddCategory = { newCategoryType = it },
                    bottomBar = bottomBar
                )
                Tab.TRANSACTIONS -> TransactionsScreen(
                    viewModel = viewModel,
                    headerActions = headerActions,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    filter = filter,
                    onFilterChange = { filter = it },
                    onEdit = {
                        editedTransactionId = it.id
                        isEntryOpen = true
                    },
                    bottomBar = bottomBar
                )
                Tab.BUDGET -> BudgetScreen(
                    viewModel = viewModel,
                    headerActions = headerActions,
                    bottomBar = bottomBar
                )
                Tab.STATISTICS -> StatisticsScreen(
                    viewModel = viewModel,
                    headerActions = headerActions,
                    onOpenCategory = { category ->
                        searchQuery = null
                        filter = TransactionFilter(categoryIds = setOf(category.id))
                        tab = Tab.TRANSACTIONS
                    },
                    bottomBar = bottomBar
                )
            }
        }
    }

    if (isEntryOpen) {
        val edited = uiState.transactions.firstOrNull { it.transaction.id == editedTransactionId }
        // Szerkesztésnél megvárja, amíg a tétel betöltődik (például elforgatás után)
        if (editedTransactionId == null || edited != null) {
            EntrySheet(
                initial = edited?.transaction,
                defaultCategory = uiState.categories.firstOrNull { it.id == entryCategoryId },
                defaultDate = uiState.period.defaultDate(),
                categories = uiState.categories,
                frequent = uiState.frequent,
                noteCategories = uiState.noteCategories,
                onAddCategory = { newCategoryType = it },
                onAddFrequent = viewModel::addFrequent,
                onDismiss = { isEntryOpen = false },
                onSave = viewModel::saveTransactions,
                onDelete = viewModel::deleteTransaction
            )
        }
    }

    incomingCsv?.let { uri ->
        AlertDialog(
            onDismissRequest = onIncomingCsvHandled,
            title = { Text("Betöltöd a CSV-fájlt?") },
            text = {
                Text(
                    "A fájl tételei hozzáadódnak a meglévőkhöz, a teljesen egyezők kimaradnak. " +
                        "Az azonos nevű kategóriák színét és havi keretét a fájl felülírja."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.importCsv(uri)
                    detail = null
                    tab = Tab.HOME
                    onIncomingCsvHandled()
                }) { Text("Betöltés") }
            },
            dismissButton = { TextButton(onClick = onIncomingCsvHandled) { Text("Mégse") } }
        )
    }

    newCategoryType?.let { type ->
        CategoryDialog(
            initial = null,
            defaultType = type,
            usedColors = uiState.categories.map { it.colorHex },
            onDismiss = { newCategoryType = null },
            onConfirm = viewModel::saveCategory
        )
    }

    UpdateDialog(viewModel = updateViewModel)
}
