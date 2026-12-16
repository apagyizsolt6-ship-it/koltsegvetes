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

fun formatDate(timestamp: Long): String =
    SimpleDateFormat("yyyy.MM.dd.", hungarian).format(Date(timestamp))
