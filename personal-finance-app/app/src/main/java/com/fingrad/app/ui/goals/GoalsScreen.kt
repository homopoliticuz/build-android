package com.fingrad.app.ui.goals

import com.fingrad.app.ui.components.AutoText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.fingrad.app.data.db.GoalEntity
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.GoalColors
import com.fingrad.app.domain.GoalIcon
import com.fingrad.app.domain.GoalInfo
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.components.AmountDialog
import com.fingrad.app.ui.components.AmountField
import com.fingrad.app.ui.components.Banner
import com.fingrad.app.ui.components.Chip
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.DateField
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.IconBadge
import com.fingrad.app.ui.components.ProgressLine
import com.fingrad.app.ui.components.SubScreen
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.IsoBuilding
import com.fingrad.app.ui.iso.IsoCoins
import com.fingrad.app.ui.theme.Palette
import java.time.YearMonth

private sealed interface GoalDialog {
    data class Edit(val goal: GoalEntity?, val preset: Pair<String, GoalIcon>? = null) : GoalDialog
    data class Deposit(val goal: GoalEntity) : GoalDialog
    data class Withdraw(val goal: GoalEntity) : GoalDialog
    data class Delete(val goal: GoalEntity) : GoalDialog
    data class Purchase(val goal: GoalEntity) : GoalDialog
}

private val suggestions = listOf(
    "Подушка безопасности" to GoalIcon.SHIELD,
    "Отпуск" to GoalIcon.TRAVEL,
    "Новый телефон" to GoalIcon.PHONE,
    "Автомобиль" to GoalIcon.CAR,
    "Своё жильё" to GoalIcon.HOUSE,
)

@Composable
fun GoalsScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val cur = data.settings.currency
    var dialog by remember { mutableStateOf<GoalDialog?>(null) }
    val infos = remember(data, today) { data.goals.map { Analytics.goalInfo(it, today) } }
    val active = infos.filter { !it.goal.completed }
    val done = infos.filter { it.goal.completed }
    val total = active.sumOf { it.goal.saved }
    val monthSaved = remember(data, today) {
        val ym = YearMonth.from(today)
        Analytics.totals(data, ym.atDay(1), ym.atEndOfMonth()).saved
    }

    SubScreen(
        "Копилки и цели", "Откладывайте на мечту — здание растёт вместе с суммой", onBack,
        "Новая цель", { dialog = GoalDialog.Edit(null) }, Palette.Green,
    ) {
        item {
            FgCard(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Banner("Накоплено", Palette.Green)
                        Spacer(Modifier.height(8.dp))
                        AutoText(Money.format(total, cur), fontSize = 28.sp, fontWeight = FontWeight.Black)
                        Text(
                            if (monthSaved >= 0) "+${Money.format(monthSaved, cur)} в этом месяце" else "${Money.format(monthSaved, cur)} в этом месяце",
                            color = if (monthSaved >= 0) Palette.Green else Palette.Red,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    IsoCoins(
                        listOf(3, 6, 9).map { n -> if (total > 0) n else 1 },
                        Modifier.size(width = 120.dp, height = 96.dp),
                    )
                }
            }
        }
        if (active.isEmpty()) {
            item {
                FgCard(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth(),
                ) {
                    Text("С чего начать?", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Выберите цель — дальше просто пополняйте копилку",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    suggestions.forEach { (title, icon) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { dialog = GoalDialog.Edit(null, title to icon) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBadge(icon.icon, GoalColors.of(suggestions.indexOfFirst { it.first == title }), size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("+", fontWeight = FontWeight.Black, fontSize = 22.sp, color = Palette.Green)
                        }
                    }
                }
            }
        }
        items(active, key = { it.goal.id }) { info ->
            GoalCard(
                info, cur, today,
                onDeposit = { dialog = GoalDialog.Deposit(info.goal) },
                onWithdraw = { dialog = GoalDialog.Withdraw(info.goal) },
                onEdit = { dialog = GoalDialog.Edit(info.goal) },
                onDelete = { dialog = GoalDialog.Delete(info.goal) },
                onPurchase = { dialog = GoalDialog.Purchase(info.goal) },
            )
        }
        if (done.isNotEmpty()) {
            item {
                Text(
                    "Достигнутые цели 🎉",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
            items(done, key = { it.goal.id }) { info ->
                FgCard(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth(),
                    padding = 14.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(GoalIcon.of(info.goal.icon).icon, GoalColors.of(info.goal.color), size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(info.goal.title, fontWeight = FontWeight.ExtraBold)
                            Text("Цель достигнута", color = Palette.Green, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { dialog = GoalDialog.Delete(info.goal) }) { Text("Убрать") }
                    }
                }
            }
        }
    }

    when (val d = dialog) {
        is GoalDialog.Edit -> GoalEditor(d.goal, d.preset, cur, onSave = actions::saveGoal, onDismiss = { dialog = null })
        is GoalDialog.Deposit -> AmountDialog(
            "Пополнить «${d.goal.title}»", cur, { actions.deposit(d.goal.id, it) }, { dialog = null },
            confirm = "Отложить", hint = "Сумма перейдёт из свободных денег в копилку", accent = Palette.Green,
        )
        is GoalDialog.Withdraw -> AmountDialog(
            "Взять из «${d.goal.title}»", cur, { actions.withdraw(d.goal.id, it) }, { dialog = null },
            confirm = "Снять", hint = "Деньги вернутся в свободные", max = d.goal.saved, accent = Palette.Orange,
        )
        is GoalDialog.Delete -> ConfirmDialog(
            "Удалить «${d.goal.title}»?",
            if (d.goal.saved > 0) "${Money.format(d.goal.saved, cur)} вернутся в свободные деньги." else "Копилка пустая.",
            "Удалить", { actions.deleteGoal(d.goal) }, { dialog = null }, destructive = true,
        )
        is GoalDialog.Purchase -> ConfirmDialog(
            "Покупаем «${d.goal.title}»?",
            "${Money.format(d.goal.saved, cur)} будут записаны как расход «Покупка мечты», а цель — отмечена как достигнутая.",
            "Купить!", { actions.purchaseGoal(d.goal.id) }, { dialog = null },
        )
        null -> Unit
    }
}

@Composable
private fun GoalCard(
    info: GoalInfo,
    cur: Currency,
    today: java.time.LocalDate,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPurchase: () -> Unit,
) {
    val g = info.goal
    val color = GoalColors.of(g.color)
    var menu by remember { mutableStateOf(false) }
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
        padding = 14.dp,
    ) {
        Row {
            IsoBuilding(
                if (g.target > 0) info.progress else 0.35f,
                color,
                Modifier.size(width = 112.dp, height = 168.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(GoalIcon.of(g.icon).icon, null, tint = color, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        g.title,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        IconButton(onClick = { menu = true }, modifier = Modifier.size(32.dp)) { Icon(Icons.Rounded.MoreVert, "Ещё") }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem(text = { Text("Изменить") }, onClick = {
                                menu = false
                                onEdit()
                            })
                            DropdownMenuItem(text = { Text("Снять деньги") }, onClick = {
                                menu = false
                                onWithdraw()
                            })
                            DropdownMenuItem(text = { Text("Удалить", color = Palette.Red) }, onClick = {
                                menu = false
                                onDelete()
                            })
                        }
                    }
                }
                if (g.target > 0) {
                    Text(
                        "${(info.progress * 100).toInt()}%",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        color = color,
                    )
                    Text(
                        "${Money.format(g.saved, cur)} из ${Money.format(g.target, cur)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    ProgressLine(info.progress, color)
                    Spacer(Modifier.height(6.dp))
                    if (info.reached) {
                        Chip("Цель достигнута! 🎉", Palette.Green)
                    } else {
                        Text(
                            "Осталось ${Money.format(info.left, cur)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (info.perMonth != null && info.monthsLeft != null) {
                            Text(
                                "Откладывайте ${Money.compact(info.perMonth, cur)} в месяц · до ${Dates.dayMonth(Dates.toDate(g.deadline!!), today)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = color,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                } else {
                    Text(Money.format(g.saved, cur), fontSize = 24.sp, fontWeight = FontWeight.Black, color = color)
                    Text("Копилка без суммы цели", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onDeposit,
                colors = ButtonDefaults.buttonColors(containerColor = color),
                modifier = Modifier.weight(1f),
            ) { Text("Пополнить", fontWeight = FontWeight.ExtraBold) }
            if (info.reached) {
                Button(
                    onClick = onPurchase,
                    colors = ButtonDefaults.buttonColors(containerColor = Palette.Orange),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Celebration, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Купить", fontWeight = FontWeight.ExtraBold)
                }
            } else {
                OutlinedButton(onClick = onWithdraw, modifier = Modifier.weight(1f), enabled = g.saved > 0) {
                    Text("Снять", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalEditor(
    goal: GoalEntity?,
    preset: Pair<String, GoalIcon>?,
    cur: Currency,
    onSave: (GoalEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(goal?.title ?: preset?.first ?: "") }
    var target by rememberSaveable { mutableStateOf(Money.toInput(goal?.target ?: 0)) }
    var initial by rememberSaveable { mutableStateOf("") }
    var icon by rememberSaveable { mutableStateOf(goal?.icon ?: preset?.second?.key ?: GoalIcon.STAR.key) }
    var color by rememberSaveable { mutableStateOf(goal?.color ?: (preset?.let { suggestions.indexOfFirst { s -> s.first == it.first } } ?: 0)) }
    var deadline by rememberSaveable { mutableStateOf(goal?.deadline?.let { Dates.toDate(it) }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (goal == null) "Новая цель" else "Изменить цель", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TextInput(title, { title = it.take(40) }, "Название")
                Spacer(Modifier.height(8.dp))
                AmountField(target, { target = it }, "Сколько нужно (можно оставить пустым)", cur)
                if (goal == null) {
                    Spacer(Modifier.height(8.dp))
                    AmountField(initial, { initial = it }, "Уже накоплено", cur, supporting = "Эти деньги уже отложены отдельно")
                }
                Spacer(Modifier.height(8.dp))
                DateField(deadline, { deadline = it }, "Срок (необязательно)")
                Spacer(Modifier.height(12.dp))
                Text("Иконка", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoalIcon.entries.forEach { gi ->
                        val active = gi.key == icon
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (active) GoalColors.of(color) else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { icon = gi.key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(gi.icon, gi.title, tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Цвет здания", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalColors.all.forEachIndexed { i, c ->
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(3.dp, if (i == color) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                .clickable { color = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (i == color) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val t = Money.parse(target) ?: 0
                    val init = Money.parse(initial) ?: 0
                    onSave(
                        (goal ?: GoalEntity(title = "", target = 0, saved = init, icon = icon, color = color, createdAt = System.currentTimeMillis()))
                            .copy(
                                title = title.trim(),
                                target = t,
                                icon = icon,
                                color = color,
                                deadline = deadline?.let { Dates.startOf(it) },
                            ),
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Green),
            ) { Text("Сохранить", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
