package hu.koltsegvetes.app.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import hu.koltsegvetes.app.data.local.BudgetDatabase
import hu.koltsegvetes.app.data.repository.BudgetRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** A mentés állapota; null [folderName] esetén ki van kapcsolva. */
data class AutoBackupStatus(
    val folderName: String? = null,
    val lastSuccess: Long? = null,
    val lastError: String? = null
)

/** Hetente CSV-mentést ír a felhasználó által választott mappába. */
class AutoBackup(context: Context) {
    private val context = context.applicationContext
    private val preferences = this.context.getSharedPreferences("auto_backup", Context.MODE_PRIVATE)

    fun status() = AutoBackupStatus(
        folderName = preferences.getString(FOLDER_NAME, null),
        lastSuccess = preferences.getLong(LAST_SUCCESS, 0L).takeIf { it > 0 },
        lastError = preferences.getString(LAST_ERROR, null)
    )

    suspend fun enable(folder: Uri) {
        withContext(Dispatchers.IO) {
            context.contentResolver.takePersistableUriPermission(folder, PERMISSIONS)
            val previous = folderUri()
            val name = DocumentFile.fromTreeUri(context, folder)?.name ?: "Kiválasztott mappa"
            preferences.edit()
                .putString(FOLDER_URI, folder.toString())
                .putString(FOLDER_NAME, name)
                .remove(LAST_SUCCESS)
                .remove(LAST_ERROR)
                .apply()
            if (previous != null && previous != folder) release(previous)
        }
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(INTERVAL_DAYS, TimeUnit.DAYS)
            .setInitialDelay(INTERVAL_DAYS, TimeUnit.DAYS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    /** A már elkészült mentések a mappában maradnak. */
    fun disable() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        folderUri()?.let(::release)
        preferences.edit().clear().apply()
    }

    /** Igaz, ha be van kapcsolva, de egy hete nem készült mentés (a telefon leállíthatta). */
    fun isOverdue(now: Long = System.currentTimeMillis()): Boolean {
        val status = status()
        return status.folderName != null &&
            now - (status.lastSuccess ?: 0L) >= TimeUnit.DAYS.toMillis(INTERVAL_DAYS)
    }

    /** Elkészíti a mai mentést; igaz, ha sikerült. A hiba oka a [status] része lesz. */
    suspend fun run(): Boolean = lock.withLock {
        val folder = folderUri() ?: return false
        try {
            withContext(Dispatchers.IO) { writeBackup(folder) }
            preferences.edit()
                .putLong(LAST_SUCCESS, System.currentTimeMillis())
                .remove(LAST_ERROR)
                .apply()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            preferences.edit().putString(LAST_ERROR, e.message ?: "Ismeretlen hiba.").apply()
            false
        }
    }

    private suspend fun writeBackup(folder: Uri) {
        val directory = DocumentFile.fromTreeUri(context, folder)?.takeIf { it.canWrite() }
            ?: error("A mentési mappa már nem érhető el, válassz másikat.")
        val (csv, _) = BudgetRepository(BudgetDatabase.getDatabase(context)).exportCsv()
        val name = BackupFiles.nameFor(System.currentTimeMillis())
        val file = directory.listFiles().firstOrNull { it.name == name }
            ?: directory.createFile("text/csv", name)
            ?: error("Nem sikerült fájlt létrehozni a mentési mappában.")
        CsvBackupManager(context).write(file.uri, csv)

        val existing = directory.listFiles().mapNotNull { it.name }
        val outdated = BackupFiles.outdated(existing)
        directory.listFiles().filter { it.name in outdated }.forEach { it.delete() }
    }

    private fun folderUri(): Uri? = preferences.getString(FOLDER_URI, null)?.let(Uri::parse)

    private fun release(folder: Uri) {
        // Ha a jogosultság már megszűnt, nincs mit visszaadni
        runCatching { context.contentResolver.releasePersistableUriPermission(folder, PERMISSIONS) }
    }

    private companion object {
        const val WORK_NAME = "auto_backup"
        const val INTERVAL_DAYS = 7L
        const val FOLDER_URI = "folder_uri"
        const val FOLDER_NAME = "folder_name"
        const val LAST_SUCCESS = "last_success"
        const val LAST_ERROR = "last_error"
        const val PERMISSIONS =
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

        /** Az app és a háttérmunka egyszerre ne írja ugyanazt a fájlt. */
        val lock = Mutex()
    }
}

class AutoBackupWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result =
        if (AutoBackup(applicationContext).run()) Result.success() else Result.failure()
}

/** A mentések fájlnevei. Csak a saját, pontosan ilyen nevű fájljainkat töröljük. */
object BackupFiles {
    private const val KEEP = 8
    private val pattern = Regex("""koltsegvetes_auto_\d{4}-\d{2}-\d{2}\.csv""")

    fun nameFor(millis: Long): String =
        "koltsegvetes_auto_${SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(millis))}.csv"

    /** A legutóbbi nyolcnál régebbi mentések; a dátum miatt a név szerinti sorrend az időrend. */
    fun outdated(names: List<String>): Set<String> =
        names.filter(pattern::matches).sortedDescending().drop(KEEP).toSet()
}
