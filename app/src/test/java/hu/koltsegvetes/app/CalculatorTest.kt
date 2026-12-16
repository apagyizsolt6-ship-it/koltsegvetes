package hu.koltsegvetes.app

import hu.koltsegvetes.app.util.Calculator
import hu.koltsegvetes.app.util.Period
import hu.koltsegvetes.app.util.PeriodType
import hu.koltsegvetes.app.util.remainingDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar

class CalculatorTest {

    private fun type(keys: String, start: String = "") =
        keys.fold(start) { expression, key -> Calculator.press(expression, key.toString()) }

    @Test
    fun evaluatesWithPrecedence() {
        mapOf(
            "12500+3400" to 15900.0,
            "2+3×4" to 14.0,
            "100−20÷4−5" to 90.0,
            "10÷4" to 2.5,
            "12,5×2" to 25.0,
            "500+" to 500.0,
            "5−8" to -3.0,
            "10÷3" to 3.33
        ).forEach { (expression, expected) ->
            assertEquals(expression, expected, Calculator.evaluate(expression)!!, 0.0)
        }
    }

    @Test
    fun emptyOrInvalidHasNoResult() {
        assertNull(Calculator.evaluate(""))
        assertNull(Calculator.evaluate("5÷0"))
    }

    @Test
    fun keysKeepTheExpressionValid() {
        assertEquals("", type("+"))
        assertEquals("", type(","))
        assertEquals("5×", type("5+×"))
        assertEquals("5,25", type("5,,257"))
        assertEquals("7", type("07"))
        assertEquals("5+3", type("5,+3"))
        assertEquals("1234567890", type("12345678901"))
    }

    @Test
    fun thousandKeyNeedsANumber() {
        assertEquals("", Calculator.pressThousand(""))
        assertEquals("0", Calculator.pressThousand("0"))
        assertEquals("12000", Calculator.pressThousand("12"))
        assertEquals("5+", Calculator.pressThousand("5+"))
        assertEquals("1,5", Calculator.pressThousand("1,5"))
    }

    @Test
    fun displaysGroupedNumbers() {
        assertEquals("12 500 + 3 400,5", Calculator.display("12500+3400,5"))
        assertEquals("1 000 000", Calculator.displayResult(1_000_000.0))
        assertEquals("−2,5", Calculator.displayResult(-2.5))
    }

    @Test
    fun remainingDaysIncludeToday() {
        val now = GregorianCalendar(2026, Calendar.DECEMBER, 16, 18, 0).timeInMillis
        val december = Period.of(PeriodType.MONTH, now)
        assertEquals(16, remainingDays(december, now))
        assertEquals(1, remainingDays(december, december.end - 1))
        assertNull(remainingDays(december.shifted(-1), now))
    }
}
