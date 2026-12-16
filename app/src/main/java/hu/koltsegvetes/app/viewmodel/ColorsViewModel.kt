package hu.koltsegvetes.app.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import hu.koltsegvetes.app.ui.theme.ColorSlot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ColorsViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences("colors", Context.MODE_PRIVATE)
    private val mutableColors = MutableStateFlow(load())
    val colors: StateFlow<Map<ColorSlot, Long>> = mutableColors.asStateFlow()

    fun setColor(slot: ColorSlot, argb: Long) {
        mutableColors.value = mutableColors.value + (slot to argb)
        preferences.edit().putLong(slot.key, argb).apply()
    }

    fun reset(slot: ColorSlot) {
        mutableColors.value = mutableColors.value - slot
        preferences.edit().remove(slot.key).apply()
    }

    fun resetAll() {
        mutableColors.value = emptyMap()
        preferences.edit().clear().apply()
    }

    private fun load(): Map<ColorSlot, Long> =
        ColorSlot.entries
            .filter { preferences.contains(it.key) }
            .associateWith { preferences.getLong(it.key, 0L) }
}
