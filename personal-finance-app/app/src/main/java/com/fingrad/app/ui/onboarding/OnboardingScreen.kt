package com.fingrad.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.data.prefs.AppSettings
import com.fingrad.app.data.prefs.SettingsRepository
import com.fingrad.app.domain.IncomeGroup
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.components.ActionButton
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.Caption
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.income.color
import com.fingrad.app.ui.iso.IsoStack
import com.fingrad.app.ui.iso.IsoStackChart
import com.fingrad.app.ui.iso.StackLook
import com.fingrad.app.ui.settings.CurrencyPicker
import com.fingrad.app.ui.theme.Palette

@Composable
fun OnboardingScreen(initial: AppSettings, onDone: (AppSettings) -> Unit) {
    var currency by rememberSaveable { mutableStateOf(initial.currency) }
    var salary by rememberSaveable { mutableStateOf(Money.toInput(initial.salary)) }
    var payday by rememberSaveable { mutableStateOf(initial.payday.toString()) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .statusBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text("mym", fontSize = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
        IsoStackChart(
            listOf(0.35f, 0.5f, 0.45f, 0.7f, 0.85f, 1f).map { f ->
                IsoStack(
                    listOf(
                        (f * 60).toLong() to IncomeGroup.SALARY.color,
                        (f * 18).toLong() to IncomeGroup.EXTRA.color,
                        (f * 12).toLong() to IncomeGroup.BONUS.color,
                    ),
                    "",
                )
            },
            look = StackLook.BANKNOTES,
            height = 150.dp,
            dimOthers = false,
        )
        Panel {
            Caption("Валюта")
            Spacer(Modifier.height(8.dp))
            CurrencyPicker(currency) { currency = it }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AmountField(salary, { salary = it }, "Зарплата", currency, Modifier.weight(1.6f))
                TextInput(payday, { payday = it.filter(Char::isDigit).take(2) }, "День", Modifier.weight(1f), keyboardType = KeyboardType.Number)
            }
        }
        ActionButton(
            "Начать",
            MaterialTheme.colorScheme.primary,
            {
                onDone(
                    initial.copy(
                        onboarded = true,
                        currency = currency,
                        salary = Money.parse(salary) ?: 0,
                        payday = (payday.toIntOrNull() ?: initial.payday).coerceIn(1, 31),
                        usdRate = SettingsRepository.defaultUsdRate(currency),
                    ),
                )
            },
            Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.navigationBarsPadding())
    }
}
