package hu.koltsegvetes.app.util

import kotlin.math.roundToLong

/** A beviteli panel számológépe. A kifejezés tizedesvesszőt és az [OPERATORS] jeleit használja. */
object Calculator {
    const val OPERATORS = "÷×−+"
    private const val MAX_LENGTH = 24
    private const val MAX_DIGITS = 10

    /** A megnyomott billentyű utáni kifejezés; az értelmetlen billentyű nem változtat rajta. */
    fun press(expression: String, key: String): String {
        val last = expression.takeLastWhile { it !in OPERATORS }
        return when {
            key.single() in OPERATORS -> when {
                expression.isEmpty() -> expression
                last.isEmpty() -> expression.dropLast(1) + key
                else -> expression.removeSuffix(",") + key
            }
            key == "," -> if (last.isEmpty() || ',' in last) expression else expression + key
            else -> pressDigits(expression, last, key)
        }
    }

    /** Egyszerre három nulla, az ezresek gyors beírásához. */
    fun pressThousand(expression: String): String {
        val last = expression.takeLastWhile { it !in OPERATORS }
        if (last.isEmpty() || last == "0" || ',' in last || last.length + 3 > MAX_DIGITS) return expression
        return if (expression.length + 3 > MAX_LENGTH) expression else expression + "000"
    }

    private fun pressDigits(expression: String, last: String, key: String): String = when {
        expression.length >= MAX_LENGTH -> expression
        last == "0" -> expression.dropLast(1) + key
        ',' in last && last.substringAfter(',').length >= 2 -> expression
        ',' !in last && last.length >= MAX_DIGITS -> expression
        else -> expression + key
    }

    fun hasOperation(expression: String): Boolean = expression.any { it in OPERATORS }

    /** Az eredmény két tizedesre kerekítve; üres kifejezésnél vagy nullával osztásnál null. */
    fun evaluate(expression: String): Double? {
        val trimmed = expression.trimEnd { it in OPERATORS || it == ',' }
        if (trimmed.isEmpty()) return null
        val numbers = trimmed.split(*OPERATORS.toCharArray()).map {
            it.replace(',', '.').toDoubleOrNull() ?: return null
        }
        val operators = trimmed.filter { it in OPERATORS }

        // Előbb a szorzás és az osztás, utána az összeadás és a kivonás
        var total = 0.0
        var current = numbers.first()
        operators.forEachIndexed { index, operator ->
            val next = numbers[index + 1]
            when (operator) {
                '×' -> current *= next
                '÷' -> if (next == 0.0) return null else current /= next
                else -> {
                    total += current
                    current = if (operator == '−') -next else next
                }
            }
        }
        return ((total + current) * 100).roundToLong() / 100.0
    }

    /** Olvasható alak: ezres tagolás és szóköz a műveleti jelek körül. */
    fun display(expression: String): String = buildString {
        val number = StringBuilder()
        fun flush() {
            append(groupThousands(number.toString()))
            number.setLength(0)
        }
        expression.forEach { char ->
            if (char in OPERATORS) {
                flush()
                append(' ').append(char).append(' ')
            } else {
                number.append(char)
            }
        }
        flush()
    }

    fun displayResult(amount: Double): String {
        val text = AmountParser.toInputText(kotlin.math.abs(amount))
        return (if (amount < 0) "−" else "") + groupThousands(text)
    }

    private fun groupThousands(number: String): String {
        val whole = number.substringBefore(',')
        val grouped = whole.reversed().chunked(3).joinToString("\u00A0").reversed()
        return grouped + number.substring(whole.length)
    }
}
