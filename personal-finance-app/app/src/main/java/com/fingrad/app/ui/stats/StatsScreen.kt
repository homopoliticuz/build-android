package com.fingrad.app.ui.stats

import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.data.FinanceData
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import com.fingrad.app.domain.StatsModel
import com.fingrad.app.domain.StatsPeriod
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.components.Banner
import com.fingrad.app.ui.components.BigNumber
import com.fingrad.app.ui.components.Chip
import com.fingrad.app.ui.components.EmptyState
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.LegendRow
import com.fingrad.app.ui.components.PeriodSwitcher
import com.fingrad.app.ui.components.PillToggle
import com.fingrad.app.ui.components.ScreenHeader
import com.fingrad.app.ui.components.pieEntries
import com.fingrad.app.ui.components.toSlices
import com.fingrad.app.ui.iso.IsoBarChart
import com.fingrad.app.ui.iso.IsoColumn
import com.fingrad.app.ui.iso.IsoColumns
import com.fingrad.app.ui.iso.IsoPieChart
import com.fingrad.app.ui.theme.Palette

@Composable
fun StatsScreen(data: FinanceData, padding: PaddingValues) {
    val today = LocalToday.current
    val cur = data.settings.currency
    var periodIdx by rememberSaveable { mutableIntStateOf(1) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val period = StatsPeriod.entries[periodIdx]
    val model = remember(data, period, offset, today) { Analytics.stats(data, period, offset, today) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { ScreenHeader("Статистика", subtitle = "Где и сколько вы тратите") }
        item {
            PillToggle(
                StatsPeriod.entries.map { it.title },
                periodIdx,
                {
                    periodIdx = it
                    offset = 0
                },
                Modifier.padding(horizontal = 20.dp),
                colors = listOf(Palette.Teal, Palette.Blue, Palette.Purple),
            )
        }
        item {
            PeriodSwitcher(
                model.title, { offset-- }, { offset++ },
                Modifier.padding(horizontal = 16.dp),
                canNext = offset < 0,
            )
        }
        item { TotalsCard(model, period, cur) }
        item { CityCard(model, period, cur) }
        item { CategoriesCard(model, cur) }
        item { FoodCard(model, cur) }
        if (model.totals.incomeByCategory.isNotEmpty()) item { IncomeCard(model, cur) }
    }
}

@Composable
private fun TotalsCard(m: StatsModel, period: StatsPeriod, cur: Currency) {
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Row {
            BigNumber(Money.compact(m.totals.income), "Доходы", Palette.Income, Modifier.weight(1f), align = Alignment.CenterHorizontally)
            BigNumber(Money.compact(m.totals.expense), "Расходы", Palette.Expense, Modifier.weight(1f), align = Alignment.CenterHorizontally)
            BigNumber(Money.compact(maxOf(0, m.totals.saved)), "Отложено", Palette.Blue, Modifier.weight(1f), align = Alignment.CenterHorizontally)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("В среднем в день", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Money.format(m.avgPerDay, cur), fontWeight = FontWeight.Black, fontSize = 22.sp)
            }
            if (m.totals.income > 0) {
                val rate = Money.percent(m.totals.income - m.totals.expense, m.totals.income)
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "$rate%",
                        fontWeight = FontWeight.Black,
                        fontSize = 30.sp,
                        color = if (rate >= 20) Palette.Green else if (rate >= 0) Palette.Orange else Palette.Red,
                    )
                    Text("остаётся от дохода", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        m.maxBar?.let { b ->
            Spacer(Modifier.height(10.dp))
            val what = if (period == StatsPeriod.YEAR) "месяц" else "день"
            Chip("Самый затратный $what: ${b.detail} — ${Money.compact(b.value, cur)}", Palette.Orange)
        }
    }
}

@Composable
private fun CityCard(m: StatsModel, period: StatsPeriod, cur: Currency) {
    var selected by remember(m.bars) { mutableStateOf<Int?>(null) }
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Banner("Город расходов", Palette.Blue, icon = Icons.Rounded.Apartment)
            Spacer(Modifier.weight(1f))
            Text(
                when (period) {
                    StatsPeriod.WEEK -> "по дням"
                    StatsPeriod.MONTH -> "календарь"
                    StatsPeriod.YEAR -> "по месяцам"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        IsoBarChart(
            bars = m.bars,
            cols = m.cols,
            limit = m.limit,
            currency = cur,
            selected = selected,
            onSelect = { selected = it },
            showValues = period == StatsPeriod.WEEK,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp),
        )
        val sel = selected?.let { m.bars.getOrNull(it) }
        Text(
            if (sel != null) "${sel.detail}: ${Money.format(sel.value, cur)}" else if (period == StatsPeriod.YEAR) "Все расходы по месяцам. Нажмите на здание, чтобы увидеть сумму" else "Повседневные траты без платежей и кредитов. Нажмите на здание, чтобы увидеть сумму",
            fontWeight = if (sel != null) FontWeight.ExtraBold else FontWeight.Normal,
            color = if (sel != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendDot(Palette.Teal, "экономно")
            LegendDot(Palette.Blue, "в лимите")
            LegendDot(Palette.Orange, "выше")
            LegendDot(Palette.Red, "много")
        }
        if (m.limit > 0) {
            Spacer(Modifier.height(4.dp))
            Text(
                if (period == StatsPeriod.YEAR) "Ориентир: доход ${Money.format(m.limit, cur)} в месяц" else "Ориентир: лимит ${Money.format(m.limit, cur)} в день",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Spacer(Modifier.width(4.dp))
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CategoriesCard(m: StatsModel, cur: Currency) {
    val entries = remember(m.totals.byCategory) { pieEntries(m.totals.byCategory, 7) }
    val total = entries.sumOf { it.amount }
    var selected by remember(entries) { mutableStateOf<Int?>(null) }
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Banner("Куда уходят деньги", Palette.Orange, icon = Icons.Rounded.PieChart)
        Spacer(Modifier.height(8.dp))
        if (entries.isEmpty()) {
            EmptyState("Нет расходов", "За этот период трат не найдено")
        } else {
            Box {
                IsoPieChart(
                    entries.toSlices(), selected, { selected = it },
                    Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                )
                selected?.let { i ->
                    val e = entries[i]
                    Column(Modifier.align(Alignment.TopStart)) {
                        Text("${Money.percent(e.amount, total)}%", fontWeight = FontWeight.Black, fontSize = 28.sp, color = e.color)
                        Text(e.label, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            entries.forEachIndexed { i, e ->
                LegendRow(
                    e.color,
                    if (e.count > 0) "${e.label} · ${e.count}" else e.label,
                    Money.compact(e.amount, cur),
                    Money.percent(e.amount, total),
                    highlighted = selected == i,
                    onClick = { selected = if (selected == i) null else i },
                )
            }
        }
    }
}

@Composable
private fun FoodCard(m: StatsModel, cur: Currency) {
    val items = m.food + m.taxi
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Banner("Еда и такси", Palette.Pink, icon = Icons.Rounded.Restaurant)
        Spacer(Modifier.height(8.dp))
        if (items.all { it.amount == 0L }) {
            EmptyState("Пока пусто", "Записывайте завтраки, обеды, ужины и поездки на такси — здесь появится сравнение")
            return@FgCard
        }
        IsoColumns(
            items.map { IsoColumn(shortName(it.category.title), it.amount, it.category.color, Money.compact(it.amount)) },
            Modifier
                .fillMaxWidth()
                .height(180.dp),
        )
        Spacer(Modifier.height(6.dp))
        items.filter { it.count > 0 }.forEach { s ->
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(s.category.color),
                )
                Spacer(Modifier.width(8.dp))
                Text(s.category.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    "${s.count} ${Dates.timesWord(s.count)} · ~${Money.compact(s.amount / s.count, cur)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun shortName(title: String) = when (title) {
    "Кафе и кофе" -> "Кафе"
    else -> title
}

@Composable
private fun IncomeCard(m: StatsModel, cur: Currency) {
    val total = m.totals.income
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Banner("Источники дохода", Palette.Green, icon = Icons.Rounded.Savings)
        Spacer(Modifier.height(8.dp))
        m.totals.incomeByCategory.forEach { s ->
            LegendRow(s.category.color, s.category.title, Money.compact(s.amount, cur), Money.percent(s.amount, total))
        }
    }
}
