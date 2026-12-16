package hu.koltsegvetes.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.koltsegvetes.app.data.local.CategoryEntity

/** A [key] kerül az adatbázisba és a mentésbe, ezért a meglévőket ne nevezd át. */
class CategoryIcon(val key: String, val label: String, val image: ImageVector)

object CategoryIcons {
    private val default = CategoryIcon("category", "Általános", Icons.Default.Category)

    // Csak az első használatkor jön létre, mert sok ikont tölt be
    val all: List<CategoryIcon> by lazy {
        listOf(
            default,
            CategoryIcon("home", "Otthon", Icons.Default.Home),
            CategoryIcon("apartment", "Társasház", Icons.Default.Apartment),
            CategoryIcon("lightbulb", "Villany", Icons.Default.Lightbulb),
            CategoryIcon("fire", "Gáz, fűtés", Icons.Default.LocalFireDepartment),
            CategoryIcon("water", "Víz", Icons.Default.WaterDrop),
            CategoryIcon("wifi", "Internet", Icons.Default.Wifi),
            CategoryIcon("phone", "Telefon", Icons.Default.Smartphone),
            CategoryIcon("tv", "Tévé", Icons.Default.Tv),
            CategoryIcon("computer", "Számítógép", Icons.Default.Computer),
            CategoryIcon("truck", "Szállítás", Icons.Default.LocalShipping),
            CategoryIcon("recycling", "Hulladék", Icons.Default.Recycling),
            CategoryIcon("cart", "Bevásárlás", Icons.Default.ShoppingCart),
            CategoryIcon("bag", "Vásárlás", Icons.Default.LocalMall),
            CategoryIcon("meal", "Meleg étel", Icons.Default.RamenDining),
            CategoryIcon("bread", "Pékáru", Icons.Default.BakeryDining),
            CategoryIcon("pizza", "Pizza", Icons.Default.LocalPizza),
            CategoryIcon("burger", "Gyorsétel", Icons.Default.LunchDining),
            CategoryIcon("fish", "Hal", Icons.Default.SetMeal),
            CategoryIcon("egg", "Tojás", Icons.Default.Egg),
            CategoryIcon("cookie", "Édesség", Icons.Default.Cookie),
            CategoryIcon("icecream", "Fagylalt", Icons.Default.Icecream),
            CategoryIcon("vegetable", "Zöldség", Icons.Default.Grass),
            CategoryIcon("kitchen", "Konyha", Icons.Default.Kitchen),
            CategoryIcon("cutlery", "Étterem", Icons.Default.Flatware),
            CategoryIcon("oil", "Olaj", Icons.Default.OilBarrel),
            CategoryIcon("drink", "Üdítő", Icons.Default.LocalDrink),
            CategoryIcon("coffee", "Kávé", Icons.Default.Coffee),
            CategoryIcon("wine", "Bor", Icons.Default.WineBar),
            CategoryIcon("cocktail", "Koktél", Icons.Default.LocalBar),
            CategoryIcon("soap", "Tisztálkodás", Icons.Default.Soap),
            CategoryIcon("shower", "Zuhany", Icons.Default.Shower),
            CategoryIcon("spa", "Szépségápolás", Icons.Default.Spa),
            CategoryIcon("face", "Arcápolás", Icons.Default.Face),
            CategoryIcon("scissors", "Fodrász", Icons.Default.ContentCut),
            CategoryIcon("cleaning", "Takarítás", Icons.Default.CleaningServices),
            CategoryIcon("laundry", "Mosás", Icons.Default.LocalLaundryService),
            CategoryIcon("paper", "Papíráru", Icons.Default.Layers),
            CategoryIcon("clothes", "Ruházat", Icons.Default.Checkroom),
            CategoryIcon("child", "Gyerek", Icons.Default.ChildCare),
            CategoryIcon("baby", "Baba", Icons.Default.BabyChangingStation),
            CategoryIcon("toys", "Játék", Icons.Default.Toys),
            CategoryIcon("pets", "Háziállat", Icons.Default.Pets),
            CategoryIcon("flower", "Virág", Icons.Default.LocalFlorist),
            CategoryIcon("heart", "Szív, vérnyomás", Icons.Default.MonitorHeart),
            CategoryIcon("medicine", "Gyógyszer", Icons.Default.Medication),
            CategoryIcon("hospital", "Orvos", Icons.Default.LocalHospital),
            CategoryIcon("fitness", "Sport", Icons.Default.FitnessCenter),
            CategoryIcon("car", "Autó", Icons.Default.DirectionsCar),
            CategoryIcon("fuel", "Üzemanyag", Icons.Default.LocalGasStation),
            CategoryIcon("bus", "Tömegközlekedés", Icons.Default.DirectionsBus),
            CategoryIcon("travel", "Utazás", Icons.Default.Flight),
            CategoryIcon("movie", "Film", Icons.Default.Movie),
            CategoryIcon("games", "Videójáték", Icons.Default.SportsEsports),
            CategoryIcon("music", "Zene", Icons.Default.MusicNote),
            CategoryIcon("school", "Tanulás", Icons.Default.School),
            CategoryIcon("work", "Munka", Icons.Default.Work),
            CategoryIcon("salary", "Fizetés", Icons.Default.Payments),
            CategoryIcon("savings", "Megtakarítás", Icons.Default.Savings),
            CategoryIcon("bank", "Bank", Icons.Default.AccountBalance),
            CategoryIcon("card", "Bankkártya", Icons.Default.CreditCard),
            CategoryIcon("gift", "Ajándék", Icons.Default.CardGiftcard),
            CategoryIcon("party", "Ünnep", Icons.Default.Celebration),
            CategoryIcon("tools", "Javítás", Icons.Default.Build),
            CategoryIcon("furniture", "Bútor", Icons.Default.Chair),
            CategoryIcon("smoking", "Dohány", Icons.Default.SmokingRooms)
        )
    }

    private val byKey by lazy { all.associateBy { it.key } }

    fun find(key: String?): CategoryIcon = byKey[key] ?: default
}

/** Világos alapon sötét, sötét alapon fehér ikon, hogy mindig jól látsszon. */
fun iconTintOn(background: Color): Color =
    if (background.luminance() > 0.45f) Color(0xFF1F1F1F) else Color.White

/** A kategória színes, kerek jele. */
@Composable
fun CategoryBadge(category: CategoryEntity, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val color = Color(category.colorHex)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = CategoryIcons.find(category.iconKey).image,
            // A kategória neve mindig mellette áll
            contentDescription = null,
            tint = iconTintOn(color),
            modifier = Modifier.size(size * 0.55f)
        )
    }
}
