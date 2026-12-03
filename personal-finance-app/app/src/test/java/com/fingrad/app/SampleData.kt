package com.fingrad.app

import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.BillEntity
import com.fingrad.app.data.db.BirthdayEntity
import com.fingrad.app.data.db.NoteEntity
import com.fingrad.app.data.db.CryptoEntity
import com.fingrad.app.data.db.DebtEntity
import com.fingrad.app.data.db.GoalEntity
import com.fingrad.app.data.db.LoanEntity
import com.fingrad.app.data.db.SavingsOpEntity
import com.fingrad.app.data.db.TxEntity
import com.fingrad.app.data.prefs.AppSettings
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.TxSource
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random

/** Realistic demo data for screenshots and tests. Amounts are in Uzbek sum. */
object SampleData {
    val today: LocalDate = LocalDate.of(2026, 12, 18)

    private fun ts(d: LocalDate, hour: Int, minute: Int = 15): Long =
        d.atTime(hour, minute).atZone(Dates.zone).toInstant().toEpochMilli()

    fun build(): FinanceData {
        val rnd = Random(7)
        val tx = mutableListOf<TxEntity>()
        var id = 1L
        fun add(date: LocalDate, hour: Int, c: Category, amount: Long, note: String = "", source: Int = TxSource.MANUAL) {
            tx += TxEntity(id++, amount * 100, c.income, c.id, note, ts(date, hour, rnd.nextInt(0, 59)), source)
        }
        fun r(from: Long, to: Long): Long = (rnd.nextLong(from, to) / 1000) * 1000

        for (d in 0..80) {
            val date = today.minusDays(d.toLong())
            if (rnd.nextFloat() < 0.75f) add(date, 8, Category.BREAKFAST, r(15_000, 35_000))
            if (rnd.nextFloat() < 0.9f) add(date, 13, Category.LUNCH, r(30_000, 65_000))
            if (rnd.nextFloat() < 0.55f) add(date, 19, Category.DINNER, r(40_000, 120_000))
            if (rnd.nextFloat() < 0.5f) add(date, 9, Category.TAXI, r(15_000, 45_000), if (rnd.nextBoolean()) "Яндекс Go" else "")
            if (rnd.nextFloat() < 0.3f) add(date, 16, Category.CAFE, r(20_000, 55_000), "Кофе")
            if (d % 4 == 1) add(date, 18, Category.GROCERIES, r(150_000, 450_000), "Корзинка")
            if (d % 9 == 3) add(date, 20, Category.FUN, r(100_000, 300_000), "Кино")
            if (d % 17 == 5) add(date, 15, Category.CLOTHES, r(250_000, 900_000))
            if (d % 11 == 2) add(date, 12, Category.HEALTH, r(60_000, 250_000), "Аптека")
            if (d % 6 == 0) add(date, 17, Category.TRANSPORT, r(20_000, 60_000), "Метро")
        }
        for (m in 0..2) {
            val ym = YearMonth.from(today).minusMonths(m.toLong())
            val salaryDay = ym.atDay(10)
            if (!salaryDay.isAfter(today)) add(salaryDay, 10, Category.SALARY, 14_000_000)
            val advDay = ym.atDay(25)
            if (!advDay.isAfter(today)) add(advDay, 10, Category.ADVANCE, 4_000_000)
            if (m > 0) {
                add(ym.atDay(1), 11, Category.RENT, 3_000_000, "Аренда", TxSource.BILL)
                add(ym.atDay(10), 12, Category.UTILITIES, 180_000, "Свет", TxSource.BILL)
                add(ym.atDay(15), 12, Category.LOAN, 1_890_000, "Автокредит", TxSource.LOAN)
            }
        }
        add(today.minusDays(6), 14, Category.FREELANCE, 1_200_000, "Дизайн логотипа")
        add(today.minusDays(2), 18, Category.CASHBACK, 85_000)
        add(today.withDayOfMonth(1), 11, Category.RENT, 3_000_000, "Аренда", TxSource.BILL)
        add(today.withDayOfMonth(10), 12, Category.UTILITIES, 180_000, "Свет", TxSource.BILL)

        val goals = listOf(
            GoalEntity(1, "Новый iPhone", 15_000_000_00, 9_600_000_00, "phone", 0, Dates.startOf(today.plusMonths(4)), false, ts(today.minusMonths(5), 10)),
            GoalEntity(2, "Отпуск в Турции", 25_000_000_00, 6_200_000_00, "travel", 1, Dates.startOf(today.plusMonths(7)), false, ts(today.minusMonths(3), 10)),
            GoalEntity(3, "Амортизационный фонд", 0, 18_500_000_00, "shield", 0, null, false, ts(today.minusMonths(12), 10)),
            GoalEntity(4, "Ноутбук для учёбы", 8_000_000_00, 8_000_000_00, "laptop", 3, null, false, ts(today.minusMonths(6), 10)),
            GoalEntity(5, "На ремонт", 0, 4_200_000_00, "shield", 0, null, false, ts(today.minusMonths(4), 10)),
        )
        val ops = listOf(
            SavingsOpEntity(1, 1, 1_500_000_00, ts(today.minusDays(8), 12)),
            SavingsOpEntity(2, 2, 800_000_00, ts(today.minusDays(3), 12)),
            SavingsOpEntity(3, 3, 1_000_000_00, ts(today.minusDays(7), 12)),
        )
        val autoMonthly = Analytics.annuity(60_000_000_00, 24.0, 36)
        val loans = listOf(
            LoanEntity(1, "Автокредит", 60_000_000_00, 24.0, 36, autoMonthly, Dates.startOf(today.minusMonths(10).withDayOfMonth(5)), 15, autoMonthly * 10, 10),
            LoanEntity(2, "Рассрочка на телевизор", 6_000_000_00, 0.0, 12, 500_000_00, Dates.startOf(today.minusMonths(7).withDayOfMonth(2)), 20, 500_000_00 * 7, 7),
        )
        val debts = listOf(
            DebtEntity(1, "Азиз", 1_500_000_00, 0, iOwe = true, affectsBalance = true, createdAt = ts(today.minusDays(12), 10), dueDate = Dates.startOf(today.plusDays(10)), note = "На ремонт"),
            DebtEntity(2, "Дилноза", 800_000_00, 300_000_00, iOwe = false, affectsBalance = true, createdAt = ts(today.minusDays(20), 10), dueDate = Dates.startOf(today.plusDays(5))),
            DebtEntity(3, "Брат", 2_000_000_00, 0, iOwe = false, affectsBalance = true, createdAt = ts(today.minusDays(40), 10), dueDate = Dates.startOf(today.minusDays(3)), note = "До зарплаты"),
        )
        val now = ts(today, 9, 30)
        val crypto = listOf(
            CryptoEntity(1, "BTC", "Bitcoin", "bitcoin", 0.0153, 58_000.0, 92_400.0, 1.8, now),
            CryptoEntity(2, "ETH", "Ethereum", "ethereum", 0.42, 2_600.0, 3_150.0, -0.7, now),
            CryptoEntity(3, "USDT", "Tether", "tether", 350.0, 1.0, 1.0, 0.0, now),
            CryptoEntity(4, "TON", "Toncoin", "the-open-network", 120.0, 5.2, 3.9, 2.4, now),
        )
        val period = Dates.period(today)
        val bills = listOf(
            BillEntity(1, "Квартплата", 3_000_000_00, Category.RENT.id, 1, period, kind = "housing"),
            BillEntity(2, "Свет", 180_000_00, Category.UTILITIES.id, 10, period, kind = "electricity"),
            BillEntity(3, "Газ", 120_000_00, Category.UTILITIES.id, 15, 0, kind = "gas"),
            BillEntity(4, "Холодная вода", 65_000_00, Category.UTILITIES.id, 19, 0, kind = "cold_water"),
            BillEntity(5, "Горячая вода", 140_000_00, Category.UTILITIES.id, 25, 0, kind = "hot_water"),
            BillEntity(6, "Отопление", 210_000_00, Category.UTILITIES.id, 25, 0, kind = "heating"),
            BillEntity(7, "Интернет", 150_000_00, Category.INTERNET.id, 20, 0, kind = "internet"),
            BillEntity(8, "Мусор", 25_000_00, Category.UTILITIES.id, 28, period, kind = "garbage"),
            BillEntity(9, "Налог на имущество", 450_000_00, Category.TAXES.id, 1, period, kind = "tax", dueMonth = 12),
            BillEntity(10, "Мобильная связь", 70_000_00, Category.INTERNET.id, 25, 0, kind = "phone"),
        )
        val birthdays = listOf(
            BirthdayEntity(1, "Мама", 21, 12, 1968, "Цветы и сертификат в спа", 3),
            BirthdayEntity(2, "Сабина", 28, 12, 0, "", 3),
            BirthdayEntity(3, "Дилшод", 2, 1, 1994),
            BirthdayEntity(4, "Сестра", 14, 2, 1999, "Наушники"),
            BirthdayEntity(5, "Тимур", 7, 12, 0),
            BirthdayEntity(6, "Папа", 9, 4, 1965),
        )
        val created = ts(today.minusDays(3), 10)
        val notes = listOf(
            NoteEntity(1, "Оплатить газ", false, today.toEpochDay(), created),
            NoteEntity(2, "Купить подарок маме", false, today.plusDays(1).toEpochDay(), created + 1),
            NoteEntity(3, "Записаться к стоматологу", false, null, created + 2),
            NoteEntity(4, "Продлить страховку авто", false, today.plusDays(5).toEpochDay(), created + 3),
            NoteEntity(5, "Сдать показания счётчиков", true, today.minusDays(1).toEpochDay(), created + 4),
            NoteEntity(6, "Вернуть книгу Азизу", false, today.minusDays(2).toEpochDay(), created + 5),
        )
        val settings = AppSettings(
            onboarded = true,
            currency = Currency.UZS,
            salary = 14_000_000_00,
            payday = 10,
            advance = 4_000_000_00,
            advanceDay = 25,
            startBalance = 6_000_000_00,
            usdRate = 12_050.0,
        )
        return FinanceData(
            settings = settings,
            transactions = tx.sortedByDescending { it.timestamp },
            goals = goals,
            savingsOps = ops,
            loans = loans,
            debts = debts,
            crypto = crypto,
            bills = bills,
            birthdays = birthdays,
            notes = notes,
        )
    }
}
