package com.fingrad.app.ui.debts

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Handshake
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.fingrad.app.ui.components.AmountDialog
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.Chip
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.DateField
import com.fingrad.app.ui.components.EmptyState
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.IconBadge
import com.fingrad.app.ui.components.PillToggle
import com.fingrad.app.ui.components.ProgressLine
import com.fingrad.app.ui.components.SubScreen
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.IsoColumn
import com.fingrad.app.ui.iso.IsoColumns
import com.fingrad.app.ui.iso.lighten
import com.fingrad.app.ui.theme.Palette
import java.time.LocalDate

private sealed interface DebtDialog {
    data class Edit(val debt: DebtEntity?, val iOwe: Boolean) : DebtDialog
    data class Repay(val debt: DebtEntity) : DebtDialog
    data class Delete(val debt: DebtEntity) : DebtDialog
}

private val avatarColors = listOf(Palette.Blue, Palette.Orange, Palette.Teal, Palette.Purple, Palette.Pink, Palette.Green)

@Composable
fun DebtsScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val cur = data.settings.currency
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var dialog by remember { mutableStateOf<DebtDialog?>(null) }
    val iOwe = tab == 0
    val openIOwe = data.debts.filter { !it.closed && it.iOwe }.sumOf { Analytics.debtLeft(it) }
    val openOwed = data.debts.filter { !it.closed && !it.iOwe }.sumOf { Analytics.debtLeft(it) }
    val list = data.debts.filter { it.iOwe == iOwe }
    val open = list.filter { !it.closed }
    val closed = list.filter { it.closed }

    SubScreen(
        "Долги", "Кому должны вы и кто должен вам", onBack,
        if (iOwe) "Я занял" else "Я дал в долг", { dialog = DebtDialog.Edit(null, iOwe) },
        if (iOwe) Palette.Red else Palette.Green,
    ) {
        item {
            FgCard(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
            ) {
                IsoColumns(
                    listOf(
                        IsoColumn("Я должен", openIOwe, Palette.Red, Money.compact(openIOwe)),
                        IsoColumn("Мне должны", openOwed, Palette.Green, Money.compact(openOwed)),
                    ),
                    Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                )
                val diff = openOwed - openIOwe
                Text(
                    when {
                        diff > 0 -> "Вам должны больше на ${Money.format(diff, cur)}"
                        diff < 0 -> "Вы должны больше на ${Money.format(-diff, cur)}"
                        else -> "Баланс долгов нулевой"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    color = if (diff >= 0) Palette.Green else Palette.Red,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
        item {
            PillToggle(
                listOf("Я должен", "Мне должны"), tab, { tab = it },
                Modifier.padding(horizontal = 20.dp),
                colors = listOf(Palette.Red, Palette.Green),
            )
        }
        if (open.isEmpty()) {
            item {
                EmptyState(
                    if (iOwe) "Вы никому не должны" else "Вам никто не должен",
                    "Записывайте долги, чтобы не забыть, кто, сколько и до какого числа",
                    art = { IconBadge(Icons.Rounded.Handshake, if (iOwe) Palette.Red else Palette.Green, size = 60.dp) },
                )
            }
        }
        items(open, key = { it.id }) { d ->
            DebtCard(
                d, cur, today,
                onRepay = { dialog = DebtDialog.Repay(d) },
                onClose = { actions.repayDebt(d.id, Analytics.debtLeft(d)) },
                onEdit = { dialog = DebtDialog.Edit(d, d.iOwe) },
                onDelete = { dialog = DebtDialog.Delete(d) },
            )
        }
        if (closed.isNotEmpty()) {
            item {
                Text(
                    "Погашенные",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
            items(closed, key = { it.id }) { d ->
                FgCard(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth(),
                    padding = 12.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(d.person, 36)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.person, fontWeight = FontWeight.Bold)
                            Text("${Money.format(d.amount, cur)} · погашен ✓", style = MaterialTheme.typography.bodySmall, color = Palette.Green)
                        }
                        TextButton(onClick = { dialog = DebtDialog.Delete(d) }) { Text("Убрать") }
                    }
                }
            }
        }
    }

    when (val d = dialog) {
        is DebtDialog.Edit -> DebtEditor(d.debt, d.iOwe, cur, onSave = actions::saveDebt, onDismiss = { dialog = null })
        is DebtDialog.Repay -> AmountDialog(
            if (d.debt.iOwe) "Возвращаю: ${d.debt.person}" else "Мне вернул: ${d.debt.person}",
            cur, { actions.repayDebt(d.debt.id, it) }, { dialog = null },
            initial = Analytics.debtLeft(d.debt), max = Analytics.debtLeft(d.debt),
            confirm = "Записать", accent = if (d.debt.iOwe) Palette.Red else Palette.Green,
        )
        is DebtDialog.Delete -> ConfirmDialog(
            "Удалить запись о долге?", "${d.debt.person}: ${Money.format(d.debt.amount, cur)}", "Удалить",
            { actions.deleteDebt(d.debt) }, { dialog = null }, destructive = true,
        )
        null -> Unit
    }
}

@Composable
private fun Avatar(name: String, sizeDp: Int) {
    val color = avatarColors[(name.hashCode() and 0x7fffffff) % avatarColors.size]
    Box(
        Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(color.lighten(0.2f), color))),
        contentAlignment = Alignment.Center,
    ) {
        Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = Color.White, fontWeight = FontWeight.Black, fontSize = (sizeDp * 0.45f).sp)
    }
}

@Composable
private fun DebtCard(
    d: DebtEntity,
    cur: Currency,
    today: LocalDate,
    onRepay: () -> Unit,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val left = Analytics.debtLeft(d)
    val color = if (d.iOwe) Palette.Red else Palette.Green
    val due = d.dueDate?.let { Dates.toDate(it) }
    val overdue = due != null && due.isBefore(today)
    var menu by remember { mutableStateOf(false) }
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(d.person, 46)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(d.person, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (d.note.isNotBlank()) d.note else "с ${Dates.dayMonth(Dates.toDate(d.createdAt), today)}",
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
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(Money.format(left, cur), fontSize = 26.sp, fontWeight = FontWeight.Black, color = color, modifier = Modifier.weight(1f), maxLines = 1)
            if (due != null) Chip(if (overdue) "Просрочен с ${Dates.dayMonth(due, today)}" else "до ${Dates.dayMonth(due, today)}", if (overdue) Palette.Red else Palette.Blue)
        }
        if (d.returned > 0) {
            Spacer(Modifier.height(6.dp))
            ProgressLine(d.returned.toFloat() / d.amount, color)
            Spacer(Modifier.height(4.dp))
            Text(
                "Возвращено ${Money.format(d.returned, cur)} из ${Money.format(d.amount, cur)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRepay, modifier = Modifier.weight(1f)) { Text("Часть", fontWeight = FontWeight.Bold) }
            Button(onClick = onClose, colors = ButtonDefaults.buttonColors(containerColor = color), modifier = Modifier.weight(1.4f)) {
                Text(if (d.iOwe) "Вернул всё" else "Мне вернули", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun DebtEditor(
    debt: DebtEntity?,
    iOwe: Boolean,
    cur: Currency,
    onSave: (DebtEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var person by rememberSaveable { mutableStateOf(debt?.person ?: "") }
    var amount by rememberSaveable { mutableStateOf(Money.toInput(debt?.amount ?: 0)) }
    var note by rememberSaveable { mutableStateOf(debt?.note ?: "") }
    var due by rememberSaveable { mutableStateOf(debt?.dueDate?.let { Dates.toDate(it) }) }
    var affects by rememberSaveable { mutableStateOf(debt?.affectsBalance ?: true) }
    val value = Money.parse(amount) ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (debt != null) "Изменить долг" else if (iOwe) "Я занял деньги" else "Я дал в долг",
                fontWeight = FontWeight.ExtraBold,
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextInput(person, { person = it.take(40) }, if (iOwe) "У кого занял" else "Кому дал")
                AmountField(amount, { amount = it }, "Сумма", cur)
                DateField(due, { due = it }, "Вернуть до (необязательно)")
                TextInput(note, { note = it.take(60) }, "Комментарий")
                if (debt == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(affects, { affects = it })
                        Text(
                            if (iOwe) "Деньги поступили в мой баланс" else "Деньги ушли из моего баланса",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = debt ?: DebtEntity(person = "", amount = 0, iOwe = iOwe, affectsBalance = affects, createdAt = System.currentTimeMillis())
                    onSave(
                        base.copy(
                            person = person.trim(),
                            amount = value,
                            note = note.trim(),
                            dueDate = due?.let { Dates.startOf(it) },
                            closed = base.returned >= value,
                        ),
                    )
                    onDismiss()
                },
                enabled = person.isNotBlank() && value > 0,
                colors = ButtonDefaults.buttonColors(containerColor = if (iOwe) Palette.Red else Palette.Green),
            ) { Text("Сохранить", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
