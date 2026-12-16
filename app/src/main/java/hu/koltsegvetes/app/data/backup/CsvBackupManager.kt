package hu.koltsegvetes.app.data.backup

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CsvBackupManager(private val context: Context) {

    suspend fun write(uri: Uri, csv: String) = withContext(Dispatchers.IO) {
        // "wt": egy korábbi, hosszabb fájl felülírásakor se maradjon régi adat a végén
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: error("Nem sikerült megnyitni a célfájlt írásra.")
        stream.bufferedWriter(Charsets.UTF_8).use { writer ->
            // UTF-8 BOM, hogy az Excel is helyesen kezelje az ékezeteket
            writer.write("\uFEFF")
            writer.write(csv)
        }
    }

    suspend fun read(uri: Uri): ParsedBackup = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri)
            ?: error("Nem sikerült megnyitni a kiválasztott CSV fájlt.")
        BudgetCsv.decode(stream.bufferedReader(Charsets.UTF_8).use { it.readText() })
    }
}
