package hu.koltsegvetes.app.util

/** Az [from] helyen álló elemet az [to] helyre teszi, a többi sorrendje nem változik. */
fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (from == to || from !in indices || to !in indices) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

/** Húzás közben hány hellyel került arrébb a sor; fél sornál vált. */
fun draggedSteps(offset: Float, rowHeight: Float): Int =
    if (rowHeight <= 0f) 0 else Math.round(offset / rowHeight)
