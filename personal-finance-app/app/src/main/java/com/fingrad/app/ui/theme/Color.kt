package com.fingrad.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Calm, neutral base with one meaningful accent per section.
 * Money in is green, debt is red/ochre, savings are bank blue, and so on.
 */
object Palette {
    val Income = Color(0xFF1E9E5A)
    val Savings = Color(0xFF2C6BB3)
    val Loans = Color(0xFFC8463D)
    val Debts = Color(0xFFC17D11)
    val Goals = Color(0xFF0F8A9E)
    val Utilities = Color(0xFF4F6D8F)
    val Spending = Color(0xFFE0612E)
    val Birthdays = Color(0xFFD6457A)
    val Planner = Color(0xFF3F4652)
    val Crypto = Color(0xFFE38B12)

    val Red = Color(0xFFD64545)
    val Green = Income
    val Blue = Savings
    val Amber = Color(0xFFE2A400)
    val Ink = Color(0xFF17191C)

    /** Dark header behind the accounts on the home screen. */
    val HeaderLight = Color(0xFF1B1E23)
    val HeaderDark = Color(0xFF1E2024)
}

internal val LightBackground = Color(0xFFF5F5F3)
internal val LightSurface = Color(0xFFFFFFFF)
internal val LightSurfaceVariant = Color(0xFFEFEFEC)
internal val LightOnSurface = Color(0xFF17191C)
internal val LightOnSurfaceVariant = Color(0xFF6E737A)
internal val LightOutline = Color(0xFFDDDDD8)

internal val DarkBackground = Color(0xFF0F1012)
internal val DarkSurface = Color(0xFF1A1B1E)
internal val DarkSurfaceVariant = Color(0xFF26282C)
internal val DarkOnSurface = Color(0xFFF1F2F4)
internal val DarkOnSurfaceVariant = Color(0xFF9CA1A8)
internal val DarkOutline = Color(0xFF34363B)
