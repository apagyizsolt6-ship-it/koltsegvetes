package hu.koltsegvetes.app

import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import hu.koltsegvetes.app.ui.BudgetApp
import hu.koltsegvetes.app.ui.lock.DeviceAuth
import hu.koltsegvetes.app.ui.lock.LockScreen
import hu.koltsegvetes.app.ui.theme.ColorSlot
import hu.koltsegvetes.app.ui.theme.KoltsegvetesTheme
import hu.koltsegvetes.app.ui.theme.LocalSlotColors
import hu.koltsegvetes.app.ui.theme.readableOn
import hu.koltsegvetes.app.ui.theme.slotColor
import hu.koltsegvetes.app.viewmodel.BudgetViewModel
import hu.koltsegvetes.app.viewmodel.ColorsViewModel
import hu.koltsegvetes.app.viewmodel.LockViewModel
import hu.koltsegvetes.app.viewmodel.SettingsViewModel
import hu.koltsegvetes.app.viewmodel.UpdateViewModel

class MainActivity : FragmentActivity() {
    private val lockViewModel: LockViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deviceAuth = DeviceAuth(this)

        setContent {
            val colorsViewModel: ColorsViewModel = viewModel()
            val theme by colorsViewModel.theme.collectAsStateWithLifecycle()
            val colors by colorsViewModel.colors.collectAsStateWithLifecycle()
            val isLocked by lockViewModel.isLocked.collectAsStateWithLifecycle()
            val isLockEnabled by lockViewModel.isEnabled.collectAsStateWithLifecycle()
            // Zárolás után ugyanoda tér vissza, ahol a felhasználó tartott
            val stateHolder = rememberSaveableStateHolder()

            LaunchedEffect(isLockEnabled) {
                // Zárral a legutóbbi appok listájában se látszódjanak az összegek
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    setRecentsScreenshotEnabled(!isLockEnabled)
                }
            }

            KoltsegvetesTheme(theme) {
                CompositionLocalProvider(LocalSlotColors provides colors) {
                    // A fejléc a rendszer állapotsora alá is benyúlik, az óra ahhoz igazodik
                    val needsDarkIcons = readableOn(slotColor(ColorSlot.HEADER)) != Color.White
                    SideEffect {
                        WindowCompat.getInsetsController(window, window.decorView)
                            .isAppearanceLightStatusBars = needsDarkIcons
                    }
                    Surface {
                        if (isLocked) {
                            LockScreen(onUnlockRequest = { requestUnlock(deviceAuth) })
                        } else {
                            stateHolder.SaveableStateProvider("app") {
                                val budgetViewModel: BudgetViewModel = viewModel()
                                val updateViewModel: UpdateViewModel = viewModel()
                                val settingsViewModel: SettingsViewModel = viewModel()
                                BudgetApp(
                                    viewModel = budgetViewModel,
                                    updateViewModel = updateViewModel,
                                    colorsViewModel = colorsViewModel,
                                    settingsViewModel = settingsViewModel,
                                    lockViewModel = lockViewModel,
                                    deviceAuth = deviceAuth
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lockViewModel.onForeground()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) lockViewModel.onBackground()
    }

    private fun requestUnlock(deviceAuth: DeviceAuth) {
        if (deviceAuth.isAvailable()) {
            deviceAuth.authenticate("Otthoni Költségvetés feloldása", onSuccess = lockViewModel::unlock)
        } else {
            // A telefon képernyőzárát kikapcsolták, így nincs mivel azonosítani; enélkül a
            // felhasználó végleg kizárná magát a saját adataiból
            lockViewModel.setEnabled(false)
            lockViewModel.unlock()
        }
    }
}
