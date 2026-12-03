package com.fingrad.app.domain

import androidx.compose.runtime.Immutable
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.BillEntity
import com.fingrad.app.data.db.DebtEntity
import com.fingrad.app.data.db.GoalEntity
import com.fingrad.app.data.db.LoanEntity
import com.fingrad.app.data.db.TxEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToLong

@Immutable
data class CategorySum(val category: Category, val amount: Long, val count: Int)

@Immutable
data class Overview(
    val freeBalance: Long,
    val savings: Long,
    val cryptoValue: Long,
    val cryptoUsd: Double,
    val loansLeft: Long,
    val iOwe: Long,
    val owedToMe: Long,
    val netWorth: Long,
    val monthlyObligations: Long,
)

@Immutable
data class Totals(
    val income: Long,
    val expense: Long,
    val saved: Long,
    val byCategory: List<CategorySum>,
    val incomeByCategory: List<CategorySum>,
)

@Immutable
data class TodayInfo(
    val spentToday: Long,
    val allowance: Long,
    val monthBudget: Long,
    val avgPerDay: Long,
    val daysLeft: Int,
    val budgetKnown: Boolean,
    val manualLimit: Boolean,
)

@Immutable
data class BillStatus(
    val bill: BillEntity,
    val due: LocalDate,
    val paid: Boolean,
    val overdue: Boolean,
    val daysLeft: Int,
)

@Immutable
data class PayInfo(
    val isAdvance: Boolean,
    val amount: Long,
    val date: LocalDate,
    val received: Boolean,
    val daysLeft: Int,
)

@Immutable
data class LoanInfo(
    val loan: LoanEntity,
    val total: Long,
    val remaining: Long,
    val progress: Float,
    val nextDate: LocalDate,
    val overdue: Boolean,
    val paymentsLeft: Int,
    val overpay: Long,
)

@Immutable
data class GoalInfo(
    val goal: GoalEntity,
    val progress: Float,
    val left: Long,
    val monthsLeft: Int?,
    val perMonth: Long?,
    val reached: Boolean,
)

@Immutable
data class BarItem(
    val label: String,
    val value: Long,
    val col: Int,
    val row: Int,
    val detail: String,
    val isToday: Boolean,
    val isFuture: Boolean,
)

enum class StatsPeriod(val title: String) { WEEK("Неделя"), MONTH("Месяц"), YEAR("Год") }

@Immutable
data class StatsModel(
    val title: String,
    val totals: Totals,
    val avgPerDay: Long,
    val maxBar: BarItem?,
    val bars: List<BarItem>,
    val cols: Int,
    val limit: Long,
    val food: List<CategorySum>,
    val taxi: CategorySum,
    val days: Int,
)

object Analytics {

    private fun TxEntity.date() = Dates.toDate(timestamp)
    private fun TxEntity.isSpending() = !income && !Category.of(category).transfer
    private fun TxEntity.isEarning() = income && !Category.of(category).transfer

    fun overview(d: FinanceData): Overview {
        var inc = 0L
        var exp = 0L
        for (t in d.transactions) if (t.income) inc += t.amount else exp += t.amount
        val ops = d.savingsOps.sumOf { it.amount }
        val free = d.settings.startBalance + inc - exp - ops
        val savings = d.goals.filter { !it.completed }.sumOf { it.saved }
        val cryptoUsd = d.crypto.sumOf { it.amount * it.price }
        val cryptoValue = (cryptoUsd * d.settings.usdRate * 100).roundToLong()
        val loansLeft = d.loans.filter { !it.closed }.sumOf { max(0, it.monthly * it.termMonths - it.paidTotal) }
        val iOwe = d.debts.filter { !it.closed && it.iOwe }.sumOf { it.amount - it.returned }
        val owed = d.debts.filter { !it.closed && !it.iOwe }.sumOf { it.amount - it.returned }
        val obligations = d.bills.filter { it.active }.sumOf { it.amount } + d.loans.filter { !it.closed }.sumOf { it.monthly }
        return Overview(
            freeBalance = free,
            savings = savings,
            cryptoValue = cryptoValue,
            cryptoUsd = cryptoUsd,
            loansLeft = loansLeft,
            iOwe = iOwe,
            owedToMe = owed,
            netWorth = free + savings + cryptoValue + owed - loansLeft - iOwe,
            monthlyObligations = obligations,
        )
    }

    fun totals(d: FinanceData, from: LocalDate, to: LocalDate): Totals {
        val start = Dates.startOf(from)
        val end = Dates.endOf(to)
        var income = 0L
        var expense = 0L
        val exp = HashMap<Category, LongArray>()
        val inc = HashMap<Category, LongArray>()
        for (t in d.transactions) {
            if (t.timestamp < start || t.timestamp > end) continue
            val c = Category.of(t.category)
            if (c.transfer) continue
            val map = if (t.income) inc else exp
            val acc = map.getOrPut(c) { LongArray(2) }
            acc[0] += t.amount
            acc[1] += 1
            if (t.income) income += t.amount else expense += t.amount
        }
        val saved = d.savingsOps.filter { it.timestamp in start..end }.sumOf { it.amount }
        fun List<Map.Entry<Category, LongArray>>.toSums() =
            map { CategorySum(it.key, it.value[0], it.value[1].toInt()) }.sortedByDescending { it.amount }
        return Totals(income, expense, saved, exp.entries.toList().toSums(), inc.entries.toList().toSums())
    }

    fun monthTotals(d: FinanceData, today: LocalDate): Totals {
        val ym = YearMonth.from(today)
        return totals(d, ym.atDay(1), ym.atEndOfMonth())
    }

    /** Planned monthly budget for everyday spending, or 0 when unknown. */
    private fun monthBudget(d: FinanceData, today: LocalDate): Long {
        val s = d.settings
        val ym = YearMonth.from(today)
        if (s.dailyLimit > 0) return s.dailyLimit * ym.lengthOfMonth()
        val base = if (s.salary + s.advance > 0) s.salary + s.advance else monthTotals(d, today).income
        if (base <= 0) return 0
        val fixed = d.bills.filter { it.active }.sumOf { it.amount } + d.loans.filter { !it.closed }.sumOf { it.monthly }
        return max(0, base - fixed)
    }

    fun today(d: FinanceData, today: LocalDate): TodayInfo {
        val ym = YearMonth.from(today)
        val monthStart = Dates.startOf(ym.atDay(1))
        val todayStart = Dates.startOf(today)
        val todayEnd = Dates.endOf(today)
        var before = 0L
        var spentToday = 0L
        for (t in d.transactions) {
            if (!t.isSpending() || t.source != TxSource.MANUAL) continue
            when (t.timestamp) {
                in monthStart until todayStart -> before += t.amount
                in todayStart..todayEnd -> spentToday += t.amount
            }
        }
        val budget = monthBudget(d, today)
        val daysLeft = ym.lengthOfMonth() - today.dayOfMonth + 1
        val manual = d.settings.dailyLimit > 0
        val allowance = when {
            manual -> d.settings.dailyLimit
            budget > 0 -> max(0, (budget - before) / daysLeft / 100 * 100)
            else -> 0
        }
        return TodayInfo(
            spentToday = spentToday,
            allowance = allowance,
            monthBudget = budget,
            avgPerDay = (before + spentToday) / today.dayOfMonth,
            daysLeft = daysLeft,
            budgetKnown = budget > 0,
            manualLimit = manual,
        )
    }

    fun billStatuses(d: FinanceData, today: LocalDate): List<BillStatus> {
        val ym = YearMonth.from(today)
        val period = Dates.period(ym)
        return d.bills.filter { it.active }.map { b ->
            val due = Dates.clampDay(ym, b.day)
            val paid = b.lastPaidPeriod >= period
            val days = ChronoUnit.DAYS.between(today, due).toInt()
            BillStatus(b, due, paid, !paid && days < 0, days)
        }.sortedWith(compareBy<BillStatus> { it.paid }.thenBy { it.due })
    }

    fun payInfo(d: FinanceData, today: LocalDate): List<PayInfo> {
        val s = d.settings
        val ym = YearMonth.from(today)
        val start = Dates.startOf(ym.atDay(1))
        val end = Dates.endOf(ym.atEndOfMonth())
        fun received(c: Category) = d.transactions.any { it.category == c.id && it.timestamp in start..end }
        val list = mutableListOf<PayInfo>()
        if (s.advance > 0) {
            val date = Dates.clampDay(ym, s.advanceDay)
            list += PayInfo(true, s.advance, date, received(Category.ADVANCE), ChronoUnit.DAYS.between(today, date).toInt())
        }
        if (s.salary > 0) {
            val date = Dates.clampDay(ym, s.payday)
            list += PayInfo(false, s.salary, date, received(Category.SALARY), ChronoUnit.DAYS.between(today, date).toInt())
        }
        return list.sortedBy { it.date }
    }

    fun loanInfo(loan: LoanEntity, today: LocalDate): LoanInfo {
        val total = loan.monthly * loan.termMonths
        val remaining = max(0, total - loan.paidTotal)
        val first = YearMonth.from(Dates.toDate(loan.startDate)).plusMonths(1)
        val next = Dates.clampDay(first.plusMonths(loan.paymentsMade.toLong()), loan.paymentDay)
        return LoanInfo(
            loan = loan,
            total = total,
            remaining = remaining,
            progress = if (total > 0) (loan.paidTotal.toFloat() / total).coerceIn(0f, 1f) else 0f,
            nextDate = next,
            overdue = !loan.closed && next.isBefore(today),
            paymentsLeft = max(0, loan.termMonths - loan.paymentsMade),
            overpay = max(0, total - loan.principal),
        )
    }

    /** Annuity payment for a loan. Rate is the yearly percentage. */
    fun annuity(principal: Long, ratePercent: Double, months: Int): Long {
        if (months <= 0 || principal <= 0) return 0
        val r = ratePercent / 12 / 100
        if (r <= 0) return (principal.toDouble() / months).roundToLong()
        val k = r * Math.pow(1 + r, months.toDouble()) / (Math.pow(1 + r, months.toDouble()) - 1)
        return (principal * k).roundToLong()
    }

    fun goalInfo(goal: GoalEntity, today: LocalDate): GoalInfo {
        val progress = if (goal.target > 0) (goal.saved.toFloat() / goal.target).coerceIn(0f, 1f) else 0f
        val left = max(0, goal.target - goal.saved)
        val monthsLeft = goal.deadline?.let {
            val end = Dates.toDate(it)
            max(1, ChronoUnit.MONTHS.between(YearMonth.from(today), YearMonth.from(end)).toInt())
        }
        val perMonth = if (monthsLeft != null && left > 0) left / monthsLeft else null
        return GoalInfo(goal, progress, left, monthsLeft, perMonth, goal.target > 0 && goal.saved >= goal.target)
    }

    fun debtLeft(debt: DebtEntity) = max(0, debt.amount - debt.returned)

    // ---------- Statistics

    fun range(period: StatsPeriod, offset: Int, today: LocalDate): Pair<LocalDate, LocalDate> = when (period) {
        StatsPeriod.WEEK -> {
            val monday = today.minusDays((today.dayOfWeek.value - 1).toLong()).plusWeeks(offset.toLong())
            monday to monday.plusDays(6)
        }
        StatsPeriod.MONTH -> {
            val ym = YearMonth.from(today).plusMonths(offset.toLong())
            ym.atDay(1) to ym.atEndOfMonth()
        }
        StatsPeriod.YEAR -> {
            val y = today.year + offset
            LocalDate.of(y, 1, 1) to LocalDate.of(y, 12, 31)
        }
    }

    fun stats(d: FinanceData, period: StatsPeriod, offset: Int, today: LocalDate): StatsModel {
        val (from, to) = range(period, offset, today)
        val totals = totals(d, from, to)
        val start = Dates.startOf(from)
        val end = Dates.endOf(to)
        val daily = HashMap<LocalDate, Long>()
        val monthly = LongArray(12)
        for (t in d.transactions) {
            if (t.timestamp < start || t.timestamp > end || !t.isSpending()) continue
            val date = t.date()
            // Days compare everyday spending with the daily limit, so planned payments
            // (rent, bills, loan instalments) only count in the monthly view.
            if (t.source == TxSource.MANUAL) daily[date] = (daily[date] ?: 0) + t.amount
            monthly[date.monthValue - 1] += t.amount
        }
        val bars: List<BarItem>
        val cols: Int
        when (period) {
            StatsPeriod.WEEK -> {
                cols = 7
                bars = (0..6).map { i ->
                    val date = from.plusDays(i.toLong())
                    BarItem(
                        Dates.weekdayShort(date.dayOfWeek), daily[date] ?: 0, i, 0,
                        "${Dates.weekdayFull(date.dayOfWeek).replaceFirstChar { it.uppercase() }}, ${Dates.dayMonth(date, today)}",
                        date == today, date.isAfter(today),
                    )
                }
            }
            StatsPeriod.MONTH -> {
                cols = 7
                val shift = from.dayOfWeek.value - 1
                bars = (0 until from.lengthOfMonth()).map { i ->
                    val date = from.plusDays(i.toLong())
                    val cell = i + shift
                    BarItem(
                        date.dayOfMonth.toString(), daily[date] ?: 0, cell % 7, cell / 7,
                        "${Dates.dayMonth(date, today)}, ${Dates.weekdayFull(date.dayOfWeek)}",
                        date == today, date.isAfter(today),
                    )
                }
            }
            StatsPeriod.YEAR -> {
                cols = 4
                bars = (0..11).map { m ->
                    val first = LocalDate.of(from.year, m + 1, 1)
                    BarItem(
                        Dates.monthShort(m + 1), monthly[m], m % 4, m / 4,
                        "${Dates.monthNom(m + 1)} ${from.year}",
                        YearMonth.from(today) == YearMonth.from(first), first.isAfter(today),
                    )
                }
            }
        }
        val effectiveTo = if (to.isAfter(today)) today else to
        val days = if (effectiveTo.isBefore(from)) 0 else ChronoUnit.DAYS.between(from, effectiveTo).toInt() + 1
        val avg = if (days > 0) totals.expense / days else 0
        val dailyLimit = today(d, today).allowance.takeIf { it > 0 } ?: avg
        val monthIncome = d.settings.salary + d.settings.advance
        val limit = when (period) {
            StatsPeriod.YEAR -> if (monthIncome > 0) monthIncome else monthly.filter { it > 0 }.average().toLong()
            else -> dailyLimit
        }
        val byCat = totals.byCategory.associateBy { it.category }
        return StatsModel(
            title = when (period) {
                StatsPeriod.WEEK -> "${Dates.dayMonth(from, today)} — ${Dates.dayMonth(to, today)}"
                StatsPeriod.MONTH -> Dates.monthTitle(YearMonth.from(from), today)
                StatsPeriod.YEAR -> "${from.year} год"
            },
            totals = totals,
            avgPerDay = avg,
            maxBar = bars.filter { it.value > 0 }.maxByOrNull { it.value },
            bars = bars,
            cols = cols,
            limit = limit,
            food = Category.food.map { byCat[it] ?: CategorySum(it, 0, 0) },
            taxi = byCat[Category.TAXI] ?: CategorySum(Category.TAXI, 0, 0),
            days = days,
        )
    }

    /** Groups a sorted-desc transaction list by day. */
    fun groupByDay(list: List<TxEntity>): List<Pair<LocalDate, List<TxEntity>>> {
        val result = mutableListOf<Pair<LocalDate, MutableList<TxEntity>>>()
        for (t in list) {
            val date = t.date()
            if (result.isEmpty() || result.last().first != date) result += date to mutableListOf(t)
            else result.last().second += t
        }
        return result
    }
}
