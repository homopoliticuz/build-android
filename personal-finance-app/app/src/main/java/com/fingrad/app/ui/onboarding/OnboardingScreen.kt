package com.fingrad.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CurrencyBitcoin
import androidx.compose.material.icons.rounded.InsertChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.data.prefs.AppSettings
import com.fingrad.app.data.prefs.SettingsRepository
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.IconBadge
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.CityBlock
import com.fingrad.app.ui.iso.IsoCity
import com.fingrad.app.ui.settings.CurrencyPicker
import com.fingrad.app.ui.settings.DaySlider
import com.fingrad.app.ui.theme.Palette

@Composable
fun OnboardingScreen(initial: AppSettings, onDone: (AppSettings) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial.userName) }
    var currency by rememberSaveable { mutableStateOf(initial.currency) }
    var salary by rememberSaveable { mutableStateOf(Money.toInput(initial.salary)) }
    var payday by rememberSaveable { mutableStateOf(initial.payday) }
    var balance by rememberSaveable { mutableStateOf(Money.toInput(initial.startBalance)) }

    fun finish() = onDone(
        initial.copy(
            onboarded = true,
            userName = name.trim(),
            currency = currency,
            salary = Money.parse(salary) ?: 0,
            payday = payday,
            startBalance = Money.parse(balance) ?: 0,
            usdRate = SettingsRepository.defaultUsdRate(currency),
        ),
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .imePadding(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF2F6BFF), Color(0xFF4B3BFF), Color(0xFF8A4DFF))))
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ФинГрад", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onDone(initial.copy(onboarded = true)) }) {
                        Text("Пропустить", color = Color.White.copy(alpha = 0.85f))
                    }
                }
                Text(
                    "Все ваши деньги — как на ладони: зарплата, траты, копилки, кредиты, долги и крипта",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 16.sp,
                )
                IsoCity(
                    listOf(
                        CityBlock(0.55f, Palette.Orange), CityBlock(0.9f, Palette.Cyan), CityBlock(0.4f, Palette.Yellow),
                        CityBlock(0.7f, Palette.Green), CityBlock(0.3f, Palette.Pink), CityBlock(1f, Palette.Teal),
                    ),
                    Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                )
            }
        }
        Column(Modifier.padding(20.dp)) {
            Feature(Icons.Rounded.InsertChart, Palette.Orange, "Объёмная статистика", "Город расходов, 3D-диаграммы и лимит трат на каждый день")
            Feature(Icons.Rounded.Savings, Palette.Green, "Копилки на мечту", "Здание растёт этаж за этажом, пока вы копите")
            Feature(Icons.Rounded.CurrencyBitcoin, Palette.Purple, "Кредиты, долги и крипта", "Остатки, платежи и прибыль — в одном месте")
            Spacer(Modifier.height(12.dp))
            FgCard(Modifier.fillMaxWidth()) {
                Text("Давайте настроим", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Всё можно поменять позже в настройках",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                TextInput(name, { name = it.take(30) }, "Ваше имя (необязательно)")
                Spacer(Modifier.height(12.dp))
                Text("Валюта", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                CurrencyPicker(currency) { currency = it }
                Spacer(Modifier.height(12.dp))
                AmountField(salary, { salary = it }, "Зарплата в месяц", currency)
                Spacer(Modifier.height(8.dp))
                DaySlider("День зарплаты", payday) { payday = it }
                AmountField(balance, { balance = it }, "Сколько денег у вас сейчас", currency)
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = ::finish,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Orange),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(vertical = 18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Начать", fontWeight = FontWeight.Black, fontSize = 18.sp) }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, color: Color, title: String, text: String) {
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, color, size = 46.dp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
