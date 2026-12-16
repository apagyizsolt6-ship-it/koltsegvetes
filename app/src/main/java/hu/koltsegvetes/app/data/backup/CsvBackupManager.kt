package hu.koltsegvetes.app.data.backup

import android.content.Context
import android.net.Uri
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.data.local.TransactionWithCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

data class ImportedTransactionRow(
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val categoryName: String,
    val date: Long,
    val note: String?
)

data class CsvImportResult(
    val importedCount: Int,
    val skippedCount: Int,
    val rows: List<ImportedTransactionRow>
)

class CsvBackupManager(private val context: Context) {

    suspend fun exportTransactionsToUri(
        uri: Uri,
        transactions: List<TransactionWithCategory>
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: error("Nem sikerült megnyitni a célfájlt írásra.")

            outputStream.use { stream ->
                OutputStreamWriter(stream, StandardCharsets.UTF_8).use { writer ->
                    // UTF-8 BOM, hogy Excel és más táblázatkezelők is helyesen kezeljék az ékezeteket
                    writer.write('\uFEFF'.code)
                    writer.write("id,date,type,category,title,amount,note\n")

                    transactions.forEach { item ->
                        val t = item.transaction
                        val line = listOf(
                            escapeCsv(t.id.toString()),
                            escapeCsv(t.date.toString()),
                            escapeCsv(t.type.name),
                            escapeCsv(item.category.name),
                            escapeCsv(t.title),
                            escapeCsv(t.amount.toString()),
                            escapeCsv(t.note.orEmpty())
                        ).joinToString(",")
                        writer.write(line)
                        writer.write("\n")
                    }
                    writer.flush()
                }
            }
            transactions.size
        }
    }

    suspend fun parseTransactionsFromUri(uri: Uri): Result<CsvImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: error("Nem sikerült megnyitni a kiválasztott CSV fájlt.")

            val rows = mutableListOf<ImportedTransactionRow>()
            var skippedCount = 0
            var lineIndex = 0

            inputStream.use { stream ->
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                    var rawLine: String?
                    while (reader.readLine().also { rawLine = it } != null) {
                        val line = rawLine!!.removePrefix("\uFEFF").trim()
                        if (line.isEmpty()) continue

                        val columns = parseCsvLine(line)
                        if (lineIndex == 0 && columns.firstOrNull()?.equals("id", ignoreCase = true) == true) {
                            lineIndex++
                            continue
                        }
                        lineIndex++

                        if (columns.size < 6) {
                            skippedCount++
                            continue
                        }

                        val date = columns[1].trim().toLongOrNull()
                        val type = runCatching {
                            TransactionType.valueOf(columns[2].trim().uppercase())
                        }.getOrNull()
                        val categoryName = columns[3].trim()
                        val title = columns[4].trim()
                        val amount = columns[5].trim().replace(",", ".").toDoubleOrNull()
                        val note = columns.getOrNull(6)?.trim()?.takeIf { it.isNotEmpty() }

                        if (date == null || type == null || categoryName.isEmpty() || title.isEmpty() || amount == null || amount <= 0.0) {
                            skippedCount++
                            continue
                        }

                        rows.add(
                            ImportedTransactionRow(
                                title = title,
                                amount = amount,
                                type = type,
                                categoryName = categoryName,
                                date = date,
                                note = note
                            )
                        )
                    }
                }
            }

            CsvImportResult(
                importedCount = rows.size,
                skippedCount = skippedCount,
                rows = rows
            )
        }
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
