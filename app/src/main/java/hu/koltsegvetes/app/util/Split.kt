package hu.koltsegvetes.app.util

import java.io.Serializable
import kotlin.math.roundToLong

/** Egy szétosztott vásárlás egyik része; az összeg még a beírt szöveg. */
data class SplitPart(val categoryId: Long, val amountText: String = "") : Serializable {
    val amount: Double?
        get() = AmountParser.parse(amountText)

    private companion object {
        const val serialVersionUID = 1L
    }
}

/** Ami a részek után a fő kategóriának marad; a hiányzó vagy hibás rész nullának számít. */
fun splitRemainder(total: Double, parts: List<SplitPart>): Double =
    ((total - parts.sumOf { it.amount ?: 0.0 }) * 100).roundToLong() / 100.0

/** Minden résznek van összege, és a fő kategóriának is marad. */
fun isSplitComplete(total: Double, parts: List<SplitPart>): Boolean =
    parts.isNotEmpty() && parts.all { it.amount != null } && splitRemainder(total, parts) > 0
