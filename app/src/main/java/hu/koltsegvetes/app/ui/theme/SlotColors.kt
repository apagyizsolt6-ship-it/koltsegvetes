package hu.koltsegvetes.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Külön színezhető felületek. A [key] a beállítások közé kerül, ne nevezd át. */
enum class ColorSlot(val key: String, val label: String, val where: String) {
    HEADER("header", "Fejléc", "Minden lap teteje"),
    DAY_HEADER("day_header", "Napi fejléc", "Tételek lap"),
    ITEM_CARD("item_card", "Tételek sorai", "Tételek és Ismétlődő tételek"),
    INFO_CARD("info_card", "Összegző sávok", "Kategóriák, Tételek, Keretek és Statisztika"),
    ADD_BUTTON("add_button", "Plusz gomb", "Alsó menüsor közepe"),
    BOTTOM_BAR("bottom_bar", "Alsó menüsor", "Minden lap")
}

/** A felhasználó által beállított színek; ami hiányzik, az a téma színét kapja. */
val LocalSlotColors = staticCompositionLocalOf { emptyMap<ColorSlot, Long>() }

@Composable
fun slotColor(slot: ColorSlot): Color =
    LocalSlotColors.current[slot]?.let { Color(it) } ?: defaultSlotColor(slot)

@Composable
fun defaultSlotColor(slot: ColorSlot): Color = when (slot) {
    ColorSlot.HEADER, ColorSlot.ADD_BUTTON -> Color(LocalAppTheme.current.main)
    ColorSlot.DAY_HEADER -> MaterialTheme.colorScheme.primaryContainer
    ColorSlot.ITEM_CARD, ColorSlot.INFO_CARD -> MaterialTheme.colorScheme.surfaceContainerHighest
    ColorSlot.BOTTOM_BAR -> MaterialTheme.colorScheme.surfaceContainer
}

/** Fekete vagy fehér felirat közül az, amelyik a [background] színen jobban olvasható. */
fun readableOn(background: Color): Color =
    if (background.luminance() > 0.2f) Color(0xFF1F1F1F) else Color.White

/** Igaz, ha a felületen a feliratok a háttérhez igazított egyetlen színt kapják. */
@Composable
fun usesSingleTextColor(slot: ColorSlot): Boolean =
    slot == ColorSlot.HEADER || slot == ColorSlot.DAY_HEADER || slot == ColorSlot.ADD_BUTTON ||
        slot in LocalSlotColors.current

/**
 * Egy színezhető felület. Egyedi háttérnél a rajta lévő feliratok és jelek színe is a
 * háttérhez igazodik, így bármilyen beállítás mellett olvashatók maradnak. Párbeszédablakot
 * és menüt ne nyiss benne, mert azok más hátteret kapnak.
 */
@Composable
fun SlotSurface(slot: ColorSlot, content: @Composable (background: Color) -> Unit) {
    val background = slotColor(slot)
    if (!usesSingleTextColor(slot)) {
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
