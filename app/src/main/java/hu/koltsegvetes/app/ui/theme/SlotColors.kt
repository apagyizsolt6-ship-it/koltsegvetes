package hu.koltsegvetes.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance

/** Külön színezhető felületek. A [key] a beállítások közé kerül, ne nevezd át. */
enum class ColorSlot(val key: String, val label: String, val where: String) {
    DAY_HEADER("day_header", "Napi fejléc", "Tételek lap"),
    ITEM_CARD("item_card", "Tételek kártyái", "Tételek lap, Ismétlődő tételek"),
    INFO_CARD("info_card", "Összegző dobozok", "Tételek, Keretek és Statisztika lap"),
    BALANCE_CARD("balance_card", "Teljes egyenleg kártyája", "Kategóriák lap"),
    PERIOD_BAR("period_bar", "Időszakválasztó sáv", "Minden lap"),
    ADD_BUTTON("add_button", "Plusz gomb", "Tételek lap"),
    BOTTOM_BAR("bottom_bar", "Alsó menüsor", "Minden lap")
}

/** A felhasználó által beállított színek; ami hiányzik, az az alapszínt kapja. */
val LocalSlotColors = staticCompositionLocalOf { emptyMap<ColorSlot, Long>() }

@Composable
fun slotColor(slot: ColorSlot): Color =
    LocalSlotColors.current[slot]?.let { Color(it) } ?: defaultSlotColor(slot)

@Composable
fun defaultSlotColor(slot: ColorSlot): Color {
    val scheme = MaterialTheme.colorScheme
    return when (slot) {
        ColorSlot.DAY_HEADER ->
            if (scheme.surface.luminance() < 0.5f) Color(0xFF2E6B34) else Color(0xFFA5D6A7)
        ColorSlot.ITEM_CARD, ColorSlot.INFO_CARD -> scheme.surfaceContainerHighest
        ColorSlot.BALANCE_CARD, ColorSlot.ADD_BUTTON -> scheme.primaryContainer
        ColorSlot.PERIOD_BAR -> scheme.surfaceVariant.copy(alpha = 0.6f).compositeOver(scheme.surface)
        ColorSlot.BOTTOM_BAR -> scheme.surfaceContainer
    }
}

/** Fekete vagy fehér felirat közül az, amelyik a [background] színen jobban olvasható. */
fun readableOn(background: Color): Color =
    if (background.luminance() > 0.2f) Color(0xFF1F1F1F) else Color.White

/**
 * Egy színezhető felület. Egyedi háttérnél a rajta lévő feliratok és jelek színe is a
 * háttérhez igazodik, így bármilyen beállítás mellett olvashatók maradnak.
 */
@Composable
fun SlotSurface(slot: ColorSlot, content: @Composable (background: Color) -> Unit) {
    val background = slotColor(slot)
    val isDefault = slot !in LocalSlotColors.current
    if (isDefault && slot != ColorSlot.DAY_HEADER) {
        content(background)
        return
    }
    val onBackground = readableOn(background)
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = onBackground,
            error = onBackground,
            onSurface = onBackground,
            onSurfaceVariant = onBackground,
            onPrimaryContainer = onBackground
        )
    ) {
        CompositionLocalProvider(LocalContentColor provides onBackground) {
            content(background)
        }
    }
}
