package com.fingrad.app.domain

import androidx.compose.runtime.Immutable
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.BillEntity
import com.fingrad.app.data.db.BirthdayEntity
import com.fingrad.app.data.db.DebtEntity
import com.fingrad.app.data.db.GoalEntity
import com.fingrad.app.data.db.LoanEntity
import com.fingrad.app.data.db.TxEntity
import java.time.LocalDate
import java.time.MonthDay
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToLong

@Immutable
data class CategorySum(val category: Category, val amount: Long, val count: Int)

@Immutable
data class Overview(
    val freeBalance: Long,
    /** Funds and goals together. */
    val savings: Long,
    val funds: Long,
    val cryptoValue: Long,
    val cryptoUsd: Double,
    val loansLeft: Long,
    val loansMonthly: Long,
    val iOwe: Long,
    val owedToMe: Long,
    val netWorth: Long,
)

@Immutable
data class TodayInfo(
    val spentToday: Long,
    val allowance: Long,
    val spentMonth: Long,
    val daysLeft: Int,
    val budgetKnown: Boolean,
)

/** The three kinds of income the user tracks. */
enum class IncomeGroup(val title: String, val categories: Set<Category>) {
    SALARY("Зарплата", setOf(Category.SALARY, Category.ADVANCE)),
    BONUS("Премии", setOf(Category.BONUS)),
    EXTRA("Доп. доход", setOf(Category.FREELANCE, Category.GIFT_IN, Category.CASHBACK, Category.SALE, Category.OTHER_INCOME));

    /** Category used when the user adds income of this kind. */
    val main: Category get() = categories.first()

    companion object {
        fun of(c: Category): IncomeGroup? = entries.firstOrNull { c in it.categories }
    }
}

@Immutable
data class IncomeMonth(val month: YearMonth, val byGroup: Map<IncomeGroup, Long>) {
    val total: Long get() = byGroup.values.sum()
}

@Immutable
data class BillStatus(
    val bill: BillEntity,
    val kind: UtilityKind,
    val due: LocalDate,
    /** yyyymm of the period this status describes; paying the bill marks this period as paid. */
    val period: Int,
    val paid: Boolean,
    val overdue: Boolean,
    val daysLeft: Int,
    /** Yearly bills only count in the month they are due. */
    val thisMonth: Boolean,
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
    val daysLeft: Int,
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
data class BirthdayInfo(
    val birthday: BirthdayEntity,
    val next: LocalDate,
    val daysLeft: Int,
    /** Age the person turns on [next], null when the year is unknown. */
    val turns: Int?,
)

object Analytics {

    private fun TxEntity.date() = Dates.toDate(timestamp)
    private fun TxEntity.isSpending() = !income && !Category.of(category).transfer

    /** Rounds a daily limit down to a tidy number: 374 002 → 374 000, 1 523,40 → 1 520. */
    fun roundLimit(minor: Long): Long {
        val step = when {
            minor >= 100_000_00 -> 1_000_00L
            minor >= 1_000_00 -> 10_00L
            else -> 100L
        }
        return minor / step * step
    }

    /** Everyday spending: entered by hand and not a scheduled payment. */
    fun isPocket(t: TxEntity): Boolean {
        if (t.income || t.source != TxSource.MANUAL) return false
        val c = Category.of(t.category)
        return !c.transfer && c !in Category.scheduled
    }

    fun overview(d: FinanceData): Overview {
        var inc = 0L
        var exp = 0L
        for (t in d.transactions) if (t.income) inc += t.amount else exp += t.amount
        val ops = d.savingsOps.sumOf { it.amount }
        val free = d.settings.startBalance + inc - exp - ops
        val savings = d.goals.filter { !it.completed }.sumOf { it.saved }
        val funds = d.funds.sumOf { it.saved }
        val cryptoUsd = d.crypto.sumOf { it.amount * it.price }
        val cryptoValue = (cryptoUsd * d.settings.usdRate * 100).roundToLong()
        val open = d.loans.filter { !it.closed }
        val loansLeft = open.sumOf { max(0, it.monthly * it.termMonths - it.paidTotal) }
        val iOwe = d.debts.filter { !it.closed && it.iOwe }.sumOf { debtLeft(it) }
        val owed = d.debts.filter { !it.closed && !it.iOwe }.sumOf { debtLeft(it) }
        return Overview(
            freeBalance = free,
            savings = savings,
            funds = funds,
            cryptoValue = cryptoValue,
            cryptoUsd = cryptoUsd,
            loansLeft = loansLeft,
            loansMonthly = open.sumOf { it.monthly },
            iOwe = iOwe,
            owedToMe = owed,
            netWorth = free + savings + cryptoValue + owed - loansLeft - iOwe,
        )
    }

    // ---------- Income

    fun incomeMonth(d: FinanceData, ym: YearMonth): IncomeMonth {
        val start = Dates.startOf(ym.atDay(1))
        val end = Dates.endOf(ym.atEndOfMonth())
        val sums = IncomeGroup.entries.associateWith { 0L }.toMutableMap()
        for (t in d.transactions) {
            if (!t.income || t.timestamp !in start..end) continue
            val g = IncomeGroup.of(Category.of(t.category)) ?: continue
            sums[g] = sums.getValue(g) + t.amount
        }
        return IncomeMonth(ym, sums)
    }

    /** The last [count] months, oldest first. */
    fun incomeHistory(d: FinanceData, today: LocalDate, count: Int = 6): List<IncomeMonth> {
        val now = YearMonth.from(today)
        return (count - 1 downTo 0).map { incomeMonth(d, now.minusMonths(it.toLong())) }
    }

    fun incomeList(d: FinanceData): List<TxEntity> =
        d.transactions.filter { it.income && IncomeGroup.of(Category.of(it.category)) != null }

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

    // ---------- Pocket money

    fun today(d: FinanceData, today: LocalDate): TodayInfo {
        val ym = YearMonth.from(today)
        val monthStart = Dates.startOf(ym.atDay(1))
        val todayStart = Dates.startOf(today)
        val todayEnd = Dates.endOf(today)
        var before = 0L
        var spentToday = 0L
        for (t in d.transactions) {
            if (!isPocket(t)) continue
            when (t.timestamp) {
                in monthStart until todayStart -> before += t.amount
                in todayStart..todayEnd -> spentToday += t.amount
            }
        }
        val s = d.settings
        val daysLeft = ym.lengthOfMonth() - today.dayOfMonth + 1
        val allowance = when {
            s.dailyLimit > 0 -> s.dailyLimit
            else -> {
                val base = if (s.salary + s.advance > 0) s.salary + s.advance else incomeMonth(d, ym).total
                val fixed = billStatuses(d, today).filter { it.thisMonth }.sumOf { it.bill.amount } +
                    d.loans.filter { !it.closed }.sumOf { it.monthly }
                val budget = base - fixed
                if (base > 0) roundLimit(max(0, (budget - before) / daysLeft)) else 0
            }
        }
        return TodayInfo(spentToday, allowance, before + spentToday, daysLeft, allowance > 0)
    }

    /** Pocket spending per day for the 7 days ending today, oldest first. */
    fun week(d: FinanceData, today: LocalDate): List<Pair<LocalDate, Long>> {
        val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
        val sums = HashMap<LocalDate, Long>()
        val from = Dates.startOf(days.first())
        for (t in d.transactions) {
            if (t.timestamp < from || !isPocket(t)) continue
            val date = t.date()
            sums[date] = (sums[date] ?: 0) + t.amount
        }
        return days.map { it to (sums[it] ?: 0) }
    }

    /** Pocket spending of the month by category, largest first. */
    fun pocketByCategory(d: FinanceData, ym: YearMonth): List<CategorySum> {
        val start = Dates.startOf(ym.atDay(1))
        val end = Dates.endOf(ym.atEndOfMonth())
        val acc = HashMap<Category, LongArray>()
        for (t in d.transactions) {
            if (t.timestamp !in start..end || !isPocket(t)) continue
            val a = acc.getOrPut(Category.of(t.category)) { LongArray(2) }
            a[0] += t.amount
            a[1] += 1
        }
        return acc.map { CategorySum(it.key, it.value[0], it.value[1].toInt()) }.sortedByDescending { it.amount }
    }

    // ---------- Utilities

    fun billStatus(b: BillEntity, today: LocalDate): BillStatus {
        val yearly = b.dueMonth in 1..12
        val ym = if (yearly) YearMonth.of(today.year, b.dueMonth) else YearMonth.from(today)
        val due = Dates.clampDay(ym, b.day)
        val period = Dates.period(ym)
        val paid = b.lastPaidPeriod >= period
        val days = ChronoUnit.DAYS.between(today, due).toInt()
        return BillStatus(
            bill = b,
            kind = UtilityKind.of(b),
            due = due,
            period = period,
            paid = paid,
            overdue = !paid && days < 0,
            daysLeft = days,
            thisMonth = !yearly || b.dueMonth == today.monthValue,
        )
    }

    fun billStatuses(d: FinanceData, today: LocalDate): List<BillStatus> =
        d.bills.filter { it.active }.map { billStatus(it, today) }
            .sortedWith(compareBy<BillStatus> { it.paid }.thenBy { !it.thisMonth }.thenBy { it.due })

    /** Payments made for a bill, newest first. */
    fun billPayments(d: FinanceData, billId: Long): List<TxEntity> =
        d.transactions.filter { it.source == TxSource.BILL && it.refId == billId }

    // ---------- Loans, goals, debts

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
            daysLeft = ChronoUnit.DAYS.between(today, next).toInt(),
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

    /** Money moved in and out of a fund, newest first. */
    fun fundOps(d: FinanceData, fundId: Long) = d.savingsOps.filter { it.goalId == fundId }

    // ---------- Birthdays

    fun nextBirthday(b: BirthdayEntity, today: LocalDate): BirthdayInfo {
        fun inYear(y: Int): LocalDate {
            val md = MonthDay.of(b.month, 1)
            val day = b.day.coerceAtMost(YearMonth.of(y, md.month).lengthOfMonth())
            return LocalDate.of(y, b.month, day)
        }
        var next = inYear(today.year)
        if (next.isBefore(today)) next = inYear(today.year + 1)
        return BirthdayInfo(
            birthday = b,
            next = next,
            daysLeft = ChronoUnit.DAYS.between(today, next).toInt(),
            turns = if (b.year > 0) next.year - b.year else null,
        )
    }

    fun upcomingBirthdays(d: FinanceData, today: LocalDate): List<BirthdayInfo> =
        d.birthdays.map { nextBirthday(it, today) }.sortedBy { it.daysLeft }

    /** Birthdays to show on the home screen: within the person's reminder window, and at least a week ahead. */
    fun birthdayAlerts(d: FinanceData, today: LocalDate): List<BirthdayInfo> =
        upcomingBirthdays(d, today).filter { it.daysLeft <= max(it.birthday.remindDays, 7) }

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
