package com.fingrad.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fingrad.app.data.FinanceData
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.AddRequest
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.components.BigNumber
import com.fingrad.app.ui.components.EmptyState
import com.fingrad.app.ui.components.FgCard
import com.fingrad.app.ui.components.IconBadge
import com.fingrad.app.ui.components.PeriodSwitcher
import com.fingrad.app.ui.components.PillToggle
import com.fingrad.app.ui.components.ScreenHeader
import com.fingrad.app.ui.components.TxRow
import com.fingrad.app.ui.theme.Palette
import java.time.YearMonth

@Composable
fun HistoryScreen(data: FinanceData, padding: PaddingValues, onAdd: (AddRequest) -> Unit) {
    val today = LocalToday.current
    val cur = data.settings.currency
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val ym = YearMonth.from(today).plusMonths(offset.toLong())

    val monthTx = remember(data, ym) {
        val start = Dates.startOf(ym.atDay(1))
        val end = Dates.endOf(ym.atEndOfMonth())
        data.transactions.filter { it.timestamp in start..end }
    }
    val filtered = remember(monthTx, filter, query) {
        val q = query.trim().lowercase()
        monthTx.filter { t ->
            val byType = when (filter) {
                1 -> !t.income
                2 -> t.income
                else -> true
            }
            byType && (q.isEmpty() || t.note.lowercase().contains(q) || Category.of(t.category).title.lowercase().contains(q))
        }
    }
    val groups = remember(filtered) { Analytics.groupByDay(filtered) }
    val income = monthTx.filter { it.income && !Category.of(it.category).transfer }.sumOf { it.amount }
    val expense = monthTx.filter { !it.income && !Category.of(it.category).transfer }.sumOf { it.amount }

    LazyColumn(
        contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader("История", subtitle = "Все доходы и расходы") {
                FilledTonalIconButton(onClick = {
                    searching = !searching
                    if (!searching) query = ""
                }) { Icon(if (searching) Icons.Rounded.Close else Icons.Rounded.Search, "Поиск") }
            }
        }
        if (searching) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Поиск по комментарию или категории") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        { IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Очистить") } }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                )
            }
        }
        item {
            PeriodSwitcher(
                Dates.monthTitle(ym, today),
                onPrev = { offset-- },
                onNext = { offset++ },
                canNext = offset < 0,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        item { Summary(income, expense, cur) }
        item {
            PillToggle(
                listOf("Все", "Расходы", "Доходы"),
                filter,
                { filter = it },
                Modifier.padding(horizontal = 20.dp),
                colors = listOf(Palette.Blue, Palette.Expense, Palette.Income),
            )
        }
        if (groups.isEmpty()) {
            item {
                EmptyState(
                    if (query.isNotEmpty()) "Ничего не найдено" else "Операций нет",
                    if (query.isNotEmpty()) "Попробуйте другой запрос" else "В этом месяце пока ничего не записано",
                    art = { IconBadge(Icons.AutoMirrored.Rounded.ReceiptLong, Palette.Blue, size = 60.dp) },
                )
            }
        }
        items(groups, key = { it.first.toString() }) { (date, list) ->
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text(
                        "${Dates.relative(date, today)}, ${Dates.weekdayFull(date.dayOfWeek)}".let {
                            if (date == today || date == today.minusDays(1)) "${Dates.relative(date, today)}, ${Dates.dayMonth(date, today)}" else it
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f),
                    )
                    val dayExp = list.filter { !it.income && !Category.of(it.category).transfer }.sumOf { it.amount }
                    if (dayExp > 0) {
                        Text(
                            "−${Money.compact(dayExp, cur)}",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                FgCard(padding = 8.dp) {
                    list.forEach { tx -> TxRow(tx, cur, onClick = { onAdd(AddRequest(editing = tx)) }) }
                }
            }
        }
    }
}

@Composable
private fun Summary(income: Long, expense: Long, cur: Currency) {
    FgCard(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth(),
        padding = 16.dp,
    ) {
        Row {
            BigNumber("+" + Money.compact(income), "Доходы", Palette.Income, Modifier.weight(1f), size = 20, align = Alignment.CenterHorizontally)
            BigNumber("−" + Money.compact(expense), "Расходы", Palette.Expense, Modifier.weight(1f), size = 20, align = Alignment.CenterHorizontally)
            val diff = income - expense
            BigNumber(
                (if (diff >= 0) "+" else "−") + Money.compact(kotlin.math.abs(diff)),
                "Итог, ${cur.symbol}",
                if (diff >= 0) Palette.Blue else Palette.Red,
                Modifier.weight(1f),
                size = 20,
                align = Alignment.CenterHorizontally,
            )
        }
    }
}

