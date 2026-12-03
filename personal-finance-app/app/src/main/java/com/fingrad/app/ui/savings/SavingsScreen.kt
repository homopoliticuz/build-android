package com.fingrad.app.ui.savings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CurrencyBitcoin
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.CryptoEntity
import com.fingrad.app.data.db.GoalEntity
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Coins
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Section
import com.fingrad.app.ui.components.ActionButton
import com.fingrad.app.ui.components.AmountDialog
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.AutoText
import com.fingrad.app.ui.components.Caption
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.FormSheet
import com.fingrad.app.ui.components.GroupTitle
import com.fingrad.app.ui.components.Hint
import com.fingrad.app.ui.components.InfoSheet
import com.fingrad.app.ui.components.ItemRow
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.components.Pick
import com.fingrad.app.ui.components.SectionScreen
import com.fingrad.app.ui.components.StatRow
import com.fingrad.app.ui.components.Tag
import com.fingrad.app.ui.components.TextDot
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.coinStack
import com.fingrad.app.ui.theme.Palette
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

private data class Pile(val label: String, val amount: Long, val color: Color)

private val fundShades = listOf(Palette.Savings, Color(0xFF4A8BD6), Color(0xFF1F4E87), Color(0xFF7FAEE3))

@Composable
fun SavingsScreen(data: FinanceData, actions: FinanceActions, refreshing: Boolean, onBack: () -> Unit) {
    val currency = data.settings.currency
    val overview = remember(data) { Analytics.overview(data) }
    val funds = remember(data) { data.funds.sortedByDescending { it.saved } }
    val goalsSaved = remember(data) { data.targets.filter { !it.completed }.sumOf { it.saved } }
    val total = overview.funds + goalsSaved + overview.cryptoValue
    var creating by remember { mutableStateOf(false) }
    var openFund by remember { mutableStateOf<GoalEntity?>(null) }
    var coinForm by remember { mutableStateOf<CryptoEntity?>(null) }
    var addingCoin by remember { mutableStateOf(false) }

    val piles = buildList {
        funds.take(4).forEachIndexed { i, f -> add(Pile(f.title, f.saved, fundShades[i % fundShades.size])) }
        if (goalsSaved > 0) add(Pile("Цели", goalsSaved, Palette.Goals))
        if (overview.cryptoValue > 0) add(Pile("Крипта", overview.cryptoValue, Palette.Crypto))
    }

    SectionScreen(Section.SAVINGS.title, Palette.Savings, onBack, onAdd = { creating = true }) {
        item {
            Panel {
                Caption("Всего")
                AutoText(Money.format(total, currency), color = Palette.Savings, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                if (piles.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    CoinPiles(piles)
                }
            }
        }
        item { GroupTitle("Фонды") }
        item {
            Panel(padding = 10.dp) {
                if (funds.isEmpty()) {
                    Hint("Пусто")
                    ActionButton("Амортизационный фонд", Palette.Savings, { creating = true }, Modifier.fillMaxWidth(), filled = false)
                }
                funds.forEachIndexed { i, f ->
                    ItemRow(
                        Icons.Rounded.Shield,
                        fundShades[i % fundShades.size],
                        f.title,
                        subtitle = if (total > 0) "${Money.percent(f.saved, total)}%" else null,
                        value = Money.format(f.saved, currency),
                        onClick = { openFund = f },
                    )
                }
                if (goalsSaved > 0) {
                    ItemRow(Icons.Rounded.Flag, Palette.Goals, "На цели", value = Money.format(goalsSaved, currency))
                }
            }
        }
        item {
            GroupTitle(
                "Крипта",
                action = if (data.crypto.isEmpty()) null else if (refreshing) "Обновляю…" else "Обновить",
                onAction = { actions.refreshPrices() },
            )
        }
        item {
            Panel(padding = 10.dp) {
                if (data.crypto.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            AutoText(Money.format(overview.cryptoValue, currency), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Caption(Money.usd(overview.cryptoUsd))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                data.crypto.forEach { c ->
                    val value = (c.amount * c.price * data.settings.usdRate * 100).roundToLong()
                    ItemRow(
                        Icons.Rounded.CurrencyBitcoin,
                        Coins.colorFor(c.symbol),
                        c.symbol,
                        subtitle = "${Money.cryptoAmount(c.amount)} · ${Money.usd(c.price)}",
                        value = Money.compact(value, currency),
                        onClick = { coinForm = c },
                        leading = { TextDot(c.symbol, Coins.colorFor(c.symbol)) },
                        trailing = {
                            val ch = c.change24h
                            Tag(
                                String.format(Locale.US, "%+.1f%%", ch).replace('.', ','),
                                if (ch >= 0) Palette.Income else Palette.Red,
                            )
                        },
                    )
                }
                ItemRow(
                    Icons.Rounded.Add,
                    Palette.Crypto,
                    "Добавить монету",
                    onClick = { addingCoin = true },
                )
            }
        }
    }

    if (creating) FundForm(currency, actions, onDismiss = { creating = false })
    openFund?.let { f ->
        val live = data.goals.firstOrNull { it.id == f.id }
        if (live == null) openFund = null else FundSheet(live, data, currency, actions, onDismiss = { openFund = null })
    }
    if (addingCoin) CoinForm(null, actions, onDismiss = { addingCoin = false })
    coinForm?.let { c -> CoinForm(c, actions, onDismiss = { coinForm = null }) }
}

/** Isometric coin piles, one per fund, with names underneath. */
@Composable
private fun CoinPiles(piles: List<Pile>) {
    val max = max(1L, piles.maxOf { it.amount })
    Column {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(130.dp),
        ) {
            val slot = size.width / max(piles.size, 3)
            val start = (size.width - slot * piles.size) / 2
            val rx = slot * 0.3f
            val baseY = size.height - rx * 0.6f
            val maxH = baseY - rx * 0.6f - 6f
            piles.forEachIndexed { i, p ->
                val h = max(rx * 0.3f, maxH * p.amount / max)
                coinStack(Offset(start + slot * (i + 0.5f), baseY), rx, h, p.color)
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            val slots = max(piles.size, 3)
            val pad = (slots - piles.size) / 2f
            if (pad > 0) Spacer(Modifier.weight(pad))
            piles.forEach { p ->
                Text(
                    p.label,
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    lineHeight = 14.sp,
                )
            }
            if (pad > 0) Spacer(Modifier.weight(pad))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FundForm(currency: Currency, actions: FinanceActions, onDismiss: () -> Unit) {
    val presets = listOf("Амортизационный фонд", "Подушка безопасности", "На ремонт", "На отпуск")
    var title by rememberSaveable { mutableStateOf(presets.first()) }
    var amount by rememberSaveable { mutableStateOf("") }
    FormSheet(
        title = "Новый фонд",
        accent = Palette.Savings,
        confirm = "Создать",
        enabled = title.isNotBlank(),
        onConfirm = { actions.createFund(title.trim(), Money.parse(amount) ?: 0) },
        onDismiss = onDismiss,
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            presets.forEach { p -> Pick(p, title == p, Palette.Savings, { title = p }) }
        }
        TextInput(title, { title = it.take(40) }, "Название")
        AmountField(amount, { amount = it }, "Уже есть", currency)
    }
}

@Composable
private fun FundSheet(fund: GoalEntity, data: FinanceData, currency: Currency, actions: FinanceActions, onDismiss: () -> Unit) {
    val today = LocalToday.current
    var deposit by remember { mutableStateOf(false) }
    var withdraw by remember { mutableStateOf(false) }
    var rename by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    val ops = remember(data, fund.id) { Analytics.fundOps(data, fund.id).sortedByDescending { it.timestamp }.take(6) }

    InfoSheet(fund.title, onDismiss, onEdit = { rename = true }, onDelete = { delete = true }) {
        AutoText(Money.format(fund.saved, currency), color = Palette.Savings, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton("Пополнить", Palette.Savings, { deposit = true }, Modifier.weight(1f))
            ActionButton("Снять", Palette.Savings, { withdraw = true }, Modifier.weight(1f), enabled = fund.saved > 0, filled = false)
        }
        ops.forEach { op ->
            ItemRow(
                Icons.Rounded.Shield,
                if (op.amount >= 0) Palette.Savings else MaterialTheme.colorScheme.onSurfaceVariant,
                if (op.amount >= 0) "Пополнение" else "Снятие",
                subtitle = Dates.relative(Dates.toDate(op.timestamp), today),
                value = Money.format(op.amount, currency, showPlus = true),
            )
        }
    }
    if (deposit) AmountDialog("Пополнить", currency, { actions.deposit(fund.id, it) }, { deposit = false }, accent = Palette.Savings)
    if (withdraw) {
        AmountDialog("Снять", currency, { actions.withdraw(fund.id, it) }, { withdraw = false }, max = fund.saved, accent = Palette.Savings)
    }
    if (rename) {
        var title by rememberSaveable { mutableStateOf(fund.title) }
        FormSheet("Название", Palette.Savings, "Сохранить", title.isNotBlank(), { actions.saveGoal(fund.copy(title = title.trim())) }, { rename = false }) {
            TextInput(title, { title = it.take(40) }, "Название")
        }
    }
    if (delete) {
        ConfirmDialog(
            "Удалить фонд?",
            "Деньги из фонда вернутся в свободные.",
            "Удалить",
            onConfirm = {
                actions.deleteGoal(fund)
                onDismiss()
            },
            onDismiss = { delete = false },
            destructive = true,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoinForm(asset: CryptoEntity?, actions: FinanceActions, onDismiss: () -> Unit) {
    var symbol by rememberSaveable { mutableStateOf(asset?.symbol ?: "BTC") }
    var amount by rememberSaveable { mutableStateOf(asset?.amount?.let { Money.cryptoAmount(it) } ?: "") }
    var buy by rememberSaveable { mutableStateOf(asset?.buyPrice?.takeIf { it > 0 }?.let { Money.cryptoAmount(it) } ?: "") }
    val preset = Coins.presets.firstOrNull { it.symbol.equals(symbol.trim(), ignoreCase = true) }
    val amt = amount.replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
    val buyP = buy.replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
    FormSheet(
        title = asset?.symbol ?: "Монета",
        accent = Palette.Crypto,
        confirm = "Сохранить",
        enabled = symbol.isNotBlank() && amt > 0,
        onConfirm = {
            val base = asset ?: CryptoEntity(symbol = "", name = "", coinId = "", amount = 0.0, buyPrice = 0.0, price = 0.0)
            val sym = symbol.trim().uppercase()
            actions.saveCrypto(
                base.copy(
                    symbol = sym,
                    name = preset?.name ?: sym,
                    coinId = preset?.coinId ?: base.coinId,
                    amount = amt,
                    buyPrice = buyP,
                    price = if (base.price > 0) base.price else buyP,
                ),
            )
            if (asset == null) actions.refreshPrices()
        },
        onDismiss = onDismiss,
        onDelete = asset?.let {
            {
                actions.deleteCrypto(it)
                onDismiss()
            }
        },
    ) {
        if (asset == null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Coins.presets.forEach { c -> Pick(c.symbol, symbol == c.symbol, Palette.Crypto, { symbol = c.symbol }) }
            }
            TextInput(symbol, { symbol = it.take(10) }, "Тикер")
        }
        TextInput(amount, { amount = it.filter { ch -> ch.isDigit() || ch == ',' || ch == '.' }.take(18) }, "Количество", keyboardType = KeyboardType.Decimal)
        TextInput(buy, { buy = it.filter { ch -> ch.isDigit() || ch == ',' || ch == '.' }.take(18) }, "Цена покупки, $", keyboardType = KeyboardType.Decimal)
        if (asset != null) StatRow("Сейчас" to Money.usd(asset.price), "Стоимость" to Money.usd(asset.amount * asset.price))
    }
}
