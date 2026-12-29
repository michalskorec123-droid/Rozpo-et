package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class IconOption(val key: String, val label: String, val icon: ImageVector)

object CategoryVisuals {
    val iconOptions: List<IconOption> = listOf(
        IconOption("shopping_cart", "Potraviny", Icons.Rounded.ShoppingCart),
        IconOption("spa", "Drogéria", Icons.Rounded.Spa),
        IconOption("medication", "Lieky", Icons.Rounded.Medication),
        IconOption("flight_takeoff", "Výlety", Icons.Rounded.FlightTakeoff),
        IconOption("bolt", "Energie", Icons.Rounded.Bolt),
        IconOption("home", "Nájomné", Icons.Rounded.Home),
        IconOption("restaurant", "Reštaurácie", Icons.Rounded.Restaurant),
        IconOption("local_cafe", "Káva", Icons.Rounded.LocalCafe),
        IconOption("directions_car", "Auto / Doprava", Icons.Rounded.DirectionsCar),
        IconOption("phone_android", "Telefón / IT", Icons.Rounded.PhoneAndroid),
        IconOption("checkroom", "Oblečenie", Icons.Rounded.Checkroom),
        IconOption("school", "Vzdelávanie", Icons.Rounded.School),
        IconOption("sports_soccer", "Šport", Icons.Rounded.SportsSoccer),
        IconOption("pets", "Zvieratá", Icons.Rounded.Pets),
        IconOption("card_giftcard", "Darčeky", Icons.Rounded.CardGiftcard),
        IconOption("payments", "Výplata", Icons.Rounded.Payments),
        IconOption("account_balance_wallet", "Peňaženka", Icons.Rounded.AccountBalanceWallet),
        IconOption("savings", "Úspory", Icons.Rounded.Savings),
        IconOption("trending_up", "Príjem", Icons.Rounded.TrendingUp),
        IconOption("category", "Ostatné", Icons.Rounded.Category),
    )

    val colorPaletteHex: List<String> = listOf(
        "#16A34A", // emerald green
        "#0F766E", // deep teal
        "#0891B2", // cyan
        "#0284C7", // sky blue
        "#7C3AED", // violet
        "#C026D3", // magenta
        "#DC2626", // crimson
        "#C84B31", // terracotta
        "#D97706", // amber gold
        "#4D7C0F", // olive
        "#1E293B", // dark slate
        "#64748B", // neutral slate
    )

    fun iconForKey(key: String): ImageVector =
        iconOptions.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Category

    fun colorFromHex(hex: String): Color {
        val cleaned = hex.trim()
        return try {
            Color(android.graphics.Color.parseColor(cleaned))
        } catch (_: Exception) {
            Color(0xFF64748B)
        }
    }

    fun intColorFromHex(hex: String): Int {
        return try {
            android.graphics.Color.parseColor(hex.trim())
        } catch (_: Exception) {
            android.graphics.Color.parseColor("#64748B")
        }
    }
}
