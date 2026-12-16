package hu.koltsegvetes.app.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.koltsegvetes.app.ui.components.DetailTopBar
import hu.koltsegvetes.app.ui.lock.DeviceAuth
import hu.koltsegvetes.app.util.formatDate
import hu.koltsegvetes.app.viewmodel.BackupUiState
import hu.koltsegvetes.app.viewmodel.LockViewModel
import hu.koltsegvetes.app.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    lockViewModel: LockViewModel,
    deviceAuth: DeviceAuth,
    onBack: () -> Unit
) {
    val backup by viewModel.backup.collectAsStateWithLifecycle()
    val isLockEnabled by lockViewModel.isEnabled.collectAsStateWithLifecycle()
    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { folder: Uri? -> if (folder != null) viewModel.enableBackup(folder) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    Scaffold(
        topBar = { DetailTopBar(title = "Beállítások", onBack = onBack) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            LockSection(
                isEnabled = isLockEnabled,
                isAvailable = deviceAuth.isAvailable(),
                onChange = { enabled ->
                    // Bekapcsolás előtt kiderül, hogy a feloldás tényleg működik-e
                    deviceAuth.authenticate(
                        title = if (enabled) "Zár bekapcsolása" else "Zár kikapcsolása",
                        onSuccess = { lockViewModel.setEnabled(enabled) }
                    )
                }
            )
            BackupSection(
                backup = backup,
                onPickFolder = { folderLauncher.launch(null) },
                onBackUpNow = viewModel::backUpNow,
                onDisable = viewModel::disableBackup
            )
        }
    }
}

@Composable
private fun Section(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}

@Composable
private fun LockSection(isEnabled: Boolean, isAvailable: Boolean, onChange: (Boolean) -> Unit) {
    Section {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Ujjlenyomatos zár", Modifier.weight(1f))
            Switch(checked = isEnabled, onCheckedChange = onChange, enabled = isAvailable)
        }
        Hint(
            if (isAvailable) {
                "Megnyitáskor, illetve egy percnél hosszabb szünet után ujjlenyomatot, arcot vagy a " +
                    "telefon PIN-kódját kéri."
            } else {
                "Előbb állíts be képernyőzárat vagy ujjlenyomatot a telefon beállításaiban."
            }
        )
    }
}

@Composable
private fun BackupSection(
    backup: BackupUiState,
    onPickFolder: () -> Unit,
    onBackUpNow: () -> Unit,
    onDisable: () -> Unit
) {
    val status = backup.status
    Section {
        SectionTitle("Automatikus mentés")
        if (status.folderName == null) {
            Hint(
                "Hetente CSV-fájlba menti az összes adatot az általad választott mappába. " +
                    "A legutóbbi nyolc mentés marad meg."
            )
        } else {
            Text("Mappa: ${status.folderName}", style = MaterialTheme.typography.bodyLarge)
            Hint(
                status.lastSuccess?.let { "Utolsó mentés: ${formatDate(it)}" }
                    ?: "Még nem készült mentés."
            )
        }
        if (backup.isRunning) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        status.lastError?.let {
            Text("A mentés nem sikerült: $it", color = MaterialTheme.colorScheme.error)
        }
        if (status.folderName == null) {
            Button(onClick = onPickFolder, enabled = !backup.isRunning) { Text("Mappa kiválasztása") }
        } else {
            Button(onClick = onBackUpNow, enabled = !backup.isRunning) { Text("Mentés most") }
            Row {
                TextButton(onClick = onPickFolder, enabled = !backup.isRunning) { Text("Másik mappa") }
                TextButton(onClick = onDisable, enabled = !backup.isRunning) { Text("Kikapcsolás") }
            }
        }
        Hint(
            "A mentés a telefonon van. Időnként másold át máshová is, például a Google Drive-ra, " +
                "hogy a telefon elvesztésekor is meglegyen. Visszatöltés: ⋮ → Betöltés CSV-ből."
        )
    }
}
