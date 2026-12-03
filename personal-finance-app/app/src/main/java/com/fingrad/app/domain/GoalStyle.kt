package com.fingrad.app.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.House
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class GoalIcon(val key: String, val icon: ImageVector, val title: String) {
    SHIELD("shield", Icons.Rounded.Shield, "Подушка"),
    HOUSE("house", Icons.Rounded.House, "Жильё"),
    CAR("car", Icons.Rounded.DirectionsCar, "Авто"),
    PHONE("phone", Icons.Rounded.PhoneIphone, "Телефон"),
    LAPTOP("laptop", Icons.Rounded.Laptop, "Техника"),
    TRAVEL("travel", Icons.Rounded.Flight, "Отпуск"),
    EDUCATION("education", Icons.Rounded.School, "Учёба"),
    GIFT("gift", Icons.Rounded.CardGiftcard, "Подарок"),
    RING("ring", Icons.Rounded.Diamond, "Свадьба"),
    BIKE("bike", Icons.Rounded.TwoWheeler, "Мото"),
    GAME("game", Icons.Rounded.SportsEsports, "Хобби"),
    STAR("star", Icons.Rounded.Star, "Мечта");

    companion object {
        fun of(key: String): GoalIcon = entries.firstOrNull { it.key == key } ?: STAR
    }
}

object GoalColors {
    val all = listOf(
        Color(0xFF2F6BFF), Color(0xFFFF7A00), Color(0xFF00BFA6), Color(0xFF7B5CFF),
        Color(0xFFFF4FA3), Color(0xFF16C47F), Color(0xFFFFB300), Color(0xFF12C2E9), Color(0xFFFF4D5E),
    )

    fun of(index: Int): Color = all[((index % all.size) + all.size) % all.size]
}

/** Popular coins with CoinGecko ids and brand colours. */
data class CoinPreset(val symbol: String, val name: String, val coinId: String, val color: Color)

object Coins {
    val presets = listOf(
        CoinPreset("BTC", "Bitcoin", "bitcoin", Color(0xFFF7931A)),
        CoinPreset("ETH", "Ethereum", "ethereum", Color(0xFF627EEA)),
        CoinPreset("USDT", "Tether", "tether", Color(0xFF26A17B)),
        CoinPreset("BNB", "BNB", "binancecoin", Color(0xFFF3BA2F)),
        CoinPreset("SOL", "Solana", "solana", Color(0xFF9945FF)),
        CoinPreset("TON", "Toncoin", "the-open-network", Color(0xFF0098EA)),
        CoinPreset("XRP", "XRP", "ripple", Color(0xFF23292F)),
        CoinPreset("USDC", "USD Coin", "usd-coin", Color(0xFF2775CA)),
        CoinPreset("DOGE", "Dogecoin", "dogecoin", Color(0xFFC2A633)),
        CoinPreset("TRX", "TRON", "tron", Color(0xFFEB0029)),
        CoinPreset("ADA", "Cardano", "cardano", Color(0xFF0033AD)),
        CoinPreset("LTC", "Litecoin", "litecoin", Color(0xFF345D9D)),
    )

    private val fallback = listOf(
        Color(0xFF7B5CFF), Color(0xFF00BFA6), Color(0xFFFF7A00), Color(0xFFFF4FA3), Color(0xFF2F6BFF),
    )

    fun colorFor(symbol: String): Color =
        presets.firstOrNull { it.symbol.equals(symbol, ignoreCase = true) }?.color
            ?: fallback[(symbol.hashCode() and 0x7fffffff) % fallback.size]
}
