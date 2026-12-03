package com.fingrad.app.data.prefs

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fingrad.app.domain.Currency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Immutable
data class AppSettings(
    val onboarded: Boolean = false,
    val userName: String = "",
    val currency: Currency = Currency.UZS,
    /** Monthly salary in minor units. */
    val salary: Long = 0,
    val payday: Int = 10,
    /** Advance (first part of salary), 0 when not used. */
    val advance: Long = 0,
    val advanceDay: Int = 25,
    /** Money the user had when they started using the app. */
    val startBalance: Long = 0,
    /** Manual daily limit, 0 = calculated automatically. */
    val dailyLimit: Long = 0,
    /** How many units of the main currency one US dollar costs. */
    val usdRate: Double = 0.0,
    val theme: ThemeMode = ThemeMode.SYSTEM,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val onboarded = booleanPreferencesKey("onboarded")
        val userName = stringPreferencesKey("user_name")
        val currency = stringPreferencesKey("currency")
        val salary = longPreferencesKey("salary")
        val payday = intPreferencesKey("payday")
        val advance = longPreferencesKey("advance")
        val advanceDay = intPreferencesKey("advance_day")
        val startBalance = longPreferencesKey("start_balance")
        val dailyLimit = longPreferencesKey("daily_limit")
        val usdRate = doublePreferencesKey("usd_rate")
        val theme = stringPreferencesKey("theme")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        val currency = Currency.of(p[Keys.currency])
        AppSettings(
            onboarded = p[Keys.onboarded] ?: false,
            userName = p[Keys.userName] ?: "",
            currency = currency,
            salary = p[Keys.salary] ?: 0,
            payday = p[Keys.payday] ?: 10,
            advance = p[Keys.advance] ?: 0,
            advanceDay = p[Keys.advanceDay] ?: 25,
            startBalance = p[Keys.startBalance] ?: 0,
            dailyLimit = p[Keys.dailyLimit] ?: 0,
            usdRate = p[Keys.usdRate] ?: defaultUsdRate(currency),
            theme = runCatching { ThemeMode.valueOf(p[Keys.theme] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
        )
    }

    suspend fun save(s: AppSettings) {
        context.dataStore.edit { p ->
            p[Keys.onboarded] = s.onboarded
            p[Keys.userName] = s.userName
            p[Keys.currency] = s.currency.code
            p[Keys.salary] = s.salary
            p[Keys.payday] = s.payday
            p[Keys.advance] = s.advance
            p[Keys.advanceDay] = s.advanceDay
            p[Keys.startBalance] = s.startBalance
            p[Keys.dailyLimit] = s.dailyLimit
            p[Keys.usdRate] = s.usdRate
            p[Keys.theme] = s.theme.name
        }
    }

    suspend fun setUsdRate(rate: Double) {
        context.dataStore.edit { it[Keys.usdRate] = rate }
    }

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }

    companion object {
        /** Rough starting rates; the user can refresh them online or edit in settings. */
        fun defaultUsdRate(currency: Currency): Double = when (currency) {
            Currency.UZS -> 12_000.0
            Currency.RUB -> 80.0
            Currency.KZT -> 520.0
            Currency.USD -> 1.0
            Currency.EUR -> 0.86
            Currency.UAH -> 42.0
            Currency.BYN -> 3.0
            Currency.KGS -> 87.0
            Currency.TJS -> 9.3
            Currency.AZN -> 1.7
            Currency.GEL -> 2.7
            Currency.TRY -> 42.0
        }
    }
}
