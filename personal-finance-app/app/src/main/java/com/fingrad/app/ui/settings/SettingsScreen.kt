package com.fingrad.app.ui.settings

import kotlin.math.roundToInt
import androidx.compose.material3.SliderDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.prefs.AppSettings
import com.fingrad.app.data.prefs.SettingsRepository
import com.fingrad.app.data.prefs.ThemeMode
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.Banner
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.PillToggle
import com.fingrad.app.ui.components.ScreenHeader
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.theme.Palette
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CurrencyPicker(selected: Currency, onSelect: (Currency) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Currency.entries.forEach { c ->
            val active = c == selected
            Text(
                "${c.symbol}  ${c.code}",
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (active) Palette.Blue else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onSelect(c) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
fun DaySlider(label: String, day: Int, onChange: (Int) -> Unit) {
    Column {
        Text("$label: $day числа", fontWeight = FontWeight.Bold)
        // No discrete steps: 30 tick dots on the track look noisy, the value is rounded instead.
        Slider(
            value = day.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(1, 31)) },
            valueRange = 1f..31f,
            colors = SliderDefaults.colors(
                thumbColor = Palette.Blue,
                activeTrackColor = Palette.Blue,
                inactiveTrackColor = Palette.Blue.copy(alpha = 0.16f),
            ),
        )
    }
}

private fun rateInput(r: Double): String =
    if (r <= 0) "" else String.format(Locale.US, "%.2f", r).trimEnd('0').trimEnd('.').replace('.', ',')

@Composable
fun SettingsScreen(settings: AppSettings, actions: FinanceActions, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(settings.userName) }
    var currency by rememberSaveable { mutableStateOf(settings.currency) }
    var salary by rememberSaveable { mutableStateOf(Money.toInput(settings.salary)) }
    var payday by rememberSaveable { mutableStateOf(settings.payday) }
    var advance by rememberSaveable { mutableStateOf(Money.toInput(settings.advance)) }
    var advanceDay by rememberSaveable { mutableStateOf(settings.advanceDay) }
    var start by rememberSaveable { mutableStateOf(Money.toInput(settings.startBalance)) }
    var manualLimit by rememberSaveable { mutableStateOf(settings.dailyLimit > 0) }
    var limit by rememberSaveable { mutableStateOf(Money.toInput(settings.dailyLimit)) }
    var rate by rememberSaveable { mutableStateOf(rateInput(settings.usdRate)) }
    var confirmReset by remember { mutableStateOf(false) }

    fun build(): AppSettings = settings.copy(
        userName = name.trim(),
        currency = currency,
        salary = Money.parse(salary) ?: 0,
        payday = payday,
        advance = Money.parse(advance) ?: 0,
        advanceDay = advanceDay,
        startBalance = Money.parse(start) ?: 0,
        dailyLimit = if (manualLimit) Money.parse(limit) ?: 0 else 0,
        usdRate = rate.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
            ?: if (currency != settings.currency) SettingsRepository.defaultUsdRate(currency) else settings.usdRate,
    )
    val changed = build() != settings

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { ScreenHeader("Настройки", subtitle = "Зарплата, валюта и лимиты", onBack = onBack) }
            item {
                Section("Профиль", Palette.Blue) {
                    TextInput(name, { name = it.take(30) }, "Как к вам обращаться")
                }
            }
            item {
                Section("Валюта", Palette.Purple) {
                    CurrencyPicker(currency) { currency = it }
                }
            }
            item {
                Section("Зарплата", Palette.Green) {
                    AmountField(salary, { salary = it }, "Зарплата в месяц", currency)
                    Spacer(Modifier.height(6.dp))
                    DaySlider("День зарплаты", payday) { payday = it }
                    AmountField(advance, { advance = it }, "Аванс (если есть)", currency)
                    if ((Money.parse(advance) ?: 0) > 0) {
                        Spacer(Modifier.height(6.dp))
                        DaySlider("День аванса", advanceDay) { advanceDay = it }
                    }
                }
            }
            item {
                Section("Баланс и лимит", Palette.Orange) {
                    AmountField(
                        start, { start = it }, "Деньги на старте", currency,
                        supporting = "Сколько было денег, когда вы начали вести учёт",
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Лимит трат на день", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    PillToggle(
                        listOf("Автоматически", "Вручную"),
                        if (manualLimit) 1 else 0,
                        { manualLimit = it == 1 },
                        colors = listOf(Palette.Teal, Palette.Orange),
                    )
                    Spacer(Modifier.height(6.dp))
                    if (manualLimit) {
                        AmountField(limit, { limit = it }, "Сумма в день", currency)
                    } else {
                        Text(
                            "Считаем так: (зарплата + аванс − регулярные платежи − кредиты) делим на оставшиеся дни месяца",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                Section("Курс доллара", Palette.Gold) {
                    TextInput(
                        rate, { rate = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12) },
                        "Сколько ${currency.symbol} стоит 1 $",
                        keyboardType = KeyboardType.Decimal,
                        supporting = "Нужен для пересчёта криптовалюты. Обновляется на экране «Криптовалюта»",
                    )
                }
            }
            item {
                Section("Оформление", Palette.Indigo) {
                    PillToggle(
                        listOf("Как в системе", "Светлая", "Тёмная"),
                        settings.theme.ordinal,
                        { actions.saveSettings(settings.copy(theme = ThemeMode.entries[it])) },
                        colors = listOf(Palette.Blue, Palette.Orange, Palette.Navy),
                    )
                }
            }
            item {
                Section("Данные", Palette.Red) {
                    Text(
                        "Все данные хранятся только на этом телефоне. В интернет уходят лишь запросы курсов валют и криптовалют.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Удалить все данные", color = Palette.Red, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Text(
                    "ФинГрад 1.0",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Button(
            onClick = {
                actions.saveSettings(build())
                onBack()
            },
            enabled = changed,
            colors = ButtonDefaults.buttonColors(containerColor = Palette.Blue),
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(20.dp)
                .fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.Check, null)
            Text("  Сохранить", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            "Удалить все данные?",
            "Операции, копилки, кредиты, долги, крипта и настройки будут удалены без возможности восстановления.",
            "Удалить всё",
            onConfirm = actions::clearAll,
            onDismiss = { confirmReset = false },
            destructive = true,
        )
    }
}

@Composable
private fun Section(title: String, color: Color, content: @Composable () -> Unit) {
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Banner(title, color)
        Spacer(Modifier.height(10.dp))
        content()
    }
}
