package com.fingrad.app.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Transaction categories.
 * [transfer] categories move money between pockets (debts, loan disbursement) and are excluded from
 * income/expense analytics, but they still change the free balance.
 */
enum class Category(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val income: Boolean,
    val transfer: Boolean = false,
    val pickable: Boolean = true,
) {
    // Expenses
    BREAKFAST("breakfast", "Завтрак", Icons.Rounded.FreeBreakfast, Color(0xFFE9A23B), false),
    LUNCH("lunch", "Обед", Icons.Rounded.LunchDining, Color(0xFFE0782F), false),
    DINNER("dinner", "Ужин", Icons.Rounded.DinnerDining, Color(0xFFC4553D), false),
    CAFE("cafe", "Кафе и кофе", Icons.Rounded.LocalCafe, Color(0xFF8A6450), false),
    GROCERIES("groceries", "Продукты", Icons.Rounded.ShoppingCart, Color(0xFF3E9257), false),
    TAXI("taxi", "Такси", Icons.Rounded.LocalTaxi, Color(0xFFE3B21C), false),
    TRANSPORT("transport", "Транспорт", Icons.Rounded.DirectionsBus, Color(0xFF3B76B8), false),
    FUEL("fuel", "Топливо", Icons.Rounded.LocalGasStation, Color(0xFF5D6B7D), false),
    UTILITIES("utilities", "Коммунальные", Icons.Rounded.Bolt, Color(0xFF4F6D8F), false),
    INTERNET("internet", "Связь и интернет", Icons.Rounded.Wifi, Color(0xFF178F9E), false),
    RENT("rent", "Жильё", Icons.Rounded.Apartment, Color(0xFF7B5D47), false),
    HEALTH("health", "Здоровье", Icons.Rounded.MedicalServices, Color(0xFFC94F5E), false),
    CLOTHES("clothes", "Одежда", Icons.Rounded.Checkroom, Color(0xFF8E5B8C), false),
    FUN("fun", "Развлечения", Icons.Rounded.SportsEsports, Color(0xFF5A6FB0), false),
    SUBSCRIPTIONS("subscriptions", "Подписки", Icons.Rounded.Subscriptions, Color(0xFFB14E6E), false),
    GIFTS("gifts", "Подарки", Icons.Rounded.CardGiftcard, Color(0xFFD6457A), false),
    EDUCATION("education", "Обучение", Icons.Rounded.School, Color(0xFF3D6FA8), false),
    HOME("home", "Дом и быт", Icons.Rounded.Chair, Color(0xFF9A7452), false),
    BEAUTY("beauty", "Красота", Icons.Rounded.Spa, Color(0xFFC2668A), false),
    SPORT("sport", "Спорт", Icons.Rounded.FitnessCenter, Color(0xFF2E8B7A), false),
    TRAVEL("travel", "Путешествия", Icons.Rounded.Flight, Color(0xFF2A8FAE), false),
    KIDS("kids", "Дети", Icons.Rounded.ChildCare, Color(0xFFDA8A35), false),
    PETS("pets", "Питомцы", Icons.Rounded.Pets, Color(0xFF8D6E63), false),
    LOAN("loan", "Кредит", Icons.Rounded.AccountBalance, Color(0xFFC8463D), false),
    TAXES("taxes", "Налоги", Icons.Rounded.RequestQuote, Color(0xFF666B73), false),
    OTHER_EXPENSE("other_expense", "Другое", Icons.Rounded.MoreHoriz, Color(0xFF878D96), false),
    GOAL_PURCHASE("goal_purchase", "Покупка мечты", Icons.Rounded.Star, Color(0xFF0F8A9E), false, pickable = false),
    DEBT_LEND("debt_lend", "Дал в долг", Icons.AutoMirrored.Rounded.CallMade, Color(0xFFC17D11), false, transfer = true, pickable = false),
    DEBT_REPAY("debt_repay", "Вернул долг", Icons.Rounded.Handshake, Color(0xFFC17D11), false, transfer = true, pickable = false),

    // Income
    SALARY("salary", "Зарплата", Icons.Rounded.Payments, Color(0xFF1E9E5A), true),
    ADVANCE("advance", "Аванс", Icons.Rounded.Work, Color(0xFF2BAE6B), true),
    BONUS("bonus", "Премия", Icons.Rounded.EmojiEvents, Color(0xFF6DBE45), true),
    FREELANCE("freelance", "Доп. доход", Icons.Rounded.Laptop, Color(0xFF0F7A4A), true),
    GIFT_IN("gift_in", "Подарок", Icons.Rounded.Redeem, Color(0xFF0F7A4A), true),
    CASHBACK("cashback", "Кэшбэк и проценты", Icons.Rounded.Percent, Color(0xFF0F7A4A), true),
    SALE("sale", "Продажа", Icons.Rounded.Sell, Color(0xFF0F7A4A), true),
    OTHER_INCOME("other_income", "Другое", Icons.Rounded.AddCircle, Color(0xFF0F7A4A), true),
    DEBT_BORROW("debt_borrow", "Взял в долг", Icons.AutoMirrored.Rounded.CallReceived, Color(0xFFC17D11), true, transfer = true, pickable = false),
    DEBT_COLLECT("debt_collect", "Мне вернули долг", Icons.Rounded.Handshake, Color(0xFFC17D11), true, transfer = true, pickable = false),
    LOAN_IN("loan_in", "Получен кредит", Icons.Rounded.AccountBalance, Color(0xFFC8463D), true, transfer = true, pickable = false);

    companion object {
        private val byId = entries.associateBy { it.id }
        fun of(id: String): Category = byId[id] ?: OTHER_EXPENSE

        val expensePickable = entries.filter { !it.income && it.pickable }
        val incomePickable = entries.filter { it.income && it.pickable }

        /** Scheduled payments that live in their own sections, not in pocket money. */
        val scheduled = setOf(UTILITIES, INTERNET, RENT, LOAN, TAXES, GOAL_PURCHASE)

        /** Everyday ("pocket") spending categories, most frequent first. */
        val pocket = listOf(
            BREAKFAST, LUNCH, DINNER, CAFE, TAXI, GROCERIES, TRANSPORT, FUEL, CLOTHES, HEALTH,
            FUN, GIFTS, HOME, BEAUTY, SPORT, KIDS, PETS, EDUCATION, TRAVEL, SUBSCRIPTIONS, OTHER_EXPENSE,
        )

        val food = listOf(BREAKFAST, LUNCH, DINNER, CAFE)
    }
}

/** Where a transaction came from. Lets analytics separate everyday spending from scheduled payments. */
object TxSource {
    const val MANUAL = 0
    const val BILL = 1
    const val LOAN = 2
    const val DEBT = 3
    const val GOAL = 4
}
