package com.fingrad.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.FinanceActions
import com.fingrad.app.data.FinanceData
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Section
import com.fingrad.app.ui.components.AutoText
import com.fingrad.app.ui.components.GroupTitle
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.components.tint
import com.fingrad.app.ui.iso.lighten
import com.fingrad.app.ui.planner.NoteRow
import com.fingrad.app.ui.planner.QuickNoteInput
import com.fingrad.app.ui.planner.Planner
import com.fingrad.app.ui.theme.LocalDarkTheme
import com.fingrad.app.ui.theme.Palette
import java.time.YearMonth

@Composable
fun HomeScreen(data: FinanceData, actions: FinanceActions, open: (String) -> Unit) {
    val today = LocalToday.current
    val overview = remember(data) { Analytics.overview(data) }
    val income = remember(data, today) { Analytics.incomeMonth(data, YearMonth.from(today)) }
    val birthdays = remember(data, today) { Analytics.birthdayAlerts(data, today) }
    val notes = remember(data, today) { Planner.homeNotes(data.notes, today) }
    val badges = remember(data, today) { attentionBadges(data, today) }
    val currency = data.settings.currency

    LazyColumn(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            AccountsHeader(
                monthIncome = income.total,
                savings = overview.savings + overview.cryptoValue,
                loans = overview.loansLeft,
                debts = overview.iOwe,
                currency = currency,
                open = open,
            )
        }
        if (birthdays.isNotEmpty()) {
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    birthdays.take(2).forEach { b ->
                        val whenText = when (b.daysLeft) {
                            0 -> "Сегодня"
                            1 -> "Завтра"
                            else -> "Через ${b.daysLeft} ${Dates.daysWord(b.daysLeft)}"
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(tint(Palette.Birthdays))
                                .clickable { open(Section.BIRTHDAYS.route) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Cake, null, tint = Palette.Birthdays, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                b.birthday.name,
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                whenText + (b.turns?.let { " · $it ${Dates.yearsWord(it)}" } ?: ""),
                                style = MaterialTheme.typography.labelLarge,
                                color = Palette.Birthdays,
                            )
                        }
                    }
                }
            }
        }
        item {
            Panel(Modifier.padding(horizontal = 16.dp), padding = 12.dp) {
                val sections = Section.entries.filter { it != Section.PLANNER }
                sections.chunked(4).forEachIndexed { row, items ->
                    if (row > 0) Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth()) {
                        items.forEach { s ->
                            SectionTile(s, badges[s] ?: 0, Modifier.weight(1f)) { open(s.route) }
                        }
                    }
                }
            }
        }
        item {
            GroupTitle(
                "Заметки",
                Modifier.padding(horizontal = 16.dp),
                action = "Все",
                onAction = { open(Section.PLANNER.route) },
            )
        }
        item {
            Panel(Modifier.padding(horizontal = 16.dp), padding = 12.dp) {
                QuickNoteInput(onAdd = { text, date -> actions.saveNote(Planner.newNote(text, date)) })
                notes.forEach { n ->
                    NoteRow(n, today, onToggle = { actions.saveNote(n.copy(done = !n.done)) }, onClick = { open(Section.PLANNER.route) })
                }
            }
        }
    }
}

@Composable
private fun AccountsHeader(
    monthIncome: Long,
    savings: Long,
    loans: Long,
    debts: Long,
    currency: com.fingrad.app.domain.Currency,
    open: (String) -> Unit,
) {
    val today = LocalToday.current
    val bg = if (LocalDarkTheme.current) Palette.HeaderDark else Palette.HeaderLight
    val muted = Color.White.copy(alpha = 0.6f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(bg)
            .statusBarsPadding()
            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("mym", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
                Text(
                    "${Dates.dayMonth(today, today)}, ${Dates.weekdayFull(today.dayOfWeek)}",
                    color = muted,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            IconButton(onClick = { open("settings") }) {
                Icon(Icons.Rounded.Settings, "Настройки", tint = muted)
            }
        }
        Spacer(Modifier.height(18.dp))
        Column(
            Modifier
                .padding(end = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { open(Section.INCOME.route) },
        ) {
            HeaderLabel("Доход за ${Dates.monthNom(today.monthValue).lowercase()}", Palette.Income)
            AutoText(
                Money.format(monthIncome, currency),
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.padding(end = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeaderAccount("Накопления", savings, Palette.Savings, currency, Modifier.weight(1f)) { open(Section.SAVINGS.route) }
            HeaderAccount("Кредиты", loans, Palette.Loans, currency, Modifier.weight(1f)) { open(Section.LOANS.route) }
            HeaderAccount("Долги", debts, Palette.Debts, currency, Modifier.weight(1f)) { open(Section.DEBTS.route) }
        }
    }
}

@Composable
private fun HeaderLabel(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color.lighten(0.15f)),
        )
        Spacer(Modifier.width(6.dp))
        Text(text, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun HeaderAccount(
    label: String,
    amount: Long,
    color: Color,
    currency: com.fingrad.app.domain.Currency,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        HeaderLabel(label, color)
        Spacer(Modifier.height(4.dp))
        AutoText(Money.compact(amount, currency), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SectionTile(section: Section, badge: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tint(section.color)),
                contentAlignment = Alignment.Center,
            ) { Icon(section.icon, null, tint = section.color, modifier = Modifier.size(26.dp)) }
            if (badge > 0) {
                Text(
                    badge.toString(),
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-5).dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Palette.Red)
                        .padding(top = 2.dp),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            section.short,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 14.sp,
        )
    }
}

/** Red counters on the section tiles: things that need attention in the next three days. */
private fun attentionBadges(d: FinanceData, today: java.time.LocalDate): Map<Section, Int> {
    val bills = Analytics.billStatuses(d, today).count { it.thisMonth && !it.paid && it.daysLeft <= 3 }
    val loans = d.loans.filter { !it.closed }.map { Analytics.loanInfo(it, today) }.count { it.daysLeft <= 3 }
    val debts = d.debts.count { debt ->
        !debt.closed && debt.iOwe && debt.dueDate?.let { Dates.toDate(it).minusDays(3) <= today } == true
    }
    val birthdays = Analytics.upcomingBirthdays(d, today).count { it.daysLeft <= it.birthday.remindDays }
    return mapOf(Section.UTILITIES to bills, Section.LOANS to loans, Section.DEBTS to debts, Section.BIRTHDAYS to birthdays)
}
