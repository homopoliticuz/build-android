package com.fingrad.app.ui.utilities

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.BillEntity
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.BillStatus
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import com.fingrad.app.domain.UtilityKind
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Section
import com.fingrad.app.ui.components.ActionButton
import com.fingrad.app.ui.components.AmountDialog
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.AutoText
import com.fingrad.app.ui.components.Bar
import com.fingrad.app.ui.components.Caption
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.FormSheet
import com.fingrad.app.ui.components.GroupTitle
import com.fingrad.app.ui.components.Hint
import com.fingrad.app.ui.components.IconDot
import com.fingrad.app.ui.components.InfoSheet
import com.fingrad.app.ui.components.ItemRow
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.components.Pick
import com.fingrad.app.ui.components.SectionScreen
import com.fingrad.app.ui.components.StatRow
import com.fingrad.app.ui.components.Tag
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.theme.Palette
import java.time.LocalDate

/** Short status of a bill: label and colour. */
private fun statusOf(s: BillStatus, today: LocalDate): Pair<String, Color?> = when {
    s.paid -> "Оплачено" to Palette.Income
    s.overdue -> "Просрочено" to Palette.Red
    s.daysLeft == 0 -> "Сегодня" to Palette.Amber
    s.daysLeft == 1 -> "Завтра" to Palette.Amber
    s.daysLeft <= 3 -> "${s.daysLeft} ${Dates.daysWord(s.daysLeft)}" to Palette.Amber
    else -> "до ${Dates.dayShort(s.due)}" to null
}

private fun markOf(list: List<BillStatus>): MarkStatus = when {
    list.isEmpty() -> MarkStatus.NONE
    list.any { it.overdue } -> MarkStatus.LATE
    list.any { !it.paid && it.daysLeft <= 3 } -> MarkStatus.SOON
    list.all { it.paid } -> MarkStatus.PAID
    else -> MarkStatus.WAITING
}

private data class BillForm(val editing: BillEntity? = null, val kind: UtilityKind = UtilityKind.OTHER)

@Composable
fun UtilitiesScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val currency = data.settings.currency
    val statuses = remember(data, today) { Analytics.billStatuses(data, today) }
    val byKind = remember(statuses) { statuses.groupBy { it.kind } }
    val month = statuses.filter { it.thisMonth }
    val monthTotal = month.sumOf { it.bill.amount }
    val monthPaid = month.filter { it.paid }.sumOf { it.bill.amount }
    var selected by rememberSaveable {
        mutableStateOf(
            UtilityKind.house.firstOrNull { k -> byKind[k]?.any { !it.paid && it.thisMonth } == true }
                ?: UtilityKind.house.firstOrNull { it in byKind } ?: UtilityKind.COLD_WATER,
        )
    }
    var form by remember { mutableStateOf<BillForm?>(null) }
    var openId by remember { mutableStateOf<Long?>(null) }
    var paying by remember { mutableStateOf<BillStatus?>(null) }

    SectionScreen(Section.UTILITIES.title, Palette.Utilities, onBack, onAdd = { form = BillForm(kind = selected) }) {
        item {
            Panel(padding = 14.dp) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Caption(Dates.monthNom(today.monthValue))
                        AutoText(Money.format(monthTotal, currency), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Caption("Оплачено")
                        Text("${month.count { it.paid }} из ${month.size}", style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Bar(if (monthTotal > 0) monthPaid.toFloat() / monthTotal else 0f, Palette.Income)
                Spacer(Modifier.height(6.dp))
                HouseScene(
                    selected = selected,
                    status = UtilityKind.house.associateWith { markOf(byKind[it].orEmpty()) },
                    onSelect = { selected = it },
                )
                SelectedSystem(
                    kind = selected,
                    bills = byKind[selected].orEmpty(),
                    currency = currency,
                    today = today,
                    onPay = { paying = it },
                    onOpen = { openId = it.bill.id },
                    onAdd = { form = BillForm(kind = selected) },
                )
            }
        }
        item { GroupTitle("Все платежи") }
        item {
            Panel(padding = 10.dp) {
                if (statuses.isEmpty()) Hint("Пусто")
                statuses.forEach { s ->
                    val (label, color) = statusOf(s, today)
                    ItemRow(
                        s.kind.icon,
                        s.kind.color,
                        s.bill.title,
                        subtitle = if (s.bill.dueMonth in 1..12) "${s.bill.day} ${Dates.monthShort(s.bill.dueMonth)} · раз в год" else "${s.bill.day} числа",
                        value = Money.format(s.bill.amount, currency),
                        onClick = { openId = s.bill.id },
                        trailing = { Tag(label, color ?: MaterialTheme.colorScheme.onSurfaceVariant) },
                    )
                }
            }
        }
    }

    form?.let { f -> BillFormSheet(f, currency, actions, onDismiss = { form = null }) }
    openId?.let { id ->
        val s = statuses.firstOrNull { it.bill.id == id }
        if (s == null) {
            openId = null
        } else {
            BillSheet(
                s, data, currency, actions,
                onPay = { paying = s },
                onEdit = {
                    openId = null
                    form = BillForm(editing = s.bill, kind = s.kind)
                },
                onDismiss = { openId = null },
            )
        }
    }
    paying?.let { s ->
        AmountDialog(
            s.bill.title, currency,
            onConfirm = { actions.payBill(s.bill.id, it, s.period) },
            onDismiss = { paying = null },
            initial = s.bill.amount,
            confirm = "Оплатить",
            accent = s.kind.color,
        )
    }
}

/** Card under the house: the selected system's bills, or an invitation to add one. */
@Composable
private fun SelectedSystem(
    kind: UtilityKind,
    bills: List<BillStatus>,
    currency: Currency,
    today: LocalDate,
    onPay: (BillStatus) -> Unit,
    onOpen: (BillStatus) -> Unit,
    onAdd: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (bills.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconDot(kind.icon, kind.color)
                Spacer(Modifier.width(12.dp))
                Text(kind.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                ActionButton("Добавить", kind.color, onAdd, filled = false)
            }
        }
        bills.forEach { s ->
            val (label, color) = statusOf(s, today)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconDot(kind.icon, kind.color)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.bill.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        label,
                        style = MaterialTheme.typography.bodySmall,
                        color = color ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (color != null) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
                Text(Money.format(s.bill.amount, currency), style = MaterialTheme.typography.titleMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(if (s.paid) "Оплачено" else "Оплатить", kind.color, { onPay(s) }, Modifier.weight(1f), enabled = !s.paid)
                ActionButton("Подробнее", kind.color, { onOpen(s) }, Modifier.weight(1f), filled = false)
            }
        }
    }
}

@Composable
private fun BillSheet(
    s: BillStatus,
    data: FinanceData,
    currency: Currency,
    actions: FinanceActions,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val today = LocalToday.current
    val history = remember(data, s.bill.id) { Analytics.billPayments(data, s.bill.id).sortedByDescending { it.timestamp }.take(8) }
    var deleting by remember { mutableStateOf(false) }
    val (label, color) = statusOf(s, today)
    InfoSheet(s.bill.title, onDismiss, onEdit = onEdit, onDelete = { deleting = true }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AutoText(Money.format(s.bill.amount, currency), Modifier.weight(1f), color = s.kind.color, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Tag(label, color ?: MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StatRow(
            "Срок" to Dates.dayMonth(s.due, today),
            "Период" to if (s.bill.dueMonth in 1..12) "Раз в год" else "Каждый месяц",
        )
        if (!s.paid) ActionButton("Оплатить", s.kind.color, onPay, Modifier.fillMaxWidth())
        if (history.isNotEmpty()) {
            Caption("История")
            history.forEach { t ->
                ItemRow(
                    s.kind.icon,
                    s.kind.color,
                    Dates.dayMonth(Dates.toDate(t.timestamp), today),
                    value = Money.format(t.amount, currency),
                )
            }
        }
    }
    if (deleting) {
        ConfirmDialog(
            "Удалить платёж?", s.bill.title, "Удалить",
            onConfirm = {
                actions.deleteBill(s.bill)
                onDismiss()
            },
            onDismiss = { deleting = false },
            destructive = true,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BillFormSheet(form: BillForm, currency: Currency, actions: FinanceActions, onDismiss: () -> Unit) {
    val today = LocalToday.current
    val b = form.editing
    var kind by rememberSaveable { mutableStateOf(form.kind) }
    var title by rememberSaveable { mutableStateOf(b?.title ?: form.kind.title.takeIf { form.kind != UtilityKind.OTHER } ?: "") }
    var amount by rememberSaveable { mutableStateOf(Money.toInput(b?.amount ?: 0)) }
    var day by rememberSaveable { mutableStateOf((b?.day ?: 10).toString()) }
    var yearly by rememberSaveable { mutableStateOf(b?.let { it.dueMonth in 1..12 } ?: form.kind.yearly) }
    var dueMonth by rememberSaveable { mutableIntStateOf(b?.dueMonth?.takeIf { it in 1..12 } ?: today.monthValue) }
    val value = Money.parse(amount) ?: 0
    val d = day.toIntOrNull() ?: 0

    FormSheet(
        title = b?.title ?: "Новый платёж",
        accent = kind.color,
        confirm = "Сохранить",
        enabled = title.isNotBlank() && value > 0 && d in 1..31,
        onConfirm = {
            val base = b ?: BillEntity(title = "", amount = 0, category = kind.category.id, day = 1)
            actions.saveBill(
                base.copy(
                    title = title.trim(),
                    amount = value,
                    category = kind.category.id,
                    day = d,
                    kind = kind.id,
                    dueMonth = if (yearly) dueMonth else 0,
                ),
            )
        },
        onDismiss = onDismiss,
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            UtilityKind.entries.forEach { k ->
                Pick(
                    k.title,
                    k == kind,
                    k.color,
                    {
                        if (title.isBlank() || title == kind.title) title = if (k == UtilityKind.OTHER) "" else k.title
                        kind = k
                        if (b == null) yearly = k.yearly
                    },
                    k.icon,
                )
            }
        }
        TextInput(title, { title = it.take(40) }, "Название")
        AmountField(amount, { amount = it }, "Сумма", currency)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TextInput(day, { day = it.filter(Char::isDigit).take(2) }, "День оплаты", Modifier.weight(1f), keyboardType = KeyboardType.Number)
            Pick("Раз в год", yearly, kind.color, { yearly = !yearly })
        }
        if (yearly) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..12).forEach { m -> Pick(Dates.monthShort(m), m == dueMonth, kind.color, { dueMonth = m }) }
            }
        }
    }
}
