package com.fingrad.app.ui.spending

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.TxEntity
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import com.fingrad.app.domain.TxSource
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Section
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.AutoText
import com.fingrad.app.ui.components.Bar
import com.fingrad.app.ui.components.Caption
import com.fingrad.app.ui.components.DateField
import com.fingrad.app.ui.components.FormSheet
import com.fingrad.app.ui.components.GroupTitle
import com.fingrad.app.ui.components.Hint
import com.fingrad.app.ui.components.ItemRow
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.components.Pick
import com.fingrad.app.ui.components.SectionScreen
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.components.tint
import com.fingrad.app.ui.iso.IsoStack
import com.fingrad.app.ui.iso.IsoStackChart
import com.fingrad.app.ui.theme.Palette
import java.time.YearMonth

/** Categories that get a one-tap cell: food, taxi and the most common everyday spending. */
private val quick = listOf(
    Category.BREAKFAST, Category.LUNCH, Category.DINNER, Category.CAFE,
    Category.TAXI, Category.GROCERIES, Category.TRANSPORT, Category.OTHER_EXPENSE,
)

private data class SpendForm(val category: Category, val editing: TxEntity? = null)

@Composable
fun SpendingScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val currency = data.settings.currency
    val info = remember(data, today) { Analytics.today(data, today) }
    val week = remember(data, today) { Analytics.week(data, today) }
    val byCategory = remember(data, today) { Analytics.pocketByCategory(data, YearMonth.from(today)) }
    val history = remember(data) { Analytics.groupByDay(data.transactions.filter(Analytics::isPocket).take(40)) }
    var form by remember { mutableStateOf<SpendForm?>(null) }
    val over = info.budgetKnown && info.spentToday > info.allowance

    SectionScreen(Section.SPENDING.title, Palette.Spending, onBack, onAdd = { form = SpendForm(Category.OTHER_EXPENSE) }) {
        item {
            Panel {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Caption("Сегодня")
                        AutoText(
                            Money.format(info.spentToday, currency),
                            color = if (over) Palette.Red else Palette.Spending,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (info.budgetKnown) {
                        Column(horizontalAlignment = Alignment.End) {
                            Caption("Лимит")
                            Text(Money.format(info.allowance, currency), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                if (info.budgetKnown) {
                    Spacer(Modifier.height(10.dp))
                    Bar(info.spentToday.toFloat() / info.allowance.coerceAtLeast(1), if (over) Palette.Red else Palette.Spending)
                }
                Spacer(Modifier.height(14.dp))
                IsoStackChart(
                    week.map { (day, sum) ->
                        val color = if (info.budgetKnown && sum > info.allowance) Palette.Red else Palette.Spending
                        IsoStack(listOf(sum to color), Dates.weekdayShort(day.dayOfWeek), highlight = day == today)
                    },
                    height = 120.dp,
                )
            }
        }
        item {
            Panel(padding = 8.dp) {
                quick.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { c -> QuickCell(c, Modifier.weight(1f)) { form = SpendForm(c) } }
                    }
                }
            }
        }
        if (byCategory.isNotEmpty()) {
            item { GroupTitle(Dates.monthNom(today.monthValue)) }
            item {
                Panel(padding = 10.dp) {
                    val total = byCategory.sumOf { it.amount }
                    Row(Modifier.padding(horizontal = 4.dp)) {
                        Caption("Всего", Modifier.weight(1f))
                        Text(Money.format(total, currency), style = MaterialTheme.typography.titleSmall)
                    }
                    byCategory.take(8).forEach { s ->
                        Column {
                            ItemRow(
                                s.category.icon,
                                s.category.color,
                                s.category.title,
                                subtitle = "${s.count} ${Dates.timesWord(s.count)}",
                                value = Money.format(s.amount, currency),
                            )
                            Bar(s.amount.toFloat() / total, s.category.color, Modifier.padding(start = 52.dp), height = 3.dp)
                        }
                    }
                }
            }
        }
        item { GroupTitle("История") }
        if (history.isEmpty()) item { Panel { Hint("Пусто") } }
        history.forEach { (day, list) ->
            item(key = day.toString()) {
                Panel(padding = 10.dp) {
                    Row(Modifier.padding(horizontal = 4.dp)) {
                        Caption(Dates.relative(day, today), Modifier.weight(1f))
                        Caption(Money.format(list.sumOf { it.amount }, currency))
                    }
                    list.forEach { t ->
                        val c = Category.of(t.category)
                        ItemRow(
                            c.icon,
                            c.color,
                            t.note.ifBlank { c.title },
                            subtitle = Dates.time(t.timestamp),
                            value = Money.format(-t.amount, currency),
                            onClick = { form = SpendForm(c, t) },
                        )
                    }
                }
            }
        }
    }

    form?.let { f -> SpendSheet(f, currency, actions, onDismiss = { form = null }) }
}

@Composable
private fun QuickCell(c: Category, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(tint(c.color)),
            contentAlignment = Alignment.Center,
        ) { Icon(c.icon, null, tint = c.color, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.height(6.dp))
        Text(
            if (c == Category.OTHER_EXPENSE) "Другое" else c.title.substringBefore(' '),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpendSheet(form: SpendForm, currency: Currency, actions: FinanceActions, onDismiss: () -> Unit) {
    val today = LocalToday.current
    val editing = form.editing
    var category by rememberSaveable { mutableStateOf(form.category) }
    var amount by rememberSaveable { mutableStateOf(Money.toInput(editing?.amount ?: 0)) }
    var note by rememberSaveable { mutableStateOf(editing?.note ?: "") }
    var date by remember { mutableStateOf(editing?.let { Dates.toDate(it.timestamp) } ?: today) }
    var all by rememberSaveable { mutableStateOf(category !in quick) }
    val value = Money.parse(amount) ?: 0
    val focus = remember { FocusRequester() }

    FormSheet(
        title = category.title,
        accent = Palette.Spending,
        confirm = "Сохранить",
        enabled = value > 0,
        onConfirm = {
            val ts = if (editing != null && Dates.toDate(editing.timestamp) == date) editing.timestamp else Dates.stamp(date, today)
            actions.saveTx(
                (editing ?: TxEntity(amount = 0, income = false, category = category.id, timestamp = ts, source = TxSource.MANUAL))
                    .copy(amount = value, category = category.id, note = note.trim(), timestamp = ts),
            )
        },
        onDismiss = onDismiss,
        onDelete = editing?.let {
            {
                actions.deleteTx(it)
                onDismiss()
            }
        },
    ) {
        AmountField(amount, { amount = it }, "Сумма", currency, focusRequester = focus)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (if (all) Category.pocket else quick).forEach { c ->
                Pick(c.title, c == category, c.color, { category = c }, c.icon)
            }
            if (!all) Pick("Ещё…", false, Palette.Spending, { all = true })
        }
        TextInput(note, { note = it.take(60) }, "Комментарий")
        DateField(date, { if (it != null) date = it }, "Дата", clearable = false)
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}
