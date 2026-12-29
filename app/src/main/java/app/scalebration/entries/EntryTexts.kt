package app.scalebration.entries

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.scalebration.R
import app.scalebration.data.Entry
import app.scalebration.data.EntryKind
import app.scalebration.data.MethodType
import app.scalebration.data.Symbol
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

fun formatDate(date: LocalDate): String = date.format(DateFormat)

/** The image, or the symbol if there is none. */
@Composable
fun EntryTile(symbol: Symbol, image: String?, size: Dp = 56.dp) {
    val colors = MaterialTheme.colorScheme
    val images = LocalImageStore.current
    val bitmap by produceState<ImageBitmap?>(null, image) { value = image?.let { images.load(it) } }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 5)).background(colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(loaded, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(
                painterResource(symbol.icon),
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(size * 0.6f),
            )
        }
    }
}

@Composable
fun EntryTile(entry: Entry, size: Dp = 56.dp) = EntryTile(entry.symbol, entry.image, size)

@get:DrawableRes
val Symbol.icon: Int
    get() = when (this) {
        Symbol.BEAN -> R.drawable.ic_bean
        Symbol.CUP -> R.drawable.ic_cup
        Symbol.ESPRESSO_MACHINE -> R.drawable.ic_espresso_machine
        Symbol.COFFEE_MAKER -> R.drawable.ic_coffee_maker
        Symbol.MOKA_POT -> R.drawable.ic_moka_pot
        Symbol.FRENCH_PRESS -> R.drawable.ic_french_press
        Symbol.AEROPRESS -> R.drawable.ic_aeropress
        Symbol.PHIN -> R.drawable.ic_phin
        Symbol.HAND_FILTER -> R.drawable.ic_hand_filter
        Symbol.KETTLE -> R.drawable.ic_kettle
        Symbol.HAND_GRINDER -> R.drawable.ic_hand_grinder
        Symbol.ELECTRIC_GRINDER -> R.drawable.ic_electric_grinder
    }

@get:StringRes
val Symbol.label: Int
    get() = when (this) {
        Symbol.BEAN -> R.string.symbol_bean
        Symbol.CUP -> R.string.symbol_cup
        Symbol.ESPRESSO_MACHINE -> R.string.symbol_espresso_machine
        Symbol.COFFEE_MAKER -> R.string.symbol_coffee_maker
        Symbol.MOKA_POT -> R.string.symbol_moka_pot
        Symbol.FRENCH_PRESS -> R.string.symbol_french_press
        Symbol.AEROPRESS -> R.string.symbol_aeropress
        Symbol.PHIN -> R.string.symbol_phin
        Symbol.HAND_FILTER -> R.string.symbol_hand_filter
        Symbol.KETTLE -> R.string.symbol_kettle
        Symbol.HAND_GRINDER -> R.string.symbol_hand_grinder
        Symbol.ELECTRIC_GRINDER -> R.string.symbol_electric_grinder
    }

@get:StringRes
val MethodType.label: Int
    get() = when (this) {
        MethodType.ESPRESSO -> R.string.type_espresso
        MethodType.POUR_OVER -> R.string.type_pour_over
        MethodType.OTHER -> R.string.type_other
    }

@get:StringRes
val EntryKind.newTitle: Int
    get() = when (this) {
        EntryKind.COFFEE -> R.string.new_coffee
        EntryKind.METHOD -> R.string.new_method
        EntryKind.GRINDER -> R.string.new_grinder
    }

@get:StringRes
val EntryKind.emptyText: Int
    get() = when (this) {
        EntryKind.COFFEE -> R.string.no_coffees
        EntryKind.METHOD -> R.string.no_methods
        EntryKind.GRINDER -> R.string.no_grinders
    }
