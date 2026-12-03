package com.fingrad.app.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.fingrad.app.data.db.BillEntity

/** A household service. Each one has its own place in the house on the utilities screen. */
enum class UtilityKind(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val category: Category,
    val yearly: Boolean = false,
) {
    COLD_WATER("cold_water", "Холодная вода", Icons.Rounded.WaterDrop, Color(0xFF2F7FD0), Category.UTILITIES),
    HOT_WATER("hot_water", "Горячая вода", Icons.Rounded.Shower, Color(0xFFD5483C), Category.UTILITIES),
    ELECTRICITY("electricity", "Свет", Icons.Rounded.Lightbulb, Color(0xFFE2A400), Category.UTILITIES),
    GAS("gas", "Газ", Icons.Rounded.LocalFireDepartment, Color(0xFFE2702B), Category.UTILITIES),
    HEATING("heating", "Отопление", Icons.Rounded.Thermostat, Color(0xFFA9573D), Category.UTILITIES),
    INTERNET("internet", "Интернет", Icons.Rounded.Wifi, Color(0xFF178F9E), Category.INTERNET),
    PHONE("phone", "Связь", Icons.Rounded.Smartphone, Color(0xFF4A7396), Category.INTERNET),
    GARBAGE("garbage", "Мусор", Icons.Rounded.Delete, Color(0xFF5F7F4C), Category.UTILITIES),
    TAX("tax", "Налог", Icons.Rounded.RequestQuote, Color(0xFF666B73), Category.TAXES, yearly = true),
    HOUSING("housing", "Квартплата", Icons.Rounded.Apartment, Color(0xFF7B5D47), Category.RENT),
    OTHER("other", "Другое", Icons.Rounded.MoreHoriz, Color(0xFF878D96), Category.UTILITIES);

    companion object {
        private val byId = entries.associateBy { it.id }

        /** Kinds that have a hotspot in the house. */
        val house = listOf(COLD_WATER, HOT_WATER, ELECTRICITY, GAS, HEATING, INTERNET, GARBAGE, TAX, HOUSING)

        /** The bill's kind; bills saved before kinds existed are recognised by their title. */
        fun of(bill: BillEntity): UtilityKind {
            byId[bill.kind]?.takeIf { it != OTHER }?.let { return it }
            val t = bill.title.lowercase()
            return when {
                "гор" in t && "вод" in t -> HOT_WATER
                "вод" in t -> COLD_WATER
                "свет" in t || "электр" in t -> ELECTRICITY
                "газ" in t -> GAS
                "отопл" in t || "тепл" in t -> HEATING
                "интернет" in t || "wi-fi" in t || "wifi" in t -> INTERNET
                "связ" in t || "мобил" in t || "телефон" in t -> PHONE
                "мусор" in t -> GARBAGE
                "налог" in t -> TAX
                "квартплат" in t || "аренд" in t || "жиль" in t || "жкх" in t -> HOUSING
                else -> OTHER
            }
        }
    }
}
