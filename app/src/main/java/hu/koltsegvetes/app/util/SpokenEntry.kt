package hu.koltsegvetes.app.util

import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionType

/** Egy bemondott tételből felismert adatok; ami nem hangzott el, az null vagy üres. */
data class SpokenEntry(
    val amount: Double?,
    val type: TransactionType?,
    val categoryId: Long?,
    val note: String,
    /** Hány nappal ezelőtti: ma 0, tegnap 1, tegnapelőtt 2. */
    val daysAgo: Int?
)

/** Például: "kenyér kilencszáz", "tegnap kaja tej 450 forint", "fizetés 400 ezer". */
object SpokenEntryParser {
    private val days = mapOf("ma" to 0, "tegnap" to 1, "tegnapelott" to 2)
    private val types = mapOf("kiadas" to TransactionType.EXPENSE, "bevetel" to TransactionType.INCOME)
    private val articles = setOf("a", "az")

    /**
     * A hangfelismerő több változatot is adhat, ebből a legteljesebb nyer. A
     * [noteCategories] a korábbi megjegyzések egyszerűsített alakját köti kategóriához.
     */
    fun parseBest(
        variants: List<String>,
        categories: List<CategoryEntity>,
        noteCategories: Map<String, Long>
    ): SpokenEntry? = variants
        .map { parse(it, categories, noteCategories) }
        .maxByOrNull { (if (it.amount != null) 2 else 0) + (if (it.categoryId != null) 1 else 0) }

    fun parse(
        text: String,
        categories: List<CategoryEntity>,
        noteCategories: Map<String, Long> = emptyMap()
    ): SpokenEntry {
        val words = text.split(Regex("\\s+")).map { it.trim(',', '.', '!', '?', ';', ':') }.filter { it.isNotEmpty() }
        val amount = SpokenNumbers.findAmount(words)
        val rest = words.filterIndexed { index, _ -> amount == null || index !in amount.range }.toMutableList()

        val day = rest.firstOrNull { it.simplified() in days }
        if (day != null) rest.remove(day)

        val match = findCategory(rest, categories)
        val matched = match?.first
        val spokenType = rest.withIndex().firstOrNull { (index, word) ->
            word.simplified() in types && (match == null || index !in match.second)
        }
        val note = rest
            .filterIndexed { index, word ->
                (match == null || index !in match.second) &&
                    index != spokenType?.index &&
                    word.simplified() !in articles
            }
            .joinToString(" ")

        // Kategória híján a korábban ugyanígy megjegyzett tétel kategóriája jó eséllyel talál
        val remembered = noteCategories[note.simplified()]
        val category = matched ?: categories.firstOrNull { it.id == remembered }
        return SpokenEntry(
            amount = amount?.value,
            type = category?.type ?: spokenType?.let { types[it.value.simplified()] },
            categoryId = category?.id,
            note = note,
            daysAgo = day?.let { days[it.simplified()] }
        )
    }

    /** A leghosszabb elhangzott kategórianév és a szavainak helye; a ragozott alak is jó. */
    private fun findCategory(
        words: List<String>,
        categories: List<CategoryEntity>
    ): Pair<CategoryEntity, IntRange>? {
        val spoken = words.map { it.simplified() }
        return categories
            .flatMap { category ->
                // Az "Autó / Üzemanyag" bármelyik fele elég
                category.name.split('/', ',').plus(category.name).map { category to it.simplified().wordsOf() }
            }
            .filter { (_, name) -> name.isNotEmpty() }
            .sortedByDescending { (_, name) -> name.sumOf { it.length } }
            .firstNotNullOfOrNull { (category, name) ->
                (0..spoken.size - name.size)
                    .firstOrNull { start -> name.indices.all { sameWord(spoken[start + it], name[it]) } }
                    ?.let { start -> category to (start until start + name.size) }
            }
    }

    private fun sameWord(spoken: String, name: String): Boolean =
        spoken == name || (name.length >= 4 && spoken.startsWith(name) && spoken.length <= name.length + 3)

    private fun String.wordsOf(): List<String> = split(' ').filter { it.isNotEmpty() }
}

/** Számjeggyel vagy betűvel mondott magyar számok. */
internal object SpokenNumbers {
    class Amount(val value: Double, val range: IntRange)

    private val units = mapOf(
        "egy" to 1, "ketto" to 2, "ket" to 2, "harom" to 3, "negy" to 4, "ot" to 5,
        "hat" to 6, "het" to 7, "nyolc" to 8, "kilenc" to 9
    )
    private val tens = mapOf(
        "tizen" to 10, "tiz" to 10, "huszon" to 20, "husz" to 20, "harminc" to 30, "negyven" to 40,
        "otven" to 50, "hatvan" to 60, "hetven" to 70, "nyolcvan" to 80, "kilencven" to 90
    )
    private val scales = listOf("millio" to 1_000_000.0, "ezer" to 1_000.0, "szaz" to 100.0)

    /** A forint előtti szám, ennek híján az utolsó: "2 liter tej 960" esetén a 960. */
    fun findAmount(words: List<String>): Amount? {
        val found = mutableListOf<Amount>()
        var withCurrency: Amount? = null
        var index = 0
        while (index < words.size) {
            val number = numberAt(words, index)
            if (number == null) {
                index++
                continue
            }
            val next = number.range.last + 1
            if (words.getOrNull(next)?.let(::isCurrency) == true) {
                withCurrency = Amount(number.value, index..next)
                index = next + 1
            } else {
                if (words[number.range.last].simplified().contains(Regex("\\dft"))) withCurrency = number
                found += number
                index = next
            }
        }
        return (withCurrency ?: found.lastOrNull())?.takeIf { it.value > 0 }
    }

    private fun isCurrency(word: String): Boolean =
        word.simplified().let { it.startsWith("forint") || it == "ft" || it.startsWith("ft-") }

    /** Több szóból álló szám is lehet: "12 500", "12 ezer 500", "ezer kétszáz". */
    private fun numberAt(words: List<String>, start: Int): Amount? {
        var value = valueOf(words[start]) ?: return null
        var last = start
        while (last + 1 < words.size) {
            val word = words[last + 1]
            val next = valueOf(word) ?: break
            val plain = word.simplified()
            val isGroup = word.length == 3 && word.all { it.isDigit() }
            val previousIsDigits = words[last].all { it.isDigit() }
            value = when {
                plain.startsWith("millio") && value < 1_000 -> value * 1_000_000 + (next - 1_000_000)
                plain.startsWith("ezer") && value < 1_000 -> value * 1_000 + (next - 1_000)
                isGroup && previousIsDigits && value < 1_000_000 && words[last].length <= 3 -> value * 1_000 + next
                value >= 1_000_000 && value % 1_000_000 == 0.0 && next < 1_000_000 -> value + next
                value >= 1_000 && value % 1_000 == 0.0 && next < 1_000 && !previousIsDigits -> value + next
                value >= 100 && value % 100 == 0.0 && next < 100 && !previousIsDigits -> value + next
                else -> break
            }
            last++
        }
        return Amount(value, start..last)
    }

    private fun valueOf(word: String): Double? {
        AmountParser.parse(word)?.let { return it }
        val plain = word.simplified().removeSuffix("-ert").replace("-", "")
        if (plain == "masfel") return 1.5
        return if (plain.isEmpty()) null else spelled(plain)
    }

    private fun spelled(word: String): Double? {
        if (word.isEmpty()) return 0.0
        scales.forEach { (name, scale) ->
            val at = word.indexOf(name)
            if (at >= 0) {
                val multiplier = if (at == 0) 1.0 else spelled(word.substring(0, at)) ?: return null
                val remainder = spelled(word.substring(at + name.length)) ?: return null
                return if (remainder < scale) multiplier * scale + remainder else null
            }
        }
        units[word]?.let { return it.toDouble() }
        tens.forEach { (name, value) ->
            if (word == name) return value.toDouble()
            if (word.startsWith(name)) units[word.removePrefix(name)]?.let { return (value + it).toDouble() }
        }
        return word.toDoubleOrNull()
    }
}
