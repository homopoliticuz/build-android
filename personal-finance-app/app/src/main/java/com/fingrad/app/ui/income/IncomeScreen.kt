package com.fingrad.app.ui.income

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.TxEntity
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.IncomeGroup
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Section
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.AutoText
import com.fingrad.app.ui.components.Caption
import com.fingrad.app.ui.components.DateField
import com.fingrad.app.ui.components.FormSheet
import com.fingrad.app.ui.components.GroupTitle
import com.fingrad.app.ui.components.Hint
import com.fingrad.app.ui.components.IconDot
import com.fingrad.app.ui.components.ItemRow
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.components.SectionScreen
import com.fingrad.app.ui.components.Segmented
import com.fingrad.app.ui.components.Tag
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.IsoStack
import com.fingrad.app.ui.iso.IsoStackChart
import com.fingrad.app.ui.iso.StackLook
import com.fingrad.app.ui.theme.Palette
import java.time.LocalDate
import java.time.YearMonth

val IncomeGroup.color: Color
    get() = when (this) {
        IncomeGroup.SALARY -> Palette.Income
        IncomeGroup.BONUS -> Color(0xFF8CC63F)
        IncomeGroup.EXTRA -> Color(0xFF0B6E4F)
    }

val IncomeGroup.icon: ImageVector
    get() = when (this) {
        IncomeGroup.SALARY -> Icons.Rounded.Payments
        IncomeGroup.BONUS -> Icons.Rounded.EmojiEvents
        IncomeGroup.EXTRA -> Icons.AutoMirrored.Rounded.TrendingUp
    }

/** What the income sheet opens with. */
private data class IncomeForm(val group: IncomeGroup, val editing: TxEntity? = null, val amount: Long = 0)

@Composable
fun IncomeScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val currency = data.settings.currency
    val history = remember(data, today) { Analytics.incomeHistory(data, today, 6) }
    val month = history.last()
    val list = remember(data) { Analytics.incomeList(data).take(40) }
    val pending = remember(data, today) { Analytics.payInfo(data, today).filter { !it.received } }
    var form by remember { mutableStateOf<IncomeForm?>(null) }

    SectionScreen(Section.INCOME.title, Palette.Income, onBack, onAdd = { form = IncomeForm(IncomeGroup.SALARY) }) {
        item {
            Panel {
                Caption(Dates.monthNom(today.monthValue))
                AutoText(
                    Money.format(month.total, currency),
                    color = Palette.Income,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                IsoStackChart(
                    history.map { m ->
                        IsoStack(
                            IncomeGroup.entries.map { g -> (m.byGroup[g] ?: 0L) to g.color },
                            Dates.monthShort(m.month.monthValue),
                            highlight = m.month == YearMonth.from(today),
                        )
                    },
                    look = StackLook.BANKNOTES,
                    height = 150.dp,
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IncomeGroup.entries.forEach { g ->
                    Panel(Modifier.weight(1f), onClick = { form = IncomeForm(g) }, padding = 12.dp) {
                        IconDot(g.icon, g.color, size = 34.dp)
                        Spacer(Modifier.height(8.dp))
                        Caption(g.title)
                        AutoText(Money.compact(month.byGroup[g] ?: 0, currency), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (pending.isNotEmpty()) {
            item { GroupTitle("Ожидается") }
            item {
                Panel(padding = 10.dp) {
                    pending.forEach { p ->
                        ItemRow(
                            IncomeGroup.SALARY.icon,
                            IncomeGroup.SALARY.color,
                            if (p.isAdvance) "Аванс" else "Зарплата",
                            subtitle = Dates.dayMonth(p.date, today),
                            onClick = { form = IncomeForm(IncomeGroup.SALARY, amount = p.amount) },
                            trailing = {
                                Tag(
                                    when {
                                        p.daysLeft < 0 -> "ждём"
                                        p.daysLeft == 0 -> "сегодня"
                                        else -> "${p.daysLeft} ${Dates.daysWord(p.daysLeft)}"
                                    },
                                    Palette.Income,
                                )
                            },
                            value = Money.format(p.amount, currency),
                        )
                    }
                }
            }
        }
        item { GroupTitle("История") }
        item {
            Panel(padding = 10.dp) {
                if (list.isEmpty()) Hint("Пусто")
                list.forEach { t ->
                    val g = IncomeGroup.of(Category.of(t.category)) ?: IncomeGroup.EXTRA
                    ItemRow(
                        g.icon,
                        g.color,
                        t.note.ifBlank { Category.of(t.category).title },
                        subtitle = Dates.relative(Dates.toDate(t.timestamp), today),
                        value = Money.format(t.amount, currency, showPlus = true),
                        valueColor = Palette.Income,
                        onClick = { form = IncomeForm(g, editing = t) },
                    )
                }
            }
        }
    }

    form?.let { f -> IncomeSheet(f, currency, actions, onDismiss = { form = null }) }
}

@Composable
private fun IncomeSheet(form: IncomeForm, currency: Currency, actions: FinanceActions, onDismiss: () -> Unit) {
    val today = LocalToday.current
    val editing = form.editing
    var group by rememberSaveable { mutableStateOf(form.group) }
    var amount by rememberSaveable { mutableStateOf(Money.toInput(editing?.amount ?: form.amount)) }
    var note by rememberSaveable { mutableStateOf(editing?.note ?: "") }
    var date by remember { mutableStateOf(editing?.let { Dates.toDate(it.timestamp) } ?: today) }
    val value = Money.parse(amount) ?: 0
    val focus = remember { FocusRequester() }

    FormSheet(
        title = if (editing == null) "Доход" else "Изменить доход",
        accent = Palette.Income,
        confirm = "Сохранить",
        enabled = value > 0,
        onConfirm = {
            val keep = editing?.let { Category.of(it.category) }?.takeIf { IncomeGroup.of(it) == group }
            val category = keep ?: group.main
            val ts = if (editing != null && Dates.toDate(editing.timestamp) == date) editing.timestamp else Dates.stamp(date, today)
            actions.saveTx(
                (editing ?: TxEntity(amount = 0, income = true, category = category.id, timestamp = ts))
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
        Segmented(IncomeGroup.entries.map { it.title }, group.ordinal, { group = IncomeGroup.entries[it] })
        AmountField(amount, { amount = it }, "Сумма", currency, focusRequester = focus)
        TextInput(note, { note = it.take(60) }, "Комментарий")
        DateField(date, { if (it != null) date = it }, "Дата", clearable = false)
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}
