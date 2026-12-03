package com.fingrad.app.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth

object Dates {
    val zone: ZoneId get() = ZoneId.systemDefault()

    fun toDate(ts: Long): LocalDate = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
    fun startOf(d: LocalDate): Long = d.atStartOfDay(zone).toInstant().toEpochMilli()
    fun endOf(d: LocalDate): Long = startOf(d.plusDays(1)) - 1
    fun period(d: LocalDate): Int = d.year * 100 + d.monthValue
    fun period(ym: YearMonth): Int = ym.year * 100 + ym.monthValue

    /** Combines a date with the current time of day (for back-dated entries). */
    fun atNowTime(d: LocalDate): Long {
        val now = java.time.LocalTime.now()
        return d.atTime(now).atZone(zone).toInstant().toEpochMilli()
    }

    /** Timestamp for an entry dated [date]: the current moment for today, midday for other days. */
    fun stamp(date: LocalDate, today: LocalDate): Long =
        if (date == today) System.currentTimeMillis() else startOf(date) + 12 * 3600_000L

    fun clampDay(ym: YearMonth, day: Int): LocalDate = ym.atDay(day.coerceIn(1, ym.lengthOfMonth()))

    private val monthsNom = listOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
    )
    private val monthsGen = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря",
    )
    private val monthsShort = listOf("янв", "фев", "мар", "апр", "май", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")
    private val weekdaysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    private val weekdaysFull = listOf("понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье")

    fun monthTitle(ym: YearMonth, today: LocalDate): String =
        if (ym.year == today.year) monthsNom[ym.monthValue - 1] else "${monthsNom[ym.monthValue - 1]} ${ym.year}"

    fun monthNom(month: Int) = monthsNom[month - 1]
    fun monthShort(month: Int) = monthsShort[month - 1]
    fun weekdayShort(d: DayOfWeek) = weekdaysShort[d.value - 1]
    fun weekdayFull(d: DayOfWeek) = weekdaysFull[d.value - 1]

    /** "3 декабря" or "3 декабря 2025". */
    fun dayMonth(d: LocalDate, today: LocalDate = LocalDate.now()): String =
        if (d.year == today.year) "${d.dayOfMonth} ${monthsGen[d.monthValue - 1]}"
        else "${d.dayOfMonth} ${monthsGen[d.monthValue - 1]} ${d.year}"

    /** "Сегодня", "Вчера", "Завтра" or "3 декабря". */
    fun relative(d: LocalDate, today: LocalDate = LocalDate.now()): String = when (d) {
        today -> "Сегодня"
        today.minusDays(1) -> "Вчера"
        today.plusDays(1) -> "Завтра"
        else -> dayMonth(d, today)
    }

    /** "5 декабря" for a day and month without a year. */
    fun dayMonthOf(day: Int, month: Int): String = "$day ${monthsGen[month - 1]}"

    /** "5 дек". */
    fun dayShort(d: LocalDate): String = "${d.dayOfMonth} ${monthsShort[d.monthValue - 1]}"

    fun short(d: LocalDate): String = "%02d.%02d.%d".format(d.dayOfMonth, d.monthValue, d.year)

    fun time(ts: Long): String {
        val t = Instant.ofEpochMilli(ts).atZone(zone).toLocalTime()
        return "%02d:%02d".format(t.hour, t.minute)
    }

    fun daysWord(n: Int): String = plural(n, "день", "дня", "дней")
    fun monthsWord(n: Int): String = plural(n, "месяц", "месяца", "месяцев")
    fun yearsWord(n: Int): String = plural(n, "год", "года", "лет")
    fun timesWord(n: Int): String = plural(n, "раз", "раза", "раз")

    fun plural(n: Int, one: String, few: String, many: String): String {
        val a = kotlin.math.abs(n) % 100
        val b = a % 10
        return when {
            a in 11..14 -> many
            b == 1 -> one
            b in 2..4 -> few
            else -> many
        }
    }
}
