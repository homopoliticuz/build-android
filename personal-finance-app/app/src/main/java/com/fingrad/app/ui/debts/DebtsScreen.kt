package com.fingrad.app.ui.debts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.DebtEntity
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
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
import com.fingrad.app.ui.components.SectionScreen
import com.fingrad.app.ui.components.Segmented
import com.fingrad.app.ui.components.StatRow
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.coinStack
import com.fingrad.app.ui.theme.Palette
import java.time.LocalDate
import kotlin.math.max

/** I owe: ochre. Owed to me: green, it is money that will come in. */
private fun debtColor(iOwe: Boolean) = if (iOwe) Palette.Debts else Palette.Income

@Composable
fun DebtsScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val currency = data.settings.currency
    val overview = remember(data) { Analytics.overview(data) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val iOwe = tab == 0
    val open = remember(data, tab) {
        data.debts.filter { !it.closed && it.iOwe == iOwe }.sortedWith(compareBy({ it.dueDate == null }, { it.dueDate ?: 0 }))
    }
    val closed = remember(data, tab) { data.debts.filter { it.closed && it.iOwe == iOwe } }
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<DebtEntity?>(null) }
    var openId by remember { mutableStateOf<Long?>(null) }

    SectionScreen(Section.DEBTS.title, Palette.Debts, onBack, onAdd = { creating = true }) {
        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Caption("Я должен")
                        AutoText(Money.format(overview.iOwe, currency), color = Palette.Debts, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Caption("Мне должны")
                        AutoText(Money.format(overview.owedToMe, currency), color = Palette.Income, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    val m = max(1L, max(overview.iOwe, overview.owedToMe))
                    Canvas(Modifier.size(width = 120.dp, height = 120.dp)) {
                        val rx = size.width * 0.2f
                        val baseY = size.height - rx * 0.6f
                        val maxH = baseY - rx * 0.6f - 4f
                        coinStack(Offset(size.width * 0.3f, baseY), rx, max(rx * 0.25f, maxH * overview.iOwe / m), Palette.Debts)
                        coinStack(Offset(size.width * 0.72f, baseY), rx, max(rx * 0.25f, maxH * overview.owedToMe / m), Palette.Income)
                    }
                }
            }
        }
        item { Segmented(listOf("Я должен", "Мне должны"), tab, { tab = it }) }
        item {
            Panel(padding = 6.dp) {
                if (open.isEmpty()) Hint("Пусто")
                open.forEach { d -> DebtRow(d, currency, today) { openId = d.id } }
            }
        }
        if (closed.isNotEmpty()) {
            item { GroupTitle("Закрытые") }
            item {
                Panel(padding = 6.dp) {
                    closed.take(10).forEach { d -> DebtRow(d, currency, today) { openId = d.id } }
                }
            }
        }
    }

    if (creating) DebtForm(null, iOwe, currency, actions, onDismiss = { creating = false })
    editing?.let { d -> DebtForm(d, d.iOwe, currency, actions, onDismiss = { editing = null }) }
    openId?.let { id ->
        val debt = data.debts.firstOrNull { it.id == id }
        if (debt == null) {
            openId = null
        } else {
            DebtSheet(
                debt, currency, actions,
                onEdit = {
                    openId = null
                    editing = debt
                },
                onDismiss = { openId = null },
            )
        }
    }
}

@Composable
private fun DebtRow(d: DebtEntity, currency: Currency, today: LocalDate, onClick: () -> Unit) {
    val left = Analytics.debtLeft(d)
    val due = d.dueDate?.let { Dates.toDate(it) }
    val late = !d.closed && due != null && due.isBefore(today)
    val color = if (d.closed) MaterialTheme.colorScheme.onSurfaceVariant else debtColor(d.iOwe)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconDot(if (d.iOwe) Icons.AutoMirrored.Rounded.CallReceived else Icons.AutoMirrored.Rounded.CallMade, color)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(d.person, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (d.closed) "Закрыт" else Money.format(left, currency),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (d.closed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (!d.closed) {
                Text(
                    when {
                        due == null -> d.note.ifBlank { "Без срока" }
                        late -> "Просрочен · ${Dates.dayShort(due)}"
                        else -> "До ${Dates.dayMonth(due, today)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (late) Palette.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (d.returned > 0) {
                    Spacer(Modifier.height(6.dp))
                    Bar(d.returned.toFloat() / d.amount, color, height = 4.dp)
                }
            }
        }
    }
}

@Composable
private fun DebtSheet(d: DebtEntity, currency: Currency, actions: FinanceActions, onEdit: () -> Unit, onDismiss: () -> Unit) {
    val today = LocalToday.current
    val left = Analytics.debtLeft(d)
    val color = debtColor(d.iOwe)
    var paying by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    InfoSheet(d.person, onDismiss, onEdit = onEdit, onDelete = { deleting = true }) {
        Caption(if (d.iOwe) "Я должен" else "Мне должны")
        AutoText(Money.format(left, currency), color = color, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Bar(if (d.amount > 0) d.returned.toFloat() / d.amount else 0f, color)
        StatRow(
            "Сумма" to Money.format(d.amount, currency),
            "Срок" to (d.dueDate?.let { Dates.dayMonth(Dates.toDate(it), today) } ?: "—"),
        )
        if (d.note.isNotBlank()) Text(d.note, style = MaterialTheme.typography.bodyMedium)
        if (!d.closed) {
            ActionButton(if (d.iOwe) "Вернул" else "Мне вернули", color, { paying = true }, Modifier.fillMaxWidth())
        }
    }
    if (paying) {
        AmountDialog(
            if (d.iOwe) "Вернул" else "Мне вернули", currency,
            onConfirm = { actions.repayDebt(d.id, it) },
            onDismiss = { paying = false },
            initial = left,
            max = left,
            accent = color,
        )
    }
    if (deleting) {
        ConfirmDialog(
            "Удалить долг?", d.person, "Удалить",
            onConfirm = {
                actions.deleteDebt(d)
                onDismiss()
            },
            onDismiss = { deleting = false },
            destructive = true,
        )
    }
}

@Composable
private fun DebtForm(debt: DebtEntity?, iOweDefault: Boolean, currency: Currency, actions: FinanceActions, onDismiss: () -> Unit) {
    var iOwe by rememberSaveable { mutableStateOf(debt?.iOwe ?: iOweDefault) }
    var person by rememberSaveable { mutableStateOf(debt?.person ?: "") }
    var amount by rememberSaveable { mutableStateOf(Money.toInput(debt?.amount ?: 0)) }
    var due by remember { mutableStateOf(debt?.dueDate?.let { Dates.toDate(it) }) }
    var note by rememberSaveable { mutableStateOf(debt?.note ?: "") }
    val value = Money.parse(amount) ?: 0
    FormSheet(
        title = debt?.person ?: "Новый долг",
        accent = debtColor(iOwe),
        confirm = "Сохранить",
        enabled = person.isNotBlank() && value > 0,
        onConfirm = {
            val base = debt ?: DebtEntity(person = "", amount = 0, iOwe = iOwe, affectsBalance = false, createdAt = System.currentTimeMillis())
            actions.saveDebt(
                base.copy(
                    person = person.trim(),
                    amount = value,
                    iOwe = iOwe,
                    dueDate = due?.let { Dates.startOf(it) },
                    note = note.trim(),
                    closed = base.returned >= value,
                ),
            )
        },
        onDismiss = onDismiss,
    ) {
        if (debt == null) Segmented(listOf("Я должен", "Мне должны"), if (iOwe) 0 else 1, { iOwe = it == 0 })
        TextInput(person, { person = it.take(40) }, if (iOwe) "Кому" else "Кто")
        AmountField(amount, { amount = it }, "Сумма", currency)
        DateField(due, { due = it }, "Вернуть до")
        TextInput(note, { note = it.take(80) }, "Заметка")
    }
}
