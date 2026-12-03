package com.fingrad.app.ui.wallet

import com.fingrad.app.ui.components.AutoText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CurrencyBitcoin
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.data.FinanceData
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Routes
import com.fingrad.app.ui.components.Banner
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.GradientCard
import com.fingrad.app.ui.components.ScreenHeader
import com.fingrad.app.ui.iso.CityBlock
import com.fingrad.app.ui.iso.IsoCity
import com.fingrad.app.ui.theme.Palette

private data class Part(val label: String, val value: Long, val color: Color, val liability: Boolean)

@Composable
fun WalletScreen(data: FinanceData, padding: PaddingValues, open: (String) -> Unit) {
    val today = LocalToday.current
    val cur = data.settings.currency
    val o = remember(data) { Analytics.overview(data) }
    val bills = remember(data, today) { Analytics.billStatuses(data, today) }
    val activeGoals = data.goals.count { !it.completed }
    val openLoans = data.loans.count { !it.closed }

    LazyColumn(
        contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { ScreenHeader("Капитал", subtitle = "Всё, что у вас есть и что вы должны") }
        item { NetWorthCard(o, cur) }
        item {
            TileRow(
                {
                    Tile(
                        "Копилки и цели", Icons.Rounded.Savings, listOf(Color(0xFF16C47F), Color(0xFF00A88F)),
                        Money.compact(o.savings, cur),
                        if (activeGoals == 0) "Создайте первую цель" else "$activeGoals ${plural(activeGoals, "цель", "цели", "целей")}",
                        it,
                    ) { open(Routes.GOALS) }
                },
                {
                    Tile(
                        "Кредиты", Icons.Rounded.AccountBalance, listOf(Color(0xFFFF4D5E), Color(0xFFE8336F)),
                        Money.compact(o.loansLeft, cur),
                        if (openLoans == 0) "Кредитов нет" else "осталось выплатить",
                        it,
                    ) { open(Routes.LOANS) }
                },
            )
        }
        item {
            TileRow(
                {
                    Tile(
                        "Долги", Icons.Rounded.Handshake, listOf(Color(0xFFFF8A00), Color(0xFFFFB300)),
                        "−${Money.compact(o.iOwe)} / +${Money.compact(o.owedToMe)}",
                        "я должен / мне должны",
                        it,
                    ) { open(Routes.DEBTS) }
                },
                {
                    Tile(
                        "Криптовалюта", Icons.Rounded.CurrencyBitcoin, listOf(Color(0xFF7B5CFF), Color(0xFF4B3BFF)),
                        Money.compact(o.cryptoValue, cur),
                        if (data.crypto.isEmpty()) "Добавьте монеты" else Money.usd(o.cryptoUsd),
                        it,
                    ) { open(Routes.CRYPTO) }
                },
            )
        }
        item {
            TileRow(
                {
                    Tile(
                        "Платежи", Icons.AutoMirrored.Rounded.ReceiptLong, listOf(Color(0xFF00BFA6), Color(0xFF12A4E9)),
                        Money.compact(bills.sumOf { b -> b.bill.amount }, cur),
                        if (bills.isEmpty()) "Коммуналка, связь…" else "оплачено ${bills.count { b -> b.paid }} из ${bills.size}",
                        it,
                    ) { open(Routes.BILLS) }
                },
                {
                    Tile(
                        "Настройки", Icons.Rounded.Settings, listOf(Color(0xFF2B3A67), Color(0xFF2F6BFF)),
                        if (data.settings.salary > 0) Money.compact(data.settings.salary, cur) else "Зарплата",
                        "зарплата, валюта, лимит",
                        it,
                    ) { open(Routes.SETTINGS) }
                },
            )
        }
    }
}

private fun plural(n: Int, one: String, few: String, many: String) = com.fingrad.app.domain.Dates.plural(n, one, few, many)

@Composable
private fun NetWorthCard(o: com.fingrad.app.domain.Overview, cur: Currency) {
    val parts = listOf(
        Part("Свободные", maxOf(0, o.freeBalance), Palette.Blue, false),
        Part("Копилки", o.savings, Palette.Green, false),
        Part("Крипто", o.cryptoValue, Palette.Gold, false),
        Part("Мне должны", o.owedToMe, Palette.Teal, false),
        Part("Кредиты", o.loansLeft, Palette.Red, true),
        Part("Я должен", o.iOwe, Palette.Pink, true),
    )
    val max = maxOf(1L, parts.maxOf { it.value })
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Banner("Чистый капитал", Palette.Purple)
        Spacer(Modifier.height(6.dp))
        AutoText(
            Money.format(o.netWorth, cur),
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            color = if (o.netWorth >= 0) MaterialTheme.colorScheme.onSurface else Palette.Red,
        )
        Text(
            "Активы минус кредиты и долги",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IsoCity(
            parts.map { CityBlock(it.value.toFloat() / max, it.color) },
            Modifier
                .fillMaxWidth()
                .height(210.dp),
        )
        Spacer(Modifier.height(6.dp))
        parts.chunked(2).forEach { row ->
            Row(Modifier.padding(vertical = 3.dp)) {
                row.forEach { p ->
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(p.color),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(p.label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                        }
                        AutoText(
                            (if (p.liability && p.value > 0) "−" else "") + Money.compact(p.value, cur),
                            Modifier.padding(start = 16.dp, end = 4.dp),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = if (p.liability && p.value > 0) Palette.Red else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TileRow(left: @Composable (Modifier) -> Unit, right: @Composable (Modifier) -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        left(Modifier.weight(1f))
        right(Modifier.weight(1f))
    }
}

@Composable
private fun Tile(
    title: String,
    icon: ImageVector,
    colors: List<Color>,
    value: String,
    subtitle: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    GradientCard(colors, modifier.height(156.dp), onClick = onClick, padding = 16.dp) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Color.White) }
        Spacer(Modifier.weight(1f))
        AutoText(title, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        AutoText(value, color = Color.White, fontWeight = FontWeight.Black, fontSize = 19.sp)
        Text(subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
