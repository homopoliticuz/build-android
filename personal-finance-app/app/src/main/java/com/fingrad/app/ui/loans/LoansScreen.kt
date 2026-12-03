package com.fingrad.app.ui.loans

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.LoanEntity
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.LoanInfo
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Section
import com.fingrad.app.ui.components.ActionButton
import com.fingrad.app.ui.components.AmountDialog
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.AutoText
import com.fingrad.app.ui.components.Bar
import com.fingrad.app.ui.components.Caption
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.DateField
import com.fingrad.app.ui.components.FormSheet
import com.fingrad.app.ui.components.GroupTitle
import com.fingrad.app.ui.components.Hint
import com.fingrad.app.ui.components.IconDot
import com.fingrad.app.ui.components.InfoSheet
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.components.Pick
import com.fingrad.app.ui.components.SectionScreen
import com.fingrad.app.ui.components.Stat
import com.fingrad.app.ui.components.StatRow
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.debtPile
import com.fingrad.app.ui.theme.Palette
import java.time.LocalDate
import java.util.Locale

@Composable
fun LoansScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val currency = data.settings.currency
    val infos = remember(data, today) {
        data.loans.filter { !it.closed }.map { Analytics.loanInfo(it, today) }.sortedBy { it.nextDate }
    }
    val closed = remember(data) { data.loans.filter { it.closed } }
    val left = infos.sumOf { it.remaining }
    val total = infos.sumOf { it.total }
    val paidShare = if (total > 0) 1f - left.toFloat() / total else 0f
    var form by remember { mutableStateOf<LoanEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var openId by remember { mutableStateOf<Long?>(null) }

    SectionScreen(Section.LOANS.title, Palette.Loans, onBack, onAdd = { creating = true }) {
        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Caption("Осталось выплатить")
                        AutoText(Money.format(left, currency), color = Palette.Loans, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Stat("В месяц", Money.format(infos.sumOf { it.loan.monthly }, currency))
                        Spacer(Modifier.height(8.dp))
                        Stat("Выплачено", "${(paidShare * 100).toInt()}%")
                    }
                    val ghost = Palette.Loans.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surface)
                    Spacer(Modifier.width(8.dp))
                    Canvas(Modifier.size(width = 120.dp, height = 120.dp)) {
                        debtPile(paidShare, Palette.Loans, ghost)
                    }
                }
            }
        }
        item {
            Panel(padding = 6.dp) {
                if (infos.isEmpty()) Hint("Нет кредитов")
                infos.forEach { info -> LoanRow(info, currency, today) { openId = info.loan.id } }
            }
        }
        if (closed.isNotEmpty()) {
            item { GroupTitle("Закрытые") }
            item {
                Panel(padding = 6.dp) {
                    closed.forEach { l ->
                        LoanRow(Analytics.loanInfo(l, today), currency, today) { openId = l.id }
                    }
                }
            }
        }
    }

    if (creating) LoanForm(null, currency, actions, onDismiss = { creating = false })
    form?.let { l -> LoanForm(l, currency, actions, onDismiss = { form = null }) }
    openId?.let { id ->
        val loan = data.loans.firstOrNull { it.id == id }
        if (loan == null) {
            openId = null
        } else {
            LoanSheet(
                Analytics.loanInfo(loan, today), currency, actions,
                onEdit = {
                    openId = null
                    form = loan
                },
                onDismiss = { openId = null },
            )
        }
    }
}

/** Compact line for monitoring: name and what is left; next date and monthly payment; repayment progress. */
@Composable
private fun LoanRow(info: LoanInfo, currency: Currency, today: LocalDate, onClick: () -> Unit) {
    val l = info.loan
    val soon = !l.closed && info.daysLeft <= 3
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconDot(Icons.Rounded.AccountBalance, if (l.closed) MaterialTheme.colorScheme.onSurfaceVariant else Palette.Loans)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(l.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (l.closed) "Закрыт" else Money.format(info.remaining, currency),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (l.closed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (!l.closed) {
                Row {
                    Text(
                        when {
                            info.overdue -> "Просрочен"
                            info.daysLeft == 0 -> "Сегодня"
                            info.daysLeft == 1 -> "Завтра"
                            else -> Dates.dayShort(info.nextDate)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (soon) Palette.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (soon) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    Text(
                        " · ${Money.format(l.monthly, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Bar(info.progress, Palette.Loans, height = 4.dp)
            }
        }
    }
}

@Composable
private fun LoanSheet(info: LoanInfo, currency: Currency, actions: FinanceActions, onEdit: () -> Unit, onDismiss: () -> Unit) {
    val today = LocalToday.current
    val l = info.loan
    var paying by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    InfoSheet(l.title, onDismiss, onEdit = onEdit, onDelete = { deleting = true }) {
        Caption("Осталось")
        AutoText(Money.format(info.remaining, currency), color = Palette.Loans, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Bar(info.progress, Palette.Loans)
        StatRow("Платёж" to Money.format(l.monthly, currency), "Следующий" to Dates.dayMonth(info.nextDate, today))
        StatRow("Сумма" to Money.format(l.principal, currency), "Ставка" to "${rateText(l.rate)}%")
        StatRow("Платежей" to "${l.paymentsMade} из ${l.termMonths}", "Переплата" to Money.format(info.overpay, currency))
        if (!l.closed) ActionButton("Внести платёж", Palette.Loans, { paying = true }, Modifier.fillMaxWidth())
    }
    if (paying) {
        AmountDialog(
            "Платёж", currency,
            onConfirm = { actions.payLoan(l.id, it) },
            onDismiss = { paying = false },
            initial = minOf(l.monthly, info.remaining).takeIf { it > 0 } ?: l.monthly,
            confirm = "Внести",
            accent = Palette.Loans,
        )
    }
    if (deleting) {
        ConfirmDialog(
            "Удалить кредит?", l.title, "Удалить",
            onConfirm = {
                actions.deleteLoan(l)
                onDismiss()
            },
            onDismiss = { deleting = false },
            destructive = true,
        )
    }
}

private fun rateText(r: Double): String =
    if (r <= 0) "0" else String.format(Locale.US, "%.2f", r).trimEnd('0').trimEnd('.').replace('.', ',')

private fun digits(s: String, max: Int) = s.filter { it.isDigit() }.take(max)

/** All the loan fields on one screen; the monthly payment is calculated until the user types their own. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoanForm(loan: LoanEntity?, currency: Currency, actions: FinanceActions, onDismiss: () -> Unit) {
    val today = LocalToday.current
    val presets = listOf("Ипотека", "Автокредит", "Потребительский", "Рассрочка", "Кредитная карта")
    var title by rememberSaveable { mutableStateOf(loan?.title ?: "") }
    var principal by rememberSaveable { mutableStateOf(Money.toInput(loan?.principal ?: 0)) }
    var rate by rememberSaveable { mutableStateOf(loan?.rate?.let { rateText(it) }?.takeIf { it != "0" } ?: "") }
    var term by rememberSaveable { mutableStateOf(loan?.termMonths?.toString() ?: "") }
    var monthly by rememberSaveable { mutableStateOf(Money.toInput(loan?.monthly ?: 0)) }
    var manualMonthly by rememberSaveable { mutableStateOf(loan != null) }
    var start by remember { mutableStateOf(loan?.let { Dates.toDate(it.startDate) } ?: today) }
    var day by rememberSaveable { mutableStateOf((loan?.paymentDay ?: today.dayOfMonth).toString()) }
    var made by rememberSaveable { mutableStateOf((loan?.paymentsMade ?: 0).toString()) }
    val focus = remember { FocusRequester() }

    val p = Money.parse(principal) ?: 0
    val r = rate.replace(',', '.').toDoubleOrNull() ?: 0.0
    val n = term.toIntOrNull() ?: 0
    val auto = Analytics.annuity(p, r, n)
    val shownMonthly = if (manualMonthly || auto <= 0) monthly else Money.toInput(auto)
    val m = Money.parse(shownMonthly) ?: 0
    val payDay = (day.toIntOrNull() ?: 0).coerceIn(0, 31)
    val paymentsMade = (made.toIntOrNull() ?: 0).coerceIn(0, n.coerceAtLeast(0))
    val valid = title.isNotBlank() && p > 0 && n > 0 && m > 0 && payDay in 1..31

    FormSheet(
        title = loan?.title ?: "Новый кредит",
        accent = Palette.Loans,
        confirm = "Сохранить",
        enabled = valid,
        onConfirm = {
            val base = loan ?: LoanEntity(title = "", principal = 0, rate = 0.0, termMonths = 0, monthly = 0, startDate = 0, paymentDay = 1)
            val paid = if (loan == null) m * paymentsMade else loan.paidTotal + (paymentsMade - loan.paymentsMade) * m
            val total = m * n
            actions.saveLoan(
                base.copy(
                    title = title.trim(),
                    principal = p,
                    rate = r,
                    termMonths = n,
                    monthly = m,
                    startDate = Dates.startOf(start),
                    paymentDay = payDay,
                    paymentsMade = paymentsMade,
                    paidTotal = paid.coerceAtLeast(0),
                    closed = total in 1..paid,
                ),
                creditToBalance = false,
            )
        },
        onDismiss = onDismiss,
    ) {
        if (loan == null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                presets.forEach { s -> Pick(s, title == s, Palette.Loans, { title = s }) }
            }
        }
        TextInput(title, { title = it.take(40) }, "Название")
        AmountField(principal, { principal = it }, "Сумма кредита", currency, focusRequester = focus)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextInput(rate, { rate = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(6) }, "Ставка, %", Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            TextInput(term, { term = digits(it, 3) }, "Срок, мес", Modifier.weight(1f), keyboardType = KeyboardType.Number)
        }
        AmountField(
            shownMonthly,
            {
                monthly = it
                manualMonthly = it.isNotEmpty()
            },
            "Платёж в месяц",
            currency,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextInput(day, { day = digits(it, 2) }, "День платежа", Modifier.weight(1f), keyboardType = KeyboardType.Number)
            TextInput(made, { made = digits(it, 3) }, "Уже внесено", Modifier.weight(1f), keyboardType = KeyboardType.Number)
        }
        DateField(start, { if (it != null) start = it }, "Дата выдачи", clearable = false)
        if (m > 0 && n > 0) {
            Text(
                "Итого ${Money.format(m * n, currency)} · переплата ${Money.format((m * n - p).coerceAtLeast(0), currency)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    LaunchedEffect(Unit) { if (loan == null) runCatching { focus.requestFocus() } }
}
