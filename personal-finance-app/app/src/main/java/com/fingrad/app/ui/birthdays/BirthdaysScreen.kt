package com.fingrad.app.ui.birthdays

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.BirthdayEntity
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.BirthdayInfo
import com.fingrad.app.domain.Dates
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Section
import com.fingrad.app.ui.components.DateField
import com.fingrad.app.ui.components.FormSheet
import com.fingrad.app.ui.components.GroupTitle
import com.fingrad.app.ui.components.Hint
import com.fingrad.app.ui.components.ItemRow
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.components.Pick
import com.fingrad.app.ui.components.SectionScreen
import com.fingrad.app.ui.components.Tag
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.theme.Palette
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private data class BirthdayForm(val editing: BirthdayEntity? = null, val date: LocalDate? = null)

@Composable
fun BirthdaysScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val upcoming = remember(data, today) { Analytics.upcomingBirthdays(data, today) }
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    val month = YearMonth.from(today).plusMonths(monthOffset.toLong())
    var selected by remember { mutableStateOf<LocalDate?>(null) }
    var form by remember { mutableStateOf<BirthdayForm?>(null) }

    SectionScreen(Section.BIRTHDAYS.title, Palette.Birthdays, onBack, onAdd = { form = BirthdayForm() }) {
        item {
            Panel(padding = 12.dp) {
                Calendar(
                    month = month,
                    today = today,
                    birthdays = data.birthdays,
                    selected = selected,
                    onPrev = { monthOffset-- },
                    onNext = { monthOffset++ },
                    onDay = { day ->
                        val people = data.birthdays.filter { it.day == day.dayOfMonth && it.month == day.monthValue }
                        if (people.isEmpty()) form = BirthdayForm(date = day) else selected = if (selected == day) null else day
                    },
                )
                selected?.let { day ->
                    data.birthdays.filter { it.day == day.dayOfMonth && it.month == day.monthValue }.forEach { b ->
                        BirthdayRow(Analytics.nextBirthday(b, today), today) { form = BirthdayForm(editing = b) }
                    }
                }
            }
        }
        item { GroupTitle("Ближайшие") }
        item {
            Panel(padding = 10.dp) {
                if (upcoming.isEmpty()) Hint("Пусто")
                upcoming.take(12).forEach { info -> BirthdayRow(info, today) { form = BirthdayForm(editing = info.birthday) } }
            }
        }
    }

    form?.let { f -> BirthdaySheet(f, actions, onDismiss = { form = null }) }
}

@Composable
private fun BirthdayRow(info: BirthdayInfo, today: LocalDate, onClick: () -> Unit) {
    val b = info.birthday
    ItemRow(
        Icons.Rounded.Cake,
        Palette.Birthdays,
        b.name,
        subtitle = listOfNotNull(
            Dates.dayMonthOf(b.day, b.month),
            info.turns?.let { "$it ${Dates.yearsWord(it)}" },
            b.note.ifBlank { null },
        ).joinToString(" · "),
        onClick = onClick,
        trailing = {
            Tag(
                when (info.daysLeft) {
                    0 -> "Сегодня"
                    1 -> "Завтра"
                    else -> "${info.daysLeft} ${Dates.daysWord(info.daysLeft)}"
                },
                if (info.daysLeft <= b.remindDays) Palette.Birthdays else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

@Composable
private fun Calendar(
    month: YearMonth,
    today: LocalDate,
    birthdays: List<BirthdayEntity>,
    selected: LocalDate?,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onDay: (LocalDate) -> Unit,
) {
    val marked = remember(birthdays, month) {
        birthdays.filter { it.month == month.monthValue }.map { it.day.coerceAtMost(month.lengthOfMonth()) }.toSet()
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Назад") }
            Text(
                Dates.monthTitle(month, today),
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = onNext) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Вперёд") }
        }
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { d ->
                Text(
                    Dates.weekdayShort(d),
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val first = month.atDay(1)
        val lead = first.dayOfWeek.value - 1
        val cells = lead + month.lengthOfMonth()
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val index = r * 7 + c - lead + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                        if (index in 1..month.lengthOfMonth()) {
                            val date = month.atDay(index)
                            val has = index in marked
                            val isToday = date == today
                            val isSelected = date == selected
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .then(
                                        when {
                                            has -> Modifier.background(if (isSelected) Palette.Birthdays.copy(alpha = 0.75f) else Palette.Birthdays)
                                            isToday -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            else -> Modifier
                                        },
                                    )
                                    .clickable { onDay(date) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    index.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (has || isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (has) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BirthdaySheet(form: BirthdayForm, actions: FinanceActions, onDismiss: () -> Unit) {
    val b = form.editing
    var name by rememberSaveable { mutableStateOf(b?.name ?: "") }
    var date by remember {
        mutableStateOf(
            b?.let { LocalDate.of(if (it.year > 0) it.year else 2000, it.month, it.day.coerceAtMost(YearMonth.of(if (it.year > 0) it.year else 2000, it.month).lengthOfMonth())) }
                ?: form.date,
        )
    }
    var knowYear by rememberSaveable { mutableStateOf(b != null && b.year > 0) }
    var remind by rememberSaveable { mutableIntStateOf(b?.remindDays ?: 3) }
    var note by rememberSaveable { mutableStateOf(b?.note ?: "") }
    FormSheet(
        title = b?.name ?: "День рождения",
        accent = Palette.Birthdays,
        confirm = "Сохранить",
        enabled = name.isNotBlank() && date != null,
        onConfirm = {
            val d = date ?: return@FormSheet
            val base = b ?: BirthdayEntity(name = "", day = 1, month = 1)
            actions.saveBirthday(
                base.copy(
                    name = name.trim(),
                    day = d.dayOfMonth,
                    month = d.monthValue,
                    year = if (knowYear) d.year else 0,
                    note = note.trim(),
                    remindDays = remind,
                ),
            )
        },
        onDismiss = onDismiss,
        onDelete = b?.let {
            {
                actions.deleteBirthday(it)
                onDismiss()
            }
        },
    ) {
        TextInput(name, { name = it.take(40) }, "Имя")
        DateField(date, { date = it }, "Дата", clearable = false)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pick("Год известен", knowYear, Palette.Birthdays, { knowYear = !knowYear })
        }
        Text("Напомнить", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to "За день", 3 to "За 3 дня", 7 to "За неделю").forEach { (days, label) ->
                Pick(label, remind == days, Palette.Birthdays, { remind = days })
            }
        }
        TextInput(note, { note = it.take(80) }, "Идея подарка")
    }
}
