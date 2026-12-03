package com.fingrad.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.House
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.fingrad.app.ui.theme.Palette

/** The app's sections: one colour and one icon each, used everywhere the section appears. */
enum class Section(val route: String, val title: String, val short: String, val icon: ImageVector, val color: Color) {
    INCOME("income", "Доход", "Доход", Icons.Rounded.Payments, Palette.Income),
    SAVINGS("savings", "Накопления", "Накопления", Icons.Rounded.Savings, Palette.Savings),
    LOANS("loans", "Кредиты", "Кредиты", Icons.Rounded.AccountBalance, Palette.Loans),
    DEBTS("debts", "Долги", "Долги", Icons.Rounded.Handshake, Palette.Debts),
    GOALS("goals", "Цели", "Цели", Icons.Rounded.Flag, Palette.Goals),
    UTILITIES("utilities", "Коммуналка", "Коммуналка", Icons.Rounded.House, Palette.Utilities),
    SPENDING("spending", "Карманные расходы", "Карманные", Icons.Rounded.ShoppingBag, Palette.Spending),
    BIRTHDAYS("birthdays", "Дни рождения", "Дни рождения", Icons.Rounded.Cake, Palette.Birthdays),
    PLANNER("planner", "Планер", "Планер", Icons.AutoMirrored.Rounded.EventNote, Palette.Planner),
}
