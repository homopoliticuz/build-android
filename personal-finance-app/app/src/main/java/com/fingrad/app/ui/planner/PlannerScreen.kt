package com.fingrad.app.ui.planner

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.NoteEntity
import com.fingrad.app.domain.Dates
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Section
import com.fingrad.app.ui.components.DatePickerSheet
import com.fingrad.app.ui.components.FormSheet
import com.fingrad.app.ui.components.GroupTitle
import com.fingrad.app.ui.components.Hint
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.components.Pick
import com.fingrad.app.ui.components.SectionScreen
import com.fingrad.app.ui.components.TextInput
import com.fingrad.app.ui.theme.Palette
import java.time.LocalDate

object Planner {
    fun newNote(text: String, date: LocalDate?) =
        NoteEntity(text = text.trim(), date = date?.toEpochDay(), createdAt = System.currentTimeMillis())

    fun dateOf(n: NoteEntity): LocalDate? = n.date?.let { LocalDate.ofEpochDay(it) }

    private val order = compareBy<NoteEntity>({ it.date == null }, { it.date ?: 0 }, { -it.createdAt })

    /** Open notes for the home screen: dated ones first (overdue and today on top), then the newest undated. */
    fun homeNotes(notes: List<NoteEntity>, today: LocalDate, limit: Int = 5): List<NoteEntity> =
        notes.filter { !it.done }.sortedWith(order).take(limit)

    enum class Group(val title: String) { OVERDUE("Просрочено"), TODAY("Сегодня"), TOMORROW("Завтра"), LATER("Позже"), UNDATED("Без даты"), DONE("Готово") }

    fun groups(notes: List<NoteEntity>, today: LocalDate): List<Pair<Group, List<NoteEntity>>> {
        fun group(n: NoteEntity): Group {
            if (n.done) return Group.DONE
            val d = dateOf(n) ?: return Group.UNDATED
            return when {
                d.isBefore(today) -> Group.OVERDUE
                d == today -> Group.TODAY
                d == today.plusDays(1) -> Group.TOMORROW
                else -> Group.LATER
            }
        }
        val byGroup = notes.sortedWith(order).groupBy(::group)
        return Group.entries.mapNotNull { g -> byGroup[g]?.let { g to it } }
    }
}

/** One planner line: round check box, text, date. */
@Composable
fun NoteRow(note: NoteEntity, today: LocalDate, onToggle: () -> Unit, onClick: () -> Unit, showDate: Boolean = true) {
    val date = Planner.dateOf(note)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .then(
                    if (note.done) Modifier.background(Palette.Planner)
                    else Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
                )
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            if (note.done) Icon(Icons.Rounded.Check, "Готово", tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            note.text,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = if (note.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (note.done) TextDecoration.LineThrough else null,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (showDate && date != null && !note.done) {
            Spacer(Modifier.width(8.dp))
            Text(
                Dates.relative(date, today).let { if (it == Dates.dayMonth(date, today)) Dates.dayShort(date) else it },
                style = MaterialTheme.typography.labelMedium,
                color = if (date.isBefore(today)) Palette.Red else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Text field for a new note; with [withDate] it also offers "today / tomorrow / pick a date". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickNoteInput(onAdd: (String, LocalDate?) -> Unit, withDate: Boolean = false) {
    val today = LocalToday.current
    var text by rememberSaveable { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var picking by remember { mutableStateOf(false) }
    fun submit() {
        if (text.isBlank()) return
        onAdd(text, date)
        text = ""
        date = null
    }
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) {
                    Text("Новая заметка", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.take(200) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (text.isBlank()) MaterialTheme.colorScheme.outline else Palette.Planner)
                    .clickable(enabled = text.isNotBlank()) { submit() },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, "Добавить", tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
        if (withDate) {
            Spacer(Modifier.height(10.dp))
            DateChoice(date, today, onChange = { date = it }, onPick = { picking = true })
        }
    }
    if (picking) DatePickerSheet(date ?: today, onPick = { date = it }, onDismiss = { picking = false })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DateChoice(date: LocalDate?, today: LocalDate, onChange: (LocalDate?) -> Unit, onPick: () -> Unit) {
    val custom = date != null && date != today && date != today.plusDays(1)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Pick("Без даты", date == null, Palette.Planner, { onChange(null) })
        Pick("Сегодня", date == today, Palette.Planner, { onChange(today) })
        Pick("Завтра", date == today.plusDays(1), Palette.Planner, { onChange(today.plusDays(1)) })
        Pick(if (custom) Dates.dayShort(date!!) else "Дата…", custom, Palette.Planner, onPick)
    }
}

@Composable
fun PlannerScreen(data: FinanceData, actions: FinanceActions, onBack: () -> Unit) {
    val today = LocalToday.current
    val groups = remember(data.notes, today) { Planner.groups(data.notes, today) }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }

    SectionScreen(Section.PLANNER.title, Palette.Planner, onBack) {
        item {
            Panel(padding = 12.dp) {
                QuickNoteInput(onAdd = { text, date -> actions.saveNote(Planner.newNote(text, date)) }, withDate = true)
            }
        }
        if (groups.isEmpty()) item { Hint("Пусто") }
        groups.forEach { (group, notes) ->
            item(key = "title_${group.name}") {
                GroupTitle(
                    group.title,
                    action = if (group == Planner.Group.DONE) "Очистить" else null,
                    onAction = { actions.clearDoneNotes() },
                )
            }
            item(key = "list_${group.name}") {
                Panel(padding = 10.dp) {
                    notes.forEach { n ->
                        NoteRow(
                            n, today,
                            onToggle = { actions.saveNote(n.copy(done = !n.done)) },
                            onClick = { editing = n },
                            showDate = group == Planner.Group.LATER || group == Planner.Group.OVERDUE,
                        )
                    }
                }
            }
        }
    }

    editing?.let { n -> NoteSheet(n, actions, onDismiss = { editing = null }) }
}

@Composable
private fun NoteSheet(note: NoteEntity, actions: FinanceActions, onDismiss: () -> Unit) {
    val today = LocalToday.current
    var text by rememberSaveable { mutableStateOf(note.text) }
    var date by remember { mutableStateOf(Planner.dateOf(note)) }
    var picking by remember { mutableStateOf(false) }
    FormSheet(
        title = "Заметка",
        accent = Palette.Planner,
        confirm = "Сохранить",
        enabled = text.isNotBlank(),
        onConfirm = { actions.saveNote(note.copy(text = text.trim(), date = date?.toEpochDay())) },
        onDismiss = onDismiss,
        onDelete = {
            actions.deleteNote(note)
            onDismiss()
        },
    ) {
        TextInput(text, { text = it.take(200) }, "Текст")
        DateChoice(date, today, onChange = { date = it }, onPick = { picking = true })
    }
    if (picking) DatePickerSheet(date ?: today, onPick = { date = it }, onDismiss = { picking = false })
}
