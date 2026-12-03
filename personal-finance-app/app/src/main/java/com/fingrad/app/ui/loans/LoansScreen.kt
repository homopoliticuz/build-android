package com.fingrad.app.ui.loans

import com.fingrad.app.ui.components.AutoText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import com.fingrad.app.ui.components.AmountDialog
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.Banner
import com.fingrad.app.ui.components.BigNumber
import com.fingrad.app.ui.components.Chip
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.DateField
import com.fingrad.app.ui.components.EmptyState
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.IconBadge
import com.fingrad.app.ui.components.SubScreen
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.IsoProgress
import com.fingrad.app.ui.theme.Palette
import java.time.LocalDate

private sealed interface LoanDialog {
    data class Edit(val loan: LoanEntity?) : LoanDialog
    data class Pay(val info: LoanInfo) : LoanDialog
    data class Delete(val loan: LoanEntity) : LoanDialog
}

@Composable
fun LoansScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val cur = data.settings.currency
    var dialog by remember { mutableStateOf<LoanDialog?>(null) }
    val infos = remember(data, today) { data.loans.map { Analytics.loanInfo(it, today) } }
    val open = infos.filter { !it.loan.closed }
    val closed = infos.filter { it.loan.closed }
    val totalLeft = open.sumOf { it.remaining }
    val totalAll = open.sumOf { it.total }
    val monthly = open.sumOf { it.loan.monthly }

    SubScreen(
        "Кредиты", "Платежи, остаток и переплата", onBack,
        "Добавить кредит", { dialog = LoanDialog.Edit(null) }, Palette.Red,
    ) {
        item {
            FgCard(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
            ) {
                Banner("Осталось выплатить", Palette.Red)
                Spacer(Modifier.height(8.dp))
                AutoText(Money.format(totalLeft, cur), fontSize = 30.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(10.dp))
                IsoProgress(
                    if (totalAll > 0) 1f - totalLeft.toFloat() / totalAll else 0f,
                    Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    doneColor = Palette.Green,
                )
                Spacer(Modifier.height(10.dp))
                Row {
                    BigNumber(Money.compact(monthly, cur), "платёж в месяц", Palette.Orange, Modifier.weight(1f), size = 20)
                    BigNumber("${open.size}", "активных кредитов", Palette.Blue, Modifier.weight(1f), size = 20)
                }
            }
        }
        if (infos.isEmpty()) {
            item {
                EmptyState(
                    "Кредитов нет — отлично!",
                    "Если есть кредит или рассрочка, добавьте его: покажем график, остаток и переплату",
                    art = { IconBadge(Icons.Rounded.AccountBalance, Palette.Red, size = 60.dp) },
                )
            }
        }
        items(open, key = { it.loan.id }) { info ->
            LoanCard(
                info, cur, today,
                onPay = { dialog = LoanDialog.Pay(info) },
                onEdit = { dialog = LoanDialog.Edit(info.loan) },
                onDelete = { dialog = LoanDialog.Delete(info.loan) },
            )
        }
        if (closed.isNotEmpty()) {
            item {
                Text(
                    "Закрытые кредиты ✓",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
            items(closed, key = { it.loan.id }) { info ->
                FgCard(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth(),
                    padding = 14.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.AccountBalance, Palette.Green, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(info.loan.title, fontWeight = FontWeight.ExtraBold)
                            Text("Выплачено ${Money.format(info.loan.paidTotal, cur)}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { dialog = LoanDialog.Delete(info.loan) }) { Text("Убрать") }
                    }
                }
            }
        }
    }

    when (val d = dialog) {
        is LoanDialog.Edit -> LoanEditor(d.loan, cur, onSave = actions::saveLoan, onDismiss = { dialog = null })
        is LoanDialog.Pay -> AmountDialog(
            "Платёж: ${d.info.loan.title}", cur, { actions.payLoan(d.info.loan.id, it) }, { dialog = null },
            initial = minOf(d.info.loan.monthly, d.info.remaining).coerceAtLeast(0),
            confirm = "Внести", hint = "Запишем как расход «Кредит»", accent = Palette.Red,
        )
        is LoanDialog.Delete -> ConfirmDialog(
            "Удалить «${d.loan.title}»?", "История платежей останется в операциях.", "Удалить",
            { actions.deleteLoan(d.loan) }, { dialog = null }, destructive = true,
        )
        null -> Unit
    }
}

@Composable
private fun LoanCard(
    info: LoanInfo,
    cur: Currency,
    today: LocalDate,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val l = info.loan
    var menu by remember { mutableStateOf(false) }
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.AccountBalance, Palette.Red, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(l.title, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${Money.format(l.principal, cur)} · ${formatRate(l.rate)}% · ${l.termMonths} ${Dates.monthsWord(l.termMonths)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "Ещё") }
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
        Spacer(Modifier.height(12.dp))
        IsoProgress(
            info.progress,
            Modifier
                .fillMaxWidth()
                .height(30.dp),
            doneColor = Palette.Green,
        )
        Spacer(Modifier.height(6.dp))
        Row {
            Text(
                "Выплачено ${(info.progress * 100).toInt()}%",
                fontWeight = FontWeight.ExtraBold,
                color = Palette.Green,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${l.paymentsMade} из ${l.termMonths} платежей",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigNumber(Money.compact(info.remaining, cur), "осталось", Palette.Red, Modifier.weight(1f), size = 18)
            BigNumber(Money.compact(l.monthly, cur), "в месяц", Palette.Orange, Modifier.weight(1f), size = 18)
            BigNumber(Money.compact(info.overpay, cur), "переплата", Palette.Purple, Modifier.weight(1f), size = 18)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Следующий платёж", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Dates.dayMonth(info.nextDate, today), fontWeight = FontWeight.ExtraBold)
                if (info.overdue) Chip("Просрочен", Palette.Red)
            }
            Button(onClick = onPay, colors = ButtonDefaults.buttonColors(containerColor = Palette.Red)) {
                Text("Внести платёж", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

private fun formatRate(r: Double): String =
    if (r == r.toLong().toDouble()) r.toLong().toString() else String.format(java.util.Locale.US, "%.1f", r).replace('.', ',')

@Composable
private fun LoanEditor(
    loan: LoanEntity?,
    cur: Currency,
    onSave: (LoanEntity, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(loan?.title ?: "") }
    var principal by rememberSaveable { mutableStateOf(Money.toInput(loan?.principal ?: 0)) }
    var rate by rememberSaveable { mutableStateOf(loan?.rate?.let { formatRate(it) } ?: "") }
    var term by rememberSaveable { mutableStateOf(loan?.termMonths?.toString() ?: "12") }
    var start by rememberSaveable { mutableStateOf(loan?.startDate?.let { Dates.toDate(it) } ?: LocalDate.now()) }
    var day by rememberSaveable { mutableStateOf((loan?.paymentDay ?: LocalDate.now().dayOfMonth).toString()) }
    var paid by rememberSaveable { mutableStateOf((loan?.paymentsMade ?: 0).toString()) }
    var monthlyText by rememberSaveable { mutableStateOf(Money.toInput(loan?.monthly ?: 0)) }
    var monthlyEdited by rememberSaveable { mutableStateOf(loan != null) }
    var credit by rememberSaveable { mutableStateOf(false) }

    val p = Money.parse(principal) ?: 0
    val r = rate.replace(',', '.').toDoubleOrNull() ?: 0.0
    val n = term.toIntOrNull() ?: 0
    val auto = Analytics.annuity(p, r, n)
    val monthly = if (monthlyEdited) Money.parse(monthlyText) ?: 0 else auto

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (loan == null) "Новый кредит" else "Изменить кредит", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextInput(title, { title = it.take(40) }, "Название (банк, товар)")
                AmountField(principal, { principal = it }, "Сумма кредита", cur)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextInput(rate, { rate = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(6) }, "Ставка, %", Modifier.weight(1f), KeyboardType.Decimal)
                    TextInput(term, { term = it.filter(Char::isDigit).take(3) }, "Срок, мес.", Modifier.weight(1f), KeyboardType.Number)
                }
                DateField(start, { start = it ?: LocalDate.now() }, "Дата выдачи", clearable = false)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextInput(day, { day = it.filter(Char::isDigit).take(2) }, "День платежа", Modifier.weight(1f), KeyboardType.Number)
                    TextInput(paid, { paid = it.filter(Char::isDigit).take(3) }, "Уже внесено", Modifier.weight(1f), KeyboardType.Number)
                }
                AmountField(
                    if (monthlyEdited) monthlyText else Money.toInput(auto),
                    {
                        monthlyEdited = true
                        monthlyText = it
                    },
                    "Ежемесячный платёж",
                    cur,
                    supporting = if (!monthlyEdited) "Рассчитан автоматически (аннуитет), можно изменить" else null,
                )
                if (loan == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(credit, { credit = it })
                        Text("Зачислить сумму кредита в свободные деньги", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val made = paid.toIntOrNull()?.coerceIn(0, n) ?: 0
                    val base = loan ?: LoanEntity(title = "", principal = 0, rate = 0.0, termMonths = 0, monthly = 0, startDate = 0, paymentDay = 1)
                    val paidTotal = if (loan == null) monthly * made else base.paidTotal
                    onSave(
                        base.copy(
                            title = title.trim(),
                            principal = p,
                            rate = r,
                            termMonths = n,
                            monthly = monthly,
                            startDate = Dates.startOf(start),
                            paymentDay = (day.toIntOrNull() ?: 1).coerceIn(1, 31),
                            paymentsMade = made,
                            paidTotal = if (loan != null && made != loan.paymentsMade) monthly * made else paidTotal,
                            closed = made >= n && n > 0,
                        ),
                        credit,
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank() && p > 0 && n > 0 && monthly > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Red),
            ) { Text("Сохранить", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
