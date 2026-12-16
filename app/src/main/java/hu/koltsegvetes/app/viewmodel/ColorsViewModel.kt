package hu.koltsegvetes.app.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import hu.koltsegvetes.app.ui.theme.AppTheme
import hu.koltsegvetes.app.ui.theme.ColorSlot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ColorsViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences("colors", Context.MODE_PRIVATE)

    private val mutableTheme = MutableStateFlow(loadTheme())
    val theme: StateFlow<AppTheme> = mutableTheme.asStateFlow()

    private val mutableColors = MutableStateFlow(loadColors())
    val colors: StateFlow<Map<ColorSlot, Long>> = mutableColors.asStateFlow()

    /** Az egész app a téma színeit kapja, ezért az egyenként beállítottak törlődnek. */
    fun selectTheme(theme: AppTheme) {
        mutableTheme.value = theme
        mutableColors.value = emptyMap()
        preferences.edit().clear().putString(THEME_KEY, theme.key).apply()
    }

    fun setColor(slot: ColorSlot, argb: Long) {
        mutableColors.value = mutableColors.value + (slot to argb)
        preferences.edit().putLong(slot.key, argb).apply()
    }

    fun reset(slot: ColorSlot) {
        mutableColors.value = mutableColors.value - slot
        preferences.edit().remove(slot.key).apply()
    }

    private fun loadTheme(): AppTheme {
        val key = preferences.getString(THEME_KEY, null)
        return AppTheme.entries.firstOrNull { it.key == key } ?: AppTheme.PINE
    }

    private fun loadColors(): Map<ColorSlot, Long> =
        ColorSlot.entries
            .filter { preferences.contains(it.key) }
            .associateWith { preferences.getLong(it.key, 0L) }

    private companion object {
        const val THEME_KEY = "theme"
    }
}
