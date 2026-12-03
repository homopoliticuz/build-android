package com.fingrad.app.ui.bills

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.fingrad.app.data.db.BillEntity
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.BillStatus
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.components.AmountDialog
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.Banner
import com.fingrad.app.ui.components.BigNumber
import com.fingrad.app.ui.components.CategoryBadge
import com.fingrad.app.ui.components.Chip
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.SubScreen
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.IsoProgress
import com.fingrad.app.ui.theme.Palette

private sealed interface BillDialog {
    data class Edit(val bill: BillEntity?, val preset: Pair<String, Category>? = null) : BillDialog
    data class Pay(val bill: BillEntity) : BillDialog
    data class Delete(val bill: BillEntity) : BillDialog
}

private val templates = listOf(
    "Свет" to Category.UTILITIES,
    "Газ" to Category.UTILITIES,
    "Вода" to Category.UTILITIES,
    "Отопление" to Category.UTILITIES,
    "Вывоз мусора" to Category.UTILITIES,
    "Интернет" to Category.INTERNET,
    "Мобильная связь" to Category.INTERNET,
    "Аренда" to Category.RENT,
    "Подписки" to Category.SUBSCRIPTIONS,
    "Спортзал" to Category.SPORT,
    "Детский сад" to Category.KIDS,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillsScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val cur = data.settings.currency
    var dialog by remember { mutableStateOf<BillDialog?>(null) }
    val statuses = remember(data, today) { Analytics.billStatuses(data, today) }
    val total = statuses.sumOf { it.bill.amount }
    val paidSum = statuses.filter { it.paid }.sumOf { it.bill.amount }
    val paid = statuses.count { it.paid }

    SubScreen(
        "Платежи", "Коммуналка, связь и всё регулярное", onBack,
        "Новый платёж", { dialog = BillDialog.Edit(null) }, Palette.Teal,
    ) {
        item {
            FgCard(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
            ) {
                Banner("Обязательные платежи", Palette.Teal)
                Spacer(Modifier.height(8.dp))
                Text(Money.format(total, cur), fontSize = 30.sp, fontWeight = FontWeight.Black, maxLines = 1)
                Text("в месяц", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                IsoProgress(
                    if (total > 0) paidSum.toFloat() / total else 0f,
                    Modifier
                        .fillMaxWidth()
                        .height(30.dp),
                    doneColor = Palette.Teal,
                )
                Spacer(Modifier.height(10.dp))
                Row {
                    BigNumber("$paid из ${statuses.size}", "оплачено", Palette.Teal, Modifier.weight(1f), size = 20)
                    BigNumber(Money.compact(total - paidSum, cur), "осталось оплатить", Palette.Orange, Modifier.weight(1f), size = 20)
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("Быстро добавить", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    templates.filter { t -> data.bills.none { it.title == t.first } }.forEach { t ->
                        Text(
                            "+ ${t.first}",
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(t.second.color.copy(alpha = 0.14f))
                                .clickable { dialog = BillDialog.Edit(null, t) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            color = t.second.color,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
        items(statuses, key = { it.bill.id }) { s ->
            BillCard(
                s, cur,
                onPay = { dialog = BillDialog.Pay(s.bill) },
                onEdit = { dialog = BillDialog.Edit(s.bill) },
                onDelete = { dialog = BillDialog.Delete(s.bill) },
            )
        }
    }

    when (val d = dialog) {
        is BillDialog.Edit -> BillEditor(d.bill, d.preset, cur, onSave = actions::saveBill, onDismiss = { dialog = null })
        is BillDialog.Pay -> AmountDialog(
            "Оплата: ${d.bill.title}", cur, { actions.payBill(d.bill.id, it) }, { dialog = null },
            initial = d.bill.amount, confirm = "Оплатить",
            hint = "Сумму можно поправить, если в этом месяце она другая", accent = Palette.Teal,
        )
        is BillDialog.Delete -> ConfirmDialog(
            "Удалить «${d.bill.title}»?", "Платёж перестанет появляться каждый месяц.", "Удалить",
            { actions.deleteBill(d.bill) }, { dialog = null }, destructive = true,
        )
        null -> Unit
    }
}

@Composable
private fun BillCard(s: BillStatus, cur: Currency, onPay: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val c = Category.of(s.bill.category)
    var menu by remember { mutableStateOf(false) }
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
        padding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryBadge(c, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.bill.title, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${Money.format(s.bill.amount, cur)} · ${s.bill.day} числа",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                when {
                    s.paid -> Chip("Оплачено ✓", Palette.Green)
                    s.overdue -> Chip("Просрочено на ${-s.daysLeft} дн.", Palette.Red)
                    s.daysLeft == 0 -> Chip("Сегодня", Palette.Orange)
                    s.daysLeft <= 3 -> Chip("Через ${s.daysLeft} дн.", Palette.Orange)
                    else -> Chip("Через ${s.daysLeft} дн.", Palette.Blue)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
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
                if (!s.paid) {
                    Button(
                        onClick = onPay,
                        colors = ButtonDefaults.buttonColors(containerColor = if (s.overdue) Palette.Red else Palette.Teal),
                    ) { Text("Оплатить", fontWeight = FontWeight.ExtraBold) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BillEditor(
    bill: BillEntity?,
    preset: Pair<String, Category>?,
    cur: Currency,
    onSave: (BillEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(bill?.title ?: preset?.first ?: "") }
    var amount by rememberSaveable { mutableStateOf(Money.toInput(bill?.amount ?: 0)) }
    var category by rememberSaveable { mutableStateOf(bill?.category ?: preset?.second?.id ?: Category.UTILITIES.id) }
    var day by rememberSaveable { mutableFloatStateOf((bill?.day ?: 10).toFloat()) }
    val value = Money.parse(amount) ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (bill == null) "Новый платёж" else "Изменить платёж", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextInput(title, { title = it.take(40) }, "Название")
                AmountField(amount, { amount = it }, "Сумма в месяц", cur)
                Text("Оплачивать до ${day.toInt()} числа", fontWeight = FontWeight.Bold)
                Slider(day, { day = it }, valueRange = 1f..31f, steps = 29)
                Text("Категория", fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Category.billCategories.forEach { c ->
                        val active = c.id == category
                        Text(
                            c.title,
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) c.color else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { category = c.id }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = bill ?: BillEntity(title = "", amount = 0, category = category, day = 1)
                    onSave(base.copy(title = title.trim(), amount = value, category = category, day = day.toInt().coerceIn(1, 31)))
                    onDismiss()
                },
                enabled = title.isNotBlank() && value > 0,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Teal),
            ) { Text("Сохранить", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
