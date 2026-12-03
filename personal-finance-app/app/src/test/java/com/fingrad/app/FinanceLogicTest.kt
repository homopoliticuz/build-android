package com.fingrad.app

import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.SavingsOpEntity
import com.fingrad.app.data.db.TxEntity
import com.fingrad.app.data.prefs.AppSettings
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Money
import com.fingrad.app.domain.TxSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceLogicTest {
    private fun fmt(minor: Long, c: Currency) = Money.format(minor, c).replace(' ', ' ')

    @Test fun formatsAndRoundsBigAmounts() {
        assertEquals("125,50 ₽", fmt(12_550, Currency.RUB))
        assertEquals("1 234 568 сум", fmt(123_456_789, Currency.UZS))
        assertEquals("−9 000 сум", fmt(-900_000, Currency.UZS))
    }

    @Test fun parsesUserInput() {
        assertEquals(1_250_050L, Money.parse("12 500,5"))
        assertEquals(1_250_050L, Money.parse("12500.50"))
        assertEquals(null, Money.parse(""))
        assertEquals(null, Money.parse("1.2.3"))
    }

    @Test fun annuityPayment() {
        // 60 000 000 at 24% for 36 months ≈ 2 353 974 per month.
        val m = Analytics.annuity(60_000_000_00, 24.0, 36) / 100
        assertTrue("got $m", m in 2_353_000..2_355_000)
        assertEquals(500_000_00L, Analytics.annuity(6_000_000_00, 0.0, 12))
    }

    @Test fun freeBalanceCountsIncomeExpenseAndSavings() {
        fun tx(id: Long, amount: Long, c: Category) =
            TxEntity(id = id, amount = amount, income = c.income, category = c.id, note = "", timestamp = 0, source = TxSource.MANUAL)
        val d = FinanceData(
            settings = AppSettings(onboarded = true, startBalance = 1_000_00),
            transactions = listOf(tx(1, 500_00, Category.SALARY), tx(2, 200_00, Category.LUNCH)),
            savingsOps = listOf(SavingsOpEntity(1, 1, 100_00, 0)),
        )
        assertEquals(1_200_00L, Analytics.overview(d).freeBalance)
    }

    @Test fun sampleDataIsConsistent() {
        val d = SampleData.build()
        val o = Analytics.overview(d)
        assertTrue(o.freeBalance > 0)
        val today = Analytics.today(d, SampleData.today)
        assertTrue(today.allowance > 0 && today.allowance % 100 == 0L)
    }

    @Test fun yearlyBillCountsOnlyInItsMonth() {
        val tax = com.fingrad.app.data.db.BillEntity(1, "Налог", 100_00, Category.TAXES.id, 15, 0, kind = "tax", dueMonth = 3)
        val inMarch = Analytics.billStatus(tax, java.time.LocalDate.of(2026, 3, 10))
        assertTrue(inMarch.thisMonth && !inMarch.paid && inMarch.daysLeft == 5)
        val inMay = Analytics.billStatus(tax, java.time.LocalDate.of(2026, 5, 10))
        assertTrue(!inMay.thisMonth && inMay.overdue)
    }

    @Test fun nextBirthdayWrapsToNextYear() {
        val b = com.fingrad.app.data.db.BirthdayEntity(1, "Дилшод", 2, 1, 1994)
        val info = Analytics.nextBirthday(b, java.time.LocalDate.of(2026, 12, 30))
        assertEquals(java.time.LocalDate.of(2027, 1, 2), info.next)
        assertEquals(3, info.daysLeft)
        assertEquals(33, info.turns)
    }

    @Test fun remindersCoverBirthdaysNotesAndBills() {
        val titles = com.fingrad.app.notify.Reminders.collect(SampleData.build(), SampleData.today).map { it.title }
        assertTrue(titles.toString(), "День рождения: Мама" in titles)
        assertTrue(titles.toString(), "Планер" in titles)
        assertTrue(titles.toString(), "Оплатить: Холодная вода" in titles)
    }
}
