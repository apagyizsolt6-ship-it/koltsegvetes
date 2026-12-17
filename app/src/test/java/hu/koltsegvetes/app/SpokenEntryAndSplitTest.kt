package hu.koltsegvetes.app

import hu.koltsegvetes.app.data.local.CategoryEntity
import hu.koltsegvetes.app.data.local.TransactionType
import hu.koltsegvetes.app.util.SplitPart
import hu.koltsegvetes.app.util.SpokenEntry
import hu.koltsegvetes.app.util.SpokenEntryParser
import hu.koltsegvetes.app.util.isSplitComplete
import hu.koltsegvetes.app.util.splitRemainder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpokenEntryAndSplitTest {

    private val categories = listOf(
        CategoryEntity(1, "Kenyér", 0, TransactionType.EXPENSE),
        CategoryEntity(2, "Kaja", 0, TransactionType.EXPENSE),
        CategoryEntity(3, "Fizetés", 0, TransactionType.INCOME),
        CategoryEntity(4, "Közlekedés / Üzemanyag", 0, TransactionType.EXPENSE),
        CategoryEntity(5, "Egyéb kiadás", 0, TransactionType.EXPENSE)
    )

    private fun parse(text: String, notes: Map<String, Long> = emptyMap()): SpokenEntry =
        SpokenEntryParser.parse(text, categories, notes)

    @Test
    fun spokenAndWrittenNumbers() {
        val expected = mapOf(
            "kenyér kilencszáz" to 900.0,
            "kenyér 900" to 900.0,
            "kenyér 900 Ft." to 900.0,
            "kenyér 900Ft" to 900.0,
            "kenyér 1.200 forint" to 1_200.0,
            "kenyér 12 500" to 12_500.0,
            "kenyér 12 ezer 500" to 12_500.0,
            "kenyér tizenkétezer-ötszáz" to 12_500.0,
            "kenyér ezer kétszáz" to 1_200.0,
            "kenyér ezerkétszázötven" to 1_250.0,
            "kenyér kétszáz ötven" to 250.0,
            "kenyér huszonöt ezer" to 25_000.0,
            "kenyér 25 ezer" to 25_000.0,
            "kenyér másfél ezer" to 1_500.0,
            "kenyér 2 millió" to 2_000_000.0,
            "kenyér 1 250 000 forint" to 1_250_000.0,
            "kenyér kilencvenkilenc" to 99.0
        )
        expected.forEach { (text, amount) -> assertEquals(text, amount, parse(text).amount) }
        expected.forEach { (text, _) -> assertEquals(text, "", parse(text).note) }
    }

    @Test
    fun quantityIsNotTheAmount() {
        val entry = parse("kaja 2 liter tej 960")
        assertEquals(960.0, entry.amount)
        assertEquals("2 liter tej", entry.note)
        assertEquals(2L, entry.categoryId)
        assertEquals(900.0, parse("900 forint kenyér 2 darab").amount)
    }

    @Test
    fun categoryTypeAndDay() {
        val entry = parse("Tegnap kenyérre 900 forint")
        assertEquals(1L, entry.categoryId)
        assertEquals(1, entry.daysAgo)
        assertEquals("", entry.note)
        assertEquals(TransactionType.INCOME, parse("fizetés 400 ezer").type)
        assertEquals(4L, parse("üzemanyag húszezer").categoryId)
        assertEquals(5L, parse("egyéb kiadás 500").categoryId)
        assertEquals(TransactionType.INCOME, parse("bevétel 500 találtam").type)
    }

    @Test
    fun unknownWordBecomesNoteAndRemembersCategory() {
        val unknown = parse("Tej 450")
        assertNull(unknown.categoryId)
        assertEquals("Tej", unknown.note)
        assertEquals(2L, parse("Tej 450", mapOf("tej" to 2L)).categoryId)
        assertNull(parse("kenyér").amount)
    }

    @Test
    fun mostCompleteVariantWins() {
        val best = SpokenEntryParser.parseBest(listOf("kenyér", "kenyér 900"), categories, emptyMap())
        assertEquals(900.0, best?.amount)
    }

    @Test
    fun splitLeavesTheRestToTheMainCategory() {
        val parts = listOf(SplitPart(1, "4 000"), SplitPart(2, "1500,5"))
        assertEquals(6_499.5, splitRemainder(12_000.0, parts), 0.0)
        assertTrue(isSplitComplete(12_000.0, parts))
        assertFalse(isSplitComplete(12_000.0, parts + SplitPart(4)))
        assertFalse(isSplitComplete(5_500.5, parts))
        assertFalse(isSplitComplete(12_000.0, emptyList()))
    }
}
