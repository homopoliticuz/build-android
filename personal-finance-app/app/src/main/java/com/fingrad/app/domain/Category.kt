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
    BREAKFAST("breakfast", "Завтрак", Icons.Rounded.FreeBreakfast, Color(0xFFFFB300), false),
    LUNCH("lunch", "Обед", Icons.Rounded.LunchDining, Color(0xFFFF7A00), false),
    DINNER("dinner", "Ужин", Icons.Rounded.DinnerDining, Color(0xFFFF4D5E), false),
    CAFE("cafe", "Кафе и кофе", Icons.Rounded.LocalCafe, Color(0xFFB86B34), false),
    GROCERIES("groceries", "Продукты", Icons.Rounded.ShoppingCart, Color(0xFF16C47F), false),
    TAXI("taxi", "Такси", Icons.Rounded.LocalTaxi, Color(0xFFFFC21A), false),
    TRANSPORT("transport", "Транспорт", Icons.Rounded.DirectionsBus, Color(0xFF2F80ED), false),
    FUEL("fuel", "Топливо", Icons.Rounded.LocalGasStation, Color(0xFF5C6BC0), false),
    UTILITIES("utilities", "Коммунальные", Icons.Rounded.Bolt, Color(0xFF00BFA6), false),
    INTERNET("internet", "Связь и интернет", Icons.Rounded.Wifi, Color(0xFF12C2E9), false),
    RENT("rent", "Жильё", Icons.Rounded.Apartment, Color(0xFF3D5AFE), false),
    HEALTH("health", "Здоровье", Icons.Rounded.MedicalServices, Color(0xFFFF3D71), false),
    CLOTHES("clothes", "Одежда", Icons.Rounded.Checkroom, Color(0xFFD946EF), false),
    FUN("fun", "Развлечения", Icons.Rounded.SportsEsports, Color(0xFF7B5CFF), false),
    SUBSCRIPTIONS("subscriptions", "Подписки", Icons.Rounded.Subscriptions, Color(0xFFE91E63), false),
    GIFTS("gifts", "Подарки", Icons.Rounded.CardGiftcard, Color(0xFFFF6FB5), false),
    EDUCATION("education", "Обучение", Icons.Rounded.School, Color(0xFF1E88E5), false),
    HOME("home", "Дом и быт", Icons.Rounded.Chair, Color(0xFFA47148), false),
    BEAUTY("beauty", "Красота", Icons.Rounded.Spa, Color(0xFFF06292), false),
    SPORT("sport", "Спорт", Icons.Rounded.FitnessCenter, Color(0xFF26A69A), false),
    TRAVEL("travel", "Путешествия", Icons.Rounded.Flight, Color(0xFF00ACC1), false),
    KIDS("kids", "Дети", Icons.Rounded.ChildCare, Color(0xFFFFA726), false),
    PETS("pets", "Питомцы", Icons.Rounded.Pets, Color(0xFF8D6E63), false),
    LOAN("loan", "Кредит", Icons.Rounded.AccountBalance, Color(0xFFEF5350), false),
    OTHER_EXPENSE("other_expense", "Другое", Icons.Rounded.MoreHoriz, Color(0xFF90A4AE), false),
    GOAL_PURCHASE("goal_purchase", "Покупка мечты", Icons.Rounded.Star, Color(0xFFFFB300), false, pickable = false),
    DEBT_LEND("debt_lend", "Дал в долг", Icons.AutoMirrored.Rounded.CallMade, Color(0xFFFF8A65), false, transfer = true, pickable = false),
    DEBT_REPAY("debt_repay", "Вернул долг", Icons.Rounded.Handshake, Color(0xFFFF7043), false, transfer = true, pickable = false),

    // Income
    SALARY("salary", "Зарплата", Icons.Rounded.Payments, Color(0xFF16C47F), true),
    ADVANCE("advance", "Аванс", Icons.Rounded.Work, Color(0xFF00BFA6), true),
    BONUS("bonus", "Премия", Icons.Rounded.EmojiEvents, Color(0xFFFFB300), true),
    FREELANCE("freelance", "Подработка", Icons.Rounded.Laptop, Color(0xFF2F80ED), true),
    GIFT_IN("gift_in", "Подарок", Icons.Rounded.Redeem, Color(0xFFFF6FB5), true),
    CASHBACK("cashback", "Кэшбэк и проценты", Icons.Rounded.Percent, Color(0xFF7B5CFF), true),
    SALE("sale", "Продажа", Icons.Rounded.Sell, Color(0xFFFF7A00), true),
    OTHER_INCOME("other_income", "Другое", Icons.Rounded.AddCircle, Color(0xFF90A4AE), true),
    DEBT_BORROW("debt_borrow", "Взял в долг", Icons.AutoMirrored.Rounded.CallReceived, Color(0xFF26C6DA), true, transfer = true, pickable = false),
    DEBT_COLLECT("debt_collect", "Мне вернули долг", Icons.Rounded.Handshake, Color(0xFF00BFA6), true, transfer = true, pickable = false),
    LOAN_IN("loan_in", "Получен кредит", Icons.Rounded.AccountBalance, Color(0xFF5C6BC0), true, transfer = true, pickable = false);

    companion object {
        private val byId = entries.associateBy { it.id }
        fun of(id: String): Category = byId[id] ?: OTHER_EXPENSE

        val expensePickable = entries.filter { !it.income && it.pickable }
        val incomePickable = entries.filter { it.income && it.pickable }

        /** Categories offered for regular bills. */
        val billCategories = listOf(UTILITIES, INTERNET, RENT, SUBSCRIPTIONS, LOAN, EDUCATION, SPORT, HEALTH, KIDS, OTHER_EXPENSE)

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
