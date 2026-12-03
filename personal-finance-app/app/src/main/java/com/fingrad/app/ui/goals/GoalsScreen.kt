package com.fingrad.app.ui.goals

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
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
import com.fingrad.app.domain.GoalIcon
import com.fingrad.app.domain.GoalInfo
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
import com.fingrad.app.ui.components.StatRow
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.iso.goalStairs
import com.fingrad.app.ui.theme.Palette
import java.time.LocalDate

@Composable
fun GoalsScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val currency = data.settings.currency
    val active = remember(data, today) { data.targets.filter { !it.completed }.map { Analytics.goalInfo(it, today) } }
    val done = remember(data) { data.targets.filter { it.completed } }
    val saved = active.sumOf { it.goal.saved }
    val target = active.sumOf { it.goal.target }
    val progress = if (target > 0) saved.toFloat() / target else 0f
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<GoalEntity?>(null) }
    var openId by remember { mutableStateOf<Long?>(null) }

    SectionScreen(Section.GOALS.title, Palette.Goals, onBack, onAdd = { creating = true }) {
        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Caption("Накоплено")
                        AutoText(Money.format(saved, currency), color = Palette.Goals, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Caption("из ${Money.format(target, currency)}")
                        Spacer(Modifier.height(10.dp))
                        Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.headlineSmall)
                    }
                    val ghost = Palette.Goals.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surface)
                    Canvas(Modifier.size(width = 150.dp, height = 140.dp)) {
                        goalStairs(progress, Palette.Goals, ghost)
                    }
                }
            }
        }
        item {
            Panel(padding = 6.dp) {
                if (active.isEmpty()) Hint("Нет целей")
                active.forEach { info -> GoalRow(info, currency, today) { openId = info.goal.id } }
            }
        }
        if (done.isNotEmpty()) {
            item { GroupTitle("Достигнуто") }
            item {
                Panel(padding = 6.dp) {
                    done.forEach { g -> GoalRow(Analytics.goalInfo(g, today), currency, today) { openId = g.id } }
                }
            }
        }
    }

    if (creating) GoalForm(null, currency, actions, onDismiss = { creating = false })
    editing?.let { g -> GoalForm(g, currency, actions, onDismiss = { editing = null }) }
    openId?.let { id ->
        val goal = data.goals.firstOrNull { it.id == id }
        if (goal == null) {
            openId = null
        } else {
            GoalSheet(
                Analytics.goalInfo(goal, today), currency, actions,
                onEdit = {
                    openId = null
                    editing = goal
                },
                onDismiss = { openId = null },
            )
        }
    }
}

@Composable
private fun GoalRow(info: GoalInfo, currency: Currency, today: LocalDate, onClick: () -> Unit) {
    val g = info.goal
    val color = if (g.completed) MaterialTheme.colorScheme.onSurfaceVariant else Palette.Goals
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconDot(GoalIcon.of(g.icon).icon, color)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(g.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (g.completed) Money.compact(g.target, currency) else "${Money.compact(g.saved)} / ${Money.compact(g.target, currency)}",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            if (!g.completed) {
                val sub = listOfNotNull(
                    g.deadline?.let { Dates.dayMonth(Dates.toDate(it), today) },
                    info.perMonth?.let { "${Money.compact(it, currency)}/мес" },
                    if (info.reached) "Можно покупать" else null,
                ).joinToString(" · ")
                if (sub.isNotEmpty()) {
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Spacer(Modifier.height(6.dp))
                Bar(info.progress, Palette.Goals, height = 4.dp)
            }
        }
    }
}

@Composable
private fun GoalSheet(info: GoalInfo, currency: Currency, actions: FinanceActions, onEdit: () -> Unit, onDismiss: () -> Unit) {
    val today = LocalToday.current
    val g = info.goal
    var deposit by remember { mutableStateOf(false) }
    var withdraw by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    InfoSheet(g.title, onDismiss, onEdit = if (g.completed) null else onEdit, onDelete = { deleting = true }) {
        AutoText(Money.format(g.saved, currency), color = Palette.Goals, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Caption("из ${Money.format(g.target, currency)}")
        Bar(info.progress, Palette.Goals)
        StatRow(
            "Осталось" to Money.format(info.left, currency),
            "Срок" to (g.deadline?.let { Dates.dayMonth(Dates.toDate(it), today) } ?: "—"),
        )
        info.perMonth?.let { StatRow("В месяц" to Money.format(it, currency)) }
        if (!g.completed) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("Пополнить", Palette.Goals, { deposit = true }, Modifier.weight(1f))
                ActionButton("Снять", Palette.Goals, { withdraw = true }, Modifier.weight(1f), enabled = g.saved > 0, filled = false)
            }
            if (info.reached) {
                ActionButton(
                    "Купить",
                    Palette.Goals,
                    {
                        actions.purchaseGoal(g.id)
                        onDismiss()
                    },
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
    if (deposit) {
        AmountDialog("Пополнить", currency, { actions.deposit(g.id, it) }, { deposit = false }, initial = info.perMonth ?: 0, accent = Palette.Goals)
    }
    if (withdraw) AmountDialog("Снять", currency, { actions.withdraw(g.id, it) }, { withdraw = false }, max = g.saved, accent = Palette.Goals)
    if (deleting) {
        ConfirmDialog(
            "Удалить цель?", g.title, "Удалить",
            onConfirm = {
                actions.deleteGoal(g)
                onDismiss()
            },
            onDismiss = { deleting = false },
            destructive = true,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalForm(goal: GoalEntity?, currency: Currency, actions: FinanceActions, onDismiss: () -> Unit) {
    var title by rememberSaveable { mutableStateOf(goal?.title ?: "") }
    var icon by rememberSaveable { mutableStateOf(goal?.icon ?: GoalIcon.STAR.key) }
    var target by rememberSaveable { mutableStateOf(Money.toInput(goal?.target ?: 0)) }
    var have by rememberSaveable { mutableStateOf("") }
    var deadline by remember { mutableStateOf(goal?.deadline?.let { Dates.toDate(it) }) }
    val t = Money.parse(target) ?: 0
    FormSheet(
        title = goal?.title ?: "Новая цель",
        accent = Palette.Goals,
        confirm = "Сохранить",
        enabled = title.isNotBlank() && t > 0,
        onConfirm = {
            val base = goal ?: GoalEntity(title = "", target = 0, saved = Money.parse(have) ?: 0, icon = icon, color = 0, createdAt = System.currentTimeMillis())
            actions.saveGoal(base.copy(title = title.trim(), target = t, icon = icon, deadline = deadline?.let { Dates.startOf(it) }))
        },
        onDismiss = onDismiss,
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GoalIcon.entries.forEach { gi ->
                Pick(
                    gi.title,
                    icon == gi.key,
                    Palette.Goals,
                    {
                        icon = gi.key
                        if (title.isBlank() || GoalIcon.entries.any { it.title == title }) title = gi.title
                    },
                    gi.icon,
                )
            }
        }
        TextInput(title, { title = it.take(40) }, "Название")
        AmountField(target, { target = it }, "Сколько нужно", currency)
        if (goal == null) AmountField(have, { have = it }, "Уже есть", currency)
        DateField(deadline, { deadline = it }, "Срок")
    }
}
