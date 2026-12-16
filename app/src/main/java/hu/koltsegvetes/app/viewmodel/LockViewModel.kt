package hu.koltsegvetes.app.viewmodel

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Az app zárja. Induláskor, illetve egy percnél hosszabb háttérben töltött idő után zár. */
class LockViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences("security", Context.MODE_PRIVATE)

    private val mutableEnabled = MutableStateFlow(preferences.getBoolean(LOCK_KEY, false))
    val isEnabled: StateFlow<Boolean> = mutableEnabled.asStateFlow()

    private val mutableLocked = MutableStateFlow(mutableEnabled.value)
    val isLocked: StateFlow<Boolean> = mutableLocked.asStateFlow()

    private var leftAt: Long? = null

    fun setEnabled(enabled: Boolean) {
        mutableEnabled.value = enabled
        preferences.edit().putBoolean(LOCK_KEY, enabled).apply()
    }

    fun unlock() {
        mutableLocked.value = false
    }

    fun onBackground() {
        leftAt = SystemClock.elapsedRealtime()
    }

    fun onForeground() {
        val away = leftAt?.let { SystemClock.elapsedRealtime() - it } ?: return
        leftAt = null
        if (mutableEnabled.value && away > GRACE_MILLIS) mutableLocked.value = true
    }

    private companion object {
        const val LOCK_KEY = "lock_enabled"

        /** Fájlválasztás vagy egy gyors átváltás után ne kelljen újra feloldani. */
        const val GRACE_MILLIS = 60_000L
    }
}
