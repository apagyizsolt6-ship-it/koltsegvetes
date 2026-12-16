package hu.koltsegvetes.app

import hu.koltsegvetes.app.util.AmountParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountParserTest {

    @Test
    fun acceptsHungarianFormats() {
        mapOf(
            "12500" to 12500.0,
            "12 500" to 12500.0,
            "12 500 Ft" to 12500.0,
            "12.500" to 12500.0,
            "12,500" to 12500.0,
            "1.250.000" to 1250000.0,
            "12.500,50" to 12500.5,
            "12,500.50" to 12500.5,
            "12,5" to 12.5,
            "0.500" to 0.5
        ).forEach { (text, expected) ->
            assertEquals(text, expected, AmountParser.parse(text)!!, 0.0)
        }
    }

    @Test
    fun rejectsInvalidInput() {
        listOf("", " ", "0", "-5", "abc", "1.2.3", "12.50,5,5", "NaN", "Infinity", "1e5", "12.").forEach {
            assertNull(it, AmountParser.parse(it))
        }
    }

    @Test
    fun inputTextReadsBackUnchanged() {
        listOf(120000.0, 12.5, 99.99, 1.0E7, 1234567.0).forEach {
            assertEquals(it, AmountParser.parse(AmountParser.toInputText(it))!!, 0.0)
        }
    }
}
