package hu.koltsegvetes.app.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val hungarian = Locale("hu", "HU")

fun formatCurrency(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(hungarian)
    format.maximumFractionDigits = 0
    return format.format(amount)
}

/** Pozitív összegnél is kiírja az előjelet. */
fun formatSigned(amount: Double): String =
    if (amount > 0) "+${formatCurrency(amount)}" else formatCurrency(amount)

fun formatDate(timestamp: Long): String =
    SimpleDateFormat("yyyy.MM.dd.", hungarian).format(Date(timestamp))
