package hu.koltsegvetes.app.util

import java.math.BigDecimal
import java.math.RoundingMode

/** Forintösszegek beolvasása magyar írásmód szerint. */
object AmountParser {

    private val groupedOnly = Regex("""[1-9]\d{0,2}([.,])\d{3}(\1\d{3})*""")
    private val simpleNumber = Regex("""\d+([.,]\d+)?""")
    private val groupedWithDecimals = Regex("""[1-9]\d{0,2}(\.\d{3})+,\d+|[1-9]\d{0,2}(,\d{3})+\.\d+""")

    /**
     * Elfogadja: "12500", "12 500", "12.500", "12,500", "12.500,50", "12,5", "12 500 Ft".
     * Pontosan három számjegy a pont vagy vessző után ezres tagolásnak számít.
     * Érvénytelen vagy nem pozitív értéknél null.
     */
    fun parse(text: String): Double? {
        val cleaned = text
            .filterNot { it.isWhitespace() || it == ' ' || it == ' ' }
            .removeSuffixIgnoreCase("ft")

        val normalized = when {
            groupedOnly.matches(cleaned) -> cleaned.filter { it.isDigit() }
            groupedWithDecimals.matches(cleaned) -> {
                val decimalIndex = cleaned.indexOfLast { it == '.' || it == ',' }
                cleaned.substring(0, decimalIndex).filter { it.isDigit() } +
                    "." + cleaned.substring(decimalIndex + 1)
            }
            simpleNumber.matches(cleaned) -> cleaned.replace(',', '.')
            else -> return null
        }
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
    }

    /** Szerkesztőmezőbe írható alak, amelyet a [parse] ugyanarra az értékre olvas vissza. */
    fun toInputText(amount: Double): String =
        BigDecimal.valueOf(amount)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
            .replace('.', ',')

    private fun String.removeSuffixIgnoreCase(suffix: String): String =
        if (endsWith(suffix, ignoreCase = true)) dropLast(suffix.length) else this
}
