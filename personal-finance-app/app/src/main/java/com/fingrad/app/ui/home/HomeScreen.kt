package com.fingrad.app.ui.home

import com.fingrad.app.ui.components.AutoText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.BillStatus
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import com.fingrad.app.domain.PayInfo
import com.fingrad.app.ui.AddRequest
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Routes
import com.fingrad.app.ui.components.Banner
import com.fingrad.app.ui.components.BigNumber
import com.fingrad.app.ui.components.CategoryBadge
import com.fingrad.app.ui.components.Chip
import com.fingrad.app.ui.components.EmptyState
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.GradientCard
import com.fingrad.app.ui.components.IconBadge
import com.fingrad.app.ui.components.LegendRow
import com.fingrad.app.ui.components.ProgressLine
import com.fingrad.app.ui.components.SectionTitle
import com.fingrad.app.ui.components.TxRow
import com.fingrad.app.ui.components.pieEntries
import com.fingrad.app.ui.components.toSlices
import com.fingrad.app.ui.iso.IsoCoins
import com.fingrad.app.ui.iso.IsoColumn
import com.fingrad.app.ui.iso.IsoColumns
import com.fingrad.app.ui.iso.IsoPieChart
import com.fingrad.app.ui.iso.IsoTank
import com.fingrad.app.ui.iso.progressColor
import com.fingrad.app.ui.theme.Palette
import java.time.LocalTime
import java.time.YearMonth

private fun Category.quickLabel(): String = when (this) {
    Category.CAFE -> "Кофе"
    Category.UTILITIES -> "Коммуналка"
    else -> title
}

private val quickCategories = listOf(
    Category.BREAKFAST, Category.LUNCH, Category.DINNER, Category.CAFE,
    Category.TAXI, Category.GROCERIES, Category.TRANSPORT, Category.UTILITIES,
)

@Composable
fun HomeScreen(
    data: FinanceData,
    actions: FinanceActions,
    padding: PaddingValues,
    onAdd: (AddRequest) -> Unit,
    open: (String) -> Unit,
) {
    val today = LocalToday.current
    val cur = data.settings.currency
    val overview = remember(data) { Analytics.overview(data) }
    val todayInfo = remember(data, today) { Analytics.today(data, today) }
    val month = remember(data, today) { Analytics.monthTotals(data, today) }
    val bills = remember(data, today) { Analytics.billStatuses(data, today) }
    val pay = remember(data, today) { Analytics.payInfo(data, today) }
    val recent = remember(data) { data.transactions.take(6) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Header(data.settings.userName, today, onSettings = { open(Routes.SETTINGS) }) }
        item { HeroCard(overview.freeBalance, overview.savings, overview.cryptoValue, overview.loansLeft + overview.iOwe, overview.netWorth, cur, onClick = { open(Routes.WALLET) }) }
        item {
            TodayCard(
                spent = todayInfo.spentToday,
                allowance = todayInfo.allowance,
                avg = todayInfo.avgPerDay,
                daysLeft = todayInfo.daysLeft,
                known = todayInfo.budgetKnown,
                currency = cur,
                onSetup = { open(Routes.SETTINGS) },
            )
        }
        item { QuickAdd(onAdd) }
        if (pay.isNotEmpty()) item { SalaryCard(pay, cur, today, onReceive = { actions.receivePay(it.isAdvance, it.amount) }) }
        item {
            MonthCard(
                title = Dates.monthTitle(YearMonth.from(today), today),
                income = month.income,
                expense = month.expense,
                saved = month.saved,
                currency = cur,
            )
        }
        item { BillsCard(bills, cur, onPay = { actions.payBill(it.bill.id, it.bill.amount) }, onOpen = { open(Routes.BILLS) }) }
        item { WhereCard(month.byCategory, cur, onMore = { open(Routes.STATS) }) }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionTitle("Последние операции", action = "Все", onAction = { open(Routes.HISTORY) })
                FgCard(padding = 10.dp) {
                    if (recent.isEmpty()) {
                        EmptyState(
                            "Пока нет операций",
                            "Нажмите оранжевую кнопку «+», чтобы добавить первую трату или доход",
                            art = { IconBadge(Icons.AutoMirrored.Rounded.ReceiptLong, Palette.Blue, size = 56.dp) },
                        )
                    } else {
                        recent.forEach { tx -> TxRow(tx, cur, onClick = { onAdd(AddRequest(editing = tx)) }) }
                    }
                }
            }
        }
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Доброе утро"
    in 12..17 -> "Добрый день"
    in 18..22 -> "Добрый вечер"
    else -> "Доброй ночи"
}

@Composable
private fun Header(name: String, today: java.time.LocalDate, onSettings: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 14.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (name.isBlank()) "${greeting()}!" else "${greeting()}, $name!",
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${Dates.weekdayFull(today.dayOfWeek).replaceFirstChar { it.uppercase() }}, ${Dates.dayMonth(today, today)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FilledTonalIconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, "Настройки") }
    }
}

@Composable
private fun HeroCard(
    free: Long,
    savings: Long,
    crypto: Long,
    debts: Long,
    netWorth: Long,
    currency: Currency,
    onClick: () -> Unit,
) {
    GradientCard(
        listOf(Color(0xFF2F6BFF), Color(0xFF4B3BFF), Color(0xFF8A4DFF)),
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
        onClick = onClick,
    ) {
        Box(Modifier.fillMaxWidth()) {
            IsoCoins(listOf(4, 7, 10), Modifier.align(Alignment.TopEnd).size(width = 110.dp, height = 86.dp))
            Column {
                Text("Свободные деньги", color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(48.dp))
            }
        }
        AutoText(
            Money.format(free, currency),
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.8).sp,
        )
        Text(
            "Чистый капитал: ${Money.format(netWorth, currency)}",
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroStat("Копилки", Money.compact(savings, currency), Modifier.weight(1f))
            HeroStat("Крипто", Money.compact(crypto, currency), Modifier.weight(1f))
            HeroStat("Долги", Money.compact(debts, currency), Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        AutoText(label, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        AutoText(value, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun TodayCard(
    spent: Long,
    allowance: Long,
    avg: Long,
    daysLeft: Int,
    known: Boolean,
    currency: Currency,
    onSetup: () -> Unit,
) {
    val progress = if (allowance > 0) spent.toFloat() / allowance else if (spent > 0) 1.2f else 0f
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IsoTank(progress, Modifier.size(width = 92.dp, height = 128.dp))
                if (known) {
                    Text("${(progress * 100).toInt()}%", fontWeight = FontWeight.Black, fontSize = 18.sp, color = progressColor(progress))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Banner("Сегодня", Palette.Orange)
                Spacer(Modifier.height(8.dp))
                Text("Потрачено", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AutoText(
                    Money.format(spent, currency),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                )
                Spacer(Modifier.height(6.dp))
                if (known) {
                    val left = allowance - spent
                    if (left >= 0) {
                        Text("Можно ещё: ${Money.format(left, currency)}", color = Palette.Green, fontWeight = FontWeight.ExtraBold)
                    } else {
                        Text("Перерасход: ${Money.format(-left, currency)}", color = Palette.Red, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        "Лимит на день: ${Money.format(allowance, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        "Укажите зарплату — посчитаем, сколько можно тратить в день",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onSetup, contentPadding = PaddingValues(0.dp)) { Text("Настроить", fontWeight = FontWeight.Bold) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("В среднем ${Money.compact(avg, currency)} в день", Palette.Blue)
            Chip("До конца месяца: $daysLeft ${Dates.daysWord(daysLeft)}", Palette.Purple)
        }
    }
}

@Composable
private fun QuickAdd(onAdd: (AddRequest) -> Unit) {
    Column {
        SectionTitle("Быстро добавить", Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(4.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(quickCategories, key = { it.id }) { c ->
                Column(
                    Modifier
                        .width(76.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onAdd(AddRequest(category = c)) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CategoryBadge(c, size = 46.dp)
                    Spacer(Modifier.height(6.dp))
                    AutoText(c.quickLabel(), Modifier.padding(horizontal = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, minFontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun SalaryCard(pay: List<PayInfo>, currency: Currency, today: java.time.LocalDate, onReceive: (PayInfo) -> Unit) {
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Banner("Зарплата", Palette.Green, icon = Icons.Rounded.Payments)
        Spacer(Modifier.height(10.dp))
        pay.forEachIndexed { i, p ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Rounded.Payments, if (p.isAdvance) Palette.Teal else Palette.Green, size = 42.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${if (p.isAdvance) "Аванс" else "Зарплата"} · ${Money.format(p.amount, currency)}",
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val status = when {
                        p.received -> "Получено в этом месяце ✓"
                        p.daysLeft > 0 -> "${Dates.dayMonth(p.date, today)} · через ${p.daysLeft} ${Dates.daysWord(p.daysLeft)}"
                        p.daysLeft == 0 -> "Сегодня день выплаты"
                        else -> "Ожидалось ${Dates.dayMonth(p.date, today)}"
                    }
                    Text(
                        status,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (p.received) Palette.Green else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (p.received) FontWeight.Bold else FontWeight.Normal,
                    )
                }
                if (!p.received) {
                    Button(
                        onClick = { onReceive(p) },
                        colors = ButtonDefaults.buttonColors(containerColor = Palette.Green),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) { Text("Получил", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun MonthCard(title: String, income: Long, expense: Long, saved: Long, currency: Currency) {
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Banner(title, Palette.Blue)
            Spacer(Modifier.weight(1f))
            Text("итоги месяца", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        IsoColumns(
            listOf(
                IsoColumn("Доходы", income, Palette.Income, Money.compact(income)),
                IsoColumn("Расходы", expense, Palette.Orange, Money.compact(expense)),
                IsoColumn("Отложено", maxOf(0, saved), Palette.Blue, Money.compact(maxOf(0, saved))),
            ),
            Modifier
                .fillMaxWidth()
                .height(190.dp),
        )
        Spacer(Modifier.height(8.dp))
        if (income > 0) {
            val pct = Money.percent(expense, income)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$pct%",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    color = if (pct <= 80) Palette.Green else if (pct <= 100) Palette.Orange else Palette.Red,
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("дохода потрачено", fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (income >= expense) "Остаток месяца: ${Money.format(income - expense, currency)}"
                        else "Расходы больше доходов на ${Money.format(expense - income, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Text(
                "Добавьте доход за месяц — покажем, какую долю вы тратите",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BillsCard(bills: List<BillStatus>, currency: Currency, onPay: (BillStatus) -> Unit, onOpen: () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        SectionTitle("Платежи месяца", action = if (bills.isEmpty()) "Добавить" else "Все", onAction = onOpen)
        FgCard(Modifier.fillMaxWidth(), onClick = if (bills.isEmpty()) onOpen else null, padding = 14.dp) {
            if (bills.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(Category.UTILITIES, size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Коммуналка, интернет, аренда", fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Добавьте регулярные платежи — напомним о сроках и отметим оплату в один тап",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                val paid = bills.count { it.paid }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Оплачено $paid из ${bills.size}", fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Text(
                        Money.format(bills.filter { !it.paid }.sumOf { it.bill.amount }, currency),
                        fontWeight = FontWeight.Black,
                        color = Palette.Orange,
                    )
                }
                Spacer(Modifier.height(6.dp))
                ProgressLine(paid.toFloat() / bills.size, Palette.Teal)
                Spacer(Modifier.height(6.dp))
                bills.take(4).forEach { b -> BillLine(b, currency, onPay) }
            }
        }
    }
}

@Composable
fun BillLine(b: BillStatus, currency: Currency, onPay: (BillStatus) -> Unit, modifier: Modifier = Modifier) {
    val c = Category.of(b.bill.category)
    Row(modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CategoryBadge(c, size = 40.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(b.bill.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(Money.format(b.bill.amount, currency), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when {
            b.paid -> Chip("Оплачено ✓", Palette.Green)
            else -> {
                Column(horizontalAlignment = Alignment.End) {
                    Button(
                        onClick = { onPay(b) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (b.overdue) Palette.Red else Palette.Blue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp),
                    ) { Text("Оплатить", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    Text(
                        when {
                            b.overdue -> "просрочен"
                            b.daysLeft == 0 -> "сегодня"
                            else -> "до ${b.due.dayOfMonth} числа"
                        },
                        fontSize = 11.sp,
                        color = if (b.overdue) Palette.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun WhereCard(byCategory: List<com.fingrad.app.domain.CategorySum>, currency: Currency, onMore: () -> Unit) {
    val entries = remember(byCategory) { pieEntries(byCategory, 5) }
    val total = entries.sumOf { it.amount }
    var selected by rememberSaveable(byCategory) { mutableStateOf<Int?>(null) }
    Column(Modifier.padding(horizontal = 20.dp)) {
        SectionTitle("Куда уходят деньги", action = "Подробнее", onAction = onMore)
        FgCard(Modifier.fillMaxWidth()) {
            if (entries.isEmpty()) {
                EmptyState("Расходов пока нет", "Здесь появится объёмная диаграмма ваших трат по категориям")
            } else {
                Box(contentAlignment = Alignment.TopCenter) {
                    IsoPieChart(
                        entries.toSlices(),
                        selected,
                        { selected = it },
                        Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                entries.forEachIndexed { i, e ->
                    LegendRow(
                        e.color, e.label, Money.compact(e.amount, currency), Money.percent(e.amount, total),
                        highlighted = selected == i,
                        onClick = { selected = if (selected == i) null else i },
                    )
                }
            }
        }
    }
}
