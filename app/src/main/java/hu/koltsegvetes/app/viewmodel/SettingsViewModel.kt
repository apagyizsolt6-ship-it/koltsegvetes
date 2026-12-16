package hu.koltsegvetes.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import hu.koltsegvetes.app.data.backup.AutoBackup
import hu.koltsegvetes.app.data.backup.AutoBackupStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BackupUiState(
    val status: AutoBackupStatus = AutoBackupStatus(),
    val isRunning: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val autoBackup = AutoBackup(application)
    private val mutableBackup = MutableStateFlow(BackupUiState(autoBackup.status()))
    val backup: StateFlow<BackupUiState> = mutableBackup.asStateFlow()

    init {
        // Pótolja a mentést, ha a telefon energiatakarékossága leállította a háttérmunkát
        if (autoBackup.isOverdue()) backUpNow()
    }

    fun enableBackup(folder: Uri) {
        viewModelScope.launch {
            try {
                autoBackup.enable(folder)
                backUp()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutableBackup.value = BackupUiState(
                    autoBackup.status().copy(lastError = e.message ?: "Ez a mappa nem használható.")
                )
            }
        }
    }

    fun backUpNow() {
        viewModelScope.launch { backUp() }
    }

    fun disableBackup() {
        autoBackup.disable()
        refresh()
    }

    fun refresh() {
        mutableBackup.value = mutableBackup.value.copy(status = autoBackup.status())
    }

    private suspend fun backUp() {
        mutableBackup.value = BackupUiState(autoBackup.status(), isRunning = true)
        autoBackup.run()
        mutableBackup.value = BackupUiState(autoBackup.status())
    }
}
