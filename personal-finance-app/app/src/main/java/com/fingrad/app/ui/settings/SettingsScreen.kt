package com.fingrad.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fingrad.app.BuildConfig
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.prefs.AppSettings
import com.fingrad.app.data.prefs.SettingsRepository
import com.fingrad.app.data.prefs.ThemeMode
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.components.ActionButton
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.GroupTitle
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.components.Pick
import com.fingrad.app.ui.components.SectionScreen
import com.fingrad.app.ui.components.Segmented
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.theme.Palette
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CurrencyPicker(selected: Currency, onSelect: (Currency) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Currency.entries.forEach { c -> Pick("${c.symbol} ${c.code}", c == selected, MaterialTheme.colorScheme.primary, { onSelect(c) }) }
    }
}

private fun rateInput(r: Double): String =
    if (r <= 0) "" else String.format(Locale.US, "%.2f", r).trimEnd('0').trimEnd('.').replace('.', ',')

private fun dayOf(s: String, fallback: Int) = (s.toIntOrNull() ?: fallback).coerceIn(1, 31)

@Composable
fun SettingsScreen(settings: AppSettings, actions: FinanceActions, onBack: () -> Unit) {
    var currency by rememberSaveable { mutableStateOf(settings.currency) }
    var salary by rememberSaveable { mutableStateOf(Money.toInput(settings.salary)) }
    var payday by rememberSaveable { mutableStateOf(settings.payday.toString()) }
    var advance by rememberSaveable { mutableStateOf(Money.toInput(settings.advance)) }
    var advanceDay by rememberSaveable { mutableStateOf(settings.advanceDay.toString()) }
    var limit by rememberSaveable { mutableStateOf(Money.toInput(settings.dailyLimit)) }
    var rate by rememberSaveable { mutableStateOf(rateInput(settings.usdRate)) }
    var confirmReset by remember { mutableStateOf(false) }

    fun build(): AppSettings = settings.copy(
        currency = currency,
        salary = Money.parse(salary) ?: 0,
        payday = dayOf(payday, settings.payday),
        advance = Money.parse(advance) ?: 0,
        advanceDay = dayOf(advanceDay, settings.advanceDay),
        dailyLimit = Money.parse(limit) ?: 0,
        usdRate = rate.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
            ?: if (currency != settings.currency) SettingsRepository.defaultUsdRate(currency) else settings.usdRate,
    )

    SectionScreen("Настройки", MaterialTheme.colorScheme.primary, onBack) {
        item { GroupTitle("Валюта") }
        item { Panel { CurrencyPicker(currency) { currency = it } } }
        item { GroupTitle("Доход") }
        item {
            Panel {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AmountField(salary, { salary = it }, "Зарплата", currency, Modifier.weight(1.6f))
                    TextInput(payday, { payday = it.filter(Char::isDigit).take(2) }, "День", Modifier.weight(1f), keyboardType = KeyboardType.Number)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AmountField(advance, { advance = it }, "Аванс", currency, Modifier.weight(1.6f))
                    TextInput(advanceDay, { advanceDay = it.filter(Char::isDigit).take(2) }, "День", Modifier.weight(1f), keyboardType = KeyboardType.Number)
                }
            }
        }
        item { GroupTitle("Карманные расходы") }
        item {
            Panel {
                AmountField(limit, { limit = it }, "Лимит в день", currency, supporting = if (limit.isEmpty()) "Пусто — считается сам" else null)
            }
        }
        item { GroupTitle("Курс доллара") }
        item {
            Panel {
                TextInput(
                    rate, { rate = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12) },
                    "1 $ = ${currency.symbol}",
                    keyboardType = KeyboardType.Decimal,
                )
            }
        }
        item { GroupTitle("Тема") }
        item {
            Segmented(
                listOf("Системная", "Светлая", "Тёмная"),
                settings.theme.ordinal,
                { actions.saveSettings(build().copy(theme = ThemeMode.entries[it])) },
            )
        }
        item {
            ActionButton(
                "Сохранить",
                MaterialTheme.colorScheme.primary,
                {
                    actions.saveSettings(build())
                    onBack()
                },
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                enabled = build() != settings,
            )
        }
        item {
            ActionButton("Удалить все данные", Palette.Red, { confirmReset = true }, Modifier.fillMaxWidth(), filled = false)
        }
        item {
            Text(
                "mym ${BuildConfig.VERSION_NAME}",
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            "Удалить все данные?",
            "Всё будет удалено без возможности восстановления.",
            "Удалить",
            onConfirm = actions::clearAll,
            onDismiss = { confirmReset = false },
            destructive = true,
        )
    }
}

