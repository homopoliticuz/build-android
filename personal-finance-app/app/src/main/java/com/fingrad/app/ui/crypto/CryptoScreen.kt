package com.fingrad.app.ui.crypto

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CurrencyBitcoin
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.CryptoEntity
import com.fingrad.app.domain.Coins
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.components.Banner
import com.fingrad.app.ui.components.Chip
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.EmptyState
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.GradientCard
import com.fingrad.app.ui.components.IconBadge
import com.fingrad.app.ui.components.LegendRow
import com.fingrad.app.ui.components.SubScreen
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.IsoPieChart
import com.fingrad.app.ui.iso.PieSlice
import com.fingrad.app.ui.iso.lighten
import com.fingrad.app.ui.theme.Palette
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private sealed interface CryptoDialog {
    data class Edit(val asset: CryptoEntity?) : CryptoDialog
    data class Delete(val asset: CryptoEntity) : CryptoDialog
}

private fun pct(v: Double): String {
    val s = String.format(Locale.US, "%.1f", abs(v)).replace('.', ',')
    return (if (v >= 0) "+" else "−") + s + "%"
}

fun parseDecimal(s: String): Double? = s.replace(" ", "").replace(',', '.').toDoubleOrNull()

private fun decimalInput(s: String): String {
    val sb = StringBuilder()
    var sep = false
    for (ch in s) {
        if (ch.isDigit()) sb.append(ch)
        else if ((ch == ',' || ch == '.') && !sep) {
            sep = true
            sb.append(',')
        }
    }
    return sb.toString().take(18)
}

private fun Double.toInput(): String =
    if (this == 0.0) "" else Money.cryptoAmount(this).replace(" ", "")

@Composable
fun CryptoScreen(data: FinanceData, actions: FinanceActions, refreshing: Boolean, onBack: () -> Unit) {
    val cur = data.settings.currency
    val rate = data.settings.usdRate
    var dialog by remember { mutableStateOf<CryptoDialog?>(null) }
    val assets = data.crypto
    val totalUsd = assets.sumOf { it.amount * it.price }
    val costUsd = assets.sumOf { it.amount * it.buyPrice }
    val pnl = totalUsd - costUsd
    val pnlPct = if (costUsd > 0) pnl / costUsd * 100 else 0.0
    val lastUpdate = assets.maxOfOrNull { it.updatedAt } ?: 0L
    var selected by remember(assets) { mutableStateOf<Int?>(null) }

    SubScreen(
        "Криптовалюта", "Портфель монет и прибыль", onBack,
        "Добавить монету", { dialog = CryptoDialog.Edit(null) }, Palette.Purple,
    ) {
        item {
            GradientCard(
                listOf(Color(0xFF1B1F4B), Color(0xFF4B3BFF), Color(0xFF8A4DFF)),
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
            ) {
                Text("Стоимость портфеля", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold)
                Text(Money.usd(totalUsd), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black, maxLines = 1)
                Text(
                    "≈ ${Money.format((totalUsd * rate * 100).roundToLong(), cur)}",
                    color = Color.White.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Chip(
                        "${if (pnl >= 0) "+" else "−"}${Money.usd(abs(pnl))} · ${pct(pnlPct)}",
                        if (pnl >= 0) Palette.Green else Palette.Red,
                        filled = true,
                    )
                    Text("за всё время", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                }
            }
        }
        item {
            Row(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "1 $ = ${Money.format((rate * 100).roundToLong(), cur)}",
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        if (lastUpdate > 0) "Курсы: ${Dates.short(Dates.toDate(lastUpdate))} ${Dates.time(lastUpdate)}" else "Курсы ещё не обновлялись",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = actions::refreshPrices,
                    enabled = !refreshing,
                    colors = ButtonDefaults.buttonColors(containerColor = Palette.Purple),
                ) {
                    if (refreshing) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Обновить", fontWeight = FontWeight.Bold)
                }
            }
        }
        if (assets.isEmpty()) {
            item {
                EmptyState(
                    "Монет пока нет",
                    "Добавьте BTC, ETH, USDT или другие монеты — покажем стоимость и прибыль. Курсы загружаются из интернета по кнопке «Обновить»",
                    art = { IconBadge(Icons.Rounded.CurrencyBitcoin, Palette.Crypto, size = 60.dp) },
                )
            }
        } else {
            item {
                FgCard(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth(),
                ) {
                    Banner("Структура портфеля", Palette.Purple)
                    val slices = if (totalUsd > 0) assets.map { PieSlice((it.amount * it.price / totalUsd).toFloat(), Coins.colorFor(it.symbol)) } else emptyList()
                    if (slices.isNotEmpty()) {
                        IsoPieChart(
                            slices, selected, { selected = it },
                            Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                        )
                    }
                    assets.forEachIndexed { i, a ->
                        val v = a.amount * a.price
                        LegendRow(
                            Coins.colorFor(a.symbol), a.symbol, Money.usd(v),
                            if (totalUsd > 0) (v / totalUsd * 100).roundToLong().toInt() else 0,
                            highlighted = selected == i,
                            onClick = { selected = if (selected == i) null else i },
                        )
                    }
                }
            }
        }
        items(assets, key = { it.id }) { a ->
            AssetCard(a, cur, rate, onEdit = { dialog = CryptoDialog.Edit(a) }, onDelete = { dialog = CryptoDialog.Delete(a) })
        }
    }

    when (val d = dialog) {
        is CryptoDialog.Edit -> CryptoEditor(d.asset, onSave = actions::saveCrypto, onDismiss = { dialog = null })
        is CryptoDialog.Delete -> ConfirmDialog(
            "Удалить ${d.asset.symbol}?", "Монета пропадёт из портфеля.", "Удалить",
            { actions.deleteCrypto(d.asset) }, { dialog = null }, destructive = true,
        )
        null -> Unit
    }
}

@Composable
private fun CoinBadge(symbol: String, size: Int = 46) {
    val c = Coins.colorFor(symbol)
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(c.lighten(0.25f), c))),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol.take(4), color = Color.White, fontWeight = FontWeight.Black, fontSize = if (symbol.length > 3) 11.sp else 13.sp)
    }
}

@Composable
private fun AssetCard(a: CryptoEntity, cur: Currency, rate: Double, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val value = a.amount * a.price
    val change = if (a.buyPrice > 0) (a.price - a.buyPrice) / a.buyPrice * 100 else 0.0
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
        padding = 14.dp,
        onClick = onEdit,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoinBadge(a.symbol)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(a.name, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${Money.cryptoAmount(a.amount)} ${a.symbol} · ${Money.usd(a.price)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(Money.usd(value), fontWeight = FontWeight.Black)
                Text(
                    Money.compact((value * rate * 100).roundToLong(), cur),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menu = true }, modifier = Modifier.size(36.dp)) { Icon(Icons.Rounded.MoreVert, "Ещё") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("Изменить") }, onClick = {
                        menu = false
                        onEdit()
                    })
                    DropdownMenuItem(text = { Text("Удалить", color = Palette.Red) }, onClick = {
                        menu = false
                        onDelete()
                    })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("с покупки ${pct(change)}", if (change >= 0) Palette.Green else Palette.Red)
            if (a.updatedAt > 0) Chip("24ч ${pct(a.change24h)}", if (a.change24h >= 0) Palette.Teal else Palette.Orange)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CryptoEditor(asset: CryptoEntity?, onSave: (CryptoEntity) -> Unit, onDismiss: () -> Unit) {
    var symbol by rememberSaveable { mutableStateOf(asset?.symbol ?: "BTC") }
    var name by rememberSaveable { mutableStateOf(asset?.name ?: "Bitcoin") }
    var coinId by rememberSaveable { mutableStateOf(asset?.coinId ?: "bitcoin") }
    var amount by rememberSaveable { mutableStateOf(asset?.amount?.toInput() ?: "") }
    var buy by rememberSaveable { mutableStateOf(asset?.buyPrice?.toInput() ?: "") }
    var price by rememberSaveable { mutableStateOf(asset?.price?.toInput() ?: "") }
    val amt = parseDecimal(amount) ?: 0.0
    val buyP = parseDecimal(buy) ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (asset == null) "Добавить монету" else "Изменить ${asset.symbol}", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (asset == null) {
                    Text("Популярные", fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Coins.presets.forEach { p ->
                            val active = p.symbol == symbol
                            Text(
                                p.symbol,
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) p.color else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        symbol = p.symbol
                                        name = p.name
                                        coinId = p.coinId
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextInput(symbol, {
                        symbol = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(8)
                        coinId = Coins.presets.firstOrNull { p -> p.symbol == symbol }?.coinId ?: ""
                    }, "Тикер", Modifier.weight(1f))
                    TextInput(name, { name = it.take(30) }, "Название", Modifier.weight(1.4f))
                }
                TextInput(amount, { amount = decimalInput(it) }, "Количество монет", keyboardType = KeyboardType.Decimal)
                TextInput(buy, { buy = decimalInput(it) }, "Цена покупки за 1 монету, $", keyboardType = KeyboardType.Decimal)
                TextInput(
                    price, { price = decimalInput(it) }, "Текущая цена, $ (необязательно)",
                    keyboardType = KeyboardType.Decimal,
                    supporting = if (coinId.isNotBlank()) "Обновится автоматически по кнопке «Обновить»" else "Для этой монеты цену нужно вводить вручную",
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cp = parseDecimal(price) ?: buyP
                    val base = asset ?: CryptoEntity(symbol = "", name = "", coinId = "", amount = 0.0, buyPrice = 0.0, price = 0.0)
                    onSave(
                        base.copy(
                            symbol = symbol.trim(),
                            name = name.trim().ifEmpty { symbol },
                            coinId = coinId,
                            amount = amt,
                            buyPrice = buyP,
                            price = if (cp > 0) cp else buyP,
                        ),
                    )
                    onDismiss()
                },
                enabled = symbol.isNotBlank() && amt > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Purple),
            ) { Text("Сохранить", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
