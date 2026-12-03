package com.fingrad.app.data

import androidx.compose.runtime.Immutable
import androidx.room.withTransaction
import com.fingrad.app.data.db.AppDatabase
import com.fingrad.app.data.db.BillEntity
import com.fingrad.app.data.db.BirthdayEntity
import com.fingrad.app.data.db.NoteEntity
import com.fingrad.app.data.db.CryptoEntity
import com.fingrad.app.data.db.DebtEntity
import com.fingrad.app.data.db.GoalEntity
import com.fingrad.app.data.db.LoanEntity
import com.fingrad.app.data.db.SavingsOpEntity
import com.fingrad.app.data.db.TxEntity
import com.fingrad.app.data.net.PriceService
import com.fingrad.app.data.prefs.AppSettings
import com.fingrad.app.data.prefs.SettingsRepository
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.TxSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Everything the UI needs, in one immutable snapshot. */
@Immutable
data class FinanceData(
    val settings: AppSettings = AppSettings(),
    val transactions: List<TxEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val savingsOps: List<SavingsOpEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val crypto: List<CryptoEntity> = emptyList(),
    val bills: List<BillEntity> = emptyList(),
    val birthdays: List<BirthdayEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
) {
    /** Open-ended pots (target = 0) are savings funds, pots with a target are goals. */
    val funds: List<GoalEntity> get() = goals.filter { it.target <= 0 }
    val targets: List<GoalEntity> get() = goals.filter { it.target > 0 }
}

class FinanceRepository(
    private val db: AppDatabase,
    private val settingsRepo: SettingsRepository,
    private val prices: PriceService,
) {
    private data class Part(
        val tx: List<TxEntity>,
        val goals: List<GoalEntity>,
        val ops: List<SavingsOpEntity>,
        val loans: List<LoanEntity>,
        val debts: List<DebtEntity>,
    )

    private data class Part2(
        val crypto: List<CryptoEntity>,
        val bills: List<BillEntity>,
        val birthdays: List<BirthdayEntity>,
        val notes: List<NoteEntity>,
    )

    val data: Flow<FinanceData> = combine(
        combine(
            db.txDao().observeAll(),
            db.goalDao().observeAll(),
            db.savingsOpDao().observeAll(),
            db.loanDao().observeAll(),
            db.debtDao().observeAll(),
        ) { tx, goals, ops, loans, debts -> Part(tx, goals, ops, loans, debts) },
        combine(
            db.cryptoDao().observeAll(),
            db.billDao().observeAll(),
            db.birthdayDao().observeAll(),
            db.noteDao().observeAll(),
        ) { crypto, bills, birthdays, notes -> Part2(crypto, bills, birthdays, notes) },
        settingsRepo.settings,
    ) { part, part2, settings ->
        FinanceData(
            settings, part.tx, part.goals, part.ops, part.loans, part.debts,
            part2.crypto, part2.bills, part2.birthdays, part2.notes,
        )
    }

    private fun now() = System.currentTimeMillis()

    // ---- Settings
    suspend fun saveSettings(s: AppSettings) = settingsRepo.save(s)

    // ---- Transactions
    suspend fun saveTx(tx: TxEntity) {
        db.txDao().upsert(tx)
    }

    suspend fun deleteTx(tx: TxEntity) = db.txDao().delete(tx)

    // ---- Goals
    suspend fun saveGoal(goal: GoalEntity) {
        db.goalDao().upsert(goal)
    }

    /** Deletes the pot; whatever was saved returns to the free balance. */
    suspend fun deleteGoal(goal: GoalEntity) = db.withTransaction {
        if (goal.saved > 0) db.savingsOpDao().upsert(SavingsOpEntity(goalId = goal.id, amount = -goal.saved, timestamp = now()))
        db.goalDao().delete(goal)
    }

    /** Creates a savings fund (a pot without a target) holding [amount]. */
    suspend fun createFund(title: String, amount: Long) = db.withTransaction {
        val id = db.goalDao().upsert(
            GoalEntity(title = title, target = 0, saved = 0, icon = "shield", color = 0, createdAt = now()),
        )
        if (amount > 0) {
            db.savingsOpDao().upsert(SavingsOpEntity(goalId = id, amount = amount, timestamp = now()))
            db.goalDao().get(id)?.let { db.goalDao().upsert(it.copy(saved = amount)) }
        }
    }

    suspend fun deposit(goalId: Long, amount: Long) = db.withTransaction {
        val goal = db.goalDao().get(goalId) ?: return@withTransaction
        db.savingsOpDao().upsert(SavingsOpEntity(goalId = goalId, amount = amount, timestamp = now()))
        db.goalDao().upsert(goal.copy(saved = goal.saved + amount))
    }

    suspend fun withdraw(goalId: Long, amount: Long) = db.withTransaction {
        val goal = db.goalDao().get(goalId) ?: return@withTransaction
        val value = amount.coerceAtMost(goal.saved)
        if (value <= 0) return@withTransaction
        db.savingsOpDao().upsert(SavingsOpEntity(goalId = goalId, amount = -value, timestamp = now()))
        db.goalDao().upsert(goal.copy(saved = goal.saved - value))
    }

    /** The dream is bought: money leaves the pot as an expense and the goal is marked as reached. */
    suspend fun purchaseGoal(goalId: Long) = db.withTransaction {
        val goal = db.goalDao().get(goalId) ?: return@withTransaction
        val t = now()
        if (goal.saved > 0) {
            db.savingsOpDao().upsert(SavingsOpEntity(goalId = goal.id, amount = -goal.saved, timestamp = t))
            db.txDao().upsert(
                TxEntity(
                    amount = goal.saved, income = false, category = Category.GOAL_PURCHASE.id,
                    note = goal.title, timestamp = t, source = TxSource.GOAL,
                ),
            )
        }
        db.goalDao().upsert(goal.copy(saved = 0, completed = true))
    }

    // ---- Loans
    suspend fun saveLoan(loan: LoanEntity, creditToBalance: Boolean) = db.withTransaction {
        val isNew = loan.id == 0L
        db.loanDao().upsert(loan)
        if (isNew && creditToBalance && loan.principal > 0) {
            db.txDao().upsert(
                TxEntity(
                    amount = loan.principal, income = true, category = Category.LOAN_IN.id,
                    note = loan.title, timestamp = now(), source = TxSource.LOAN,
                ),
            )
        }
    }

    suspend fun payLoan(loanId: Long, amount: Long) = db.withTransaction {
        val loan = db.loanDao().get(loanId) ?: return@withTransaction
        db.txDao().upsert(
            TxEntity(
                amount = amount, income = false, category = Category.LOAN.id,
                note = loan.title, timestamp = now(), source = TxSource.LOAN, refId = loan.id,
            ),
        )
        val paid = loan.paidTotal + amount
        val total = loan.monthly * loan.termMonths
        db.loanDao().upsert(
            loan.copy(paidTotal = paid, paymentsMade = loan.paymentsMade + 1, closed = total in 1..paid),
        )
    }

    suspend fun deleteLoan(loan: LoanEntity) = db.loanDao().delete(loan)

    // ---- Debts
    suspend fun saveDebt(debt: DebtEntity) = db.withTransaction {
        val isNew = debt.id == 0L
        db.debtDao().upsert(debt)
        if (isNew && debt.affectsBalance && debt.amount > 0) {
            db.txDao().upsert(
                TxEntity(
                    amount = debt.amount,
                    income = debt.iOwe,
                    category = if (debt.iOwe) Category.DEBT_BORROW.id else Category.DEBT_LEND.id,
                    note = debt.person, timestamp = now(), source = TxSource.DEBT,
                ),
            )
        }
    }

    suspend fun repayDebt(debtId: Long, amount: Long) = db.withTransaction {
        val debt = db.debtDao().get(debtId) ?: return@withTransaction
        val left = debt.amount - debt.returned
        val value = amount.coerceAtMost(left)
        if (value <= 0) return@withTransaction
        val returned = debt.returned + value
        db.debtDao().upsert(debt.copy(returned = returned, closed = returned >= debt.amount))
        if (debt.affectsBalance) {
            db.txDao().upsert(
                TxEntity(
                    amount = value,
                    income = !debt.iOwe,
                    category = if (debt.iOwe) Category.DEBT_REPAY.id else Category.DEBT_COLLECT.id,
                    note = debt.person, timestamp = now(), source = TxSource.DEBT,
                ),
            )
        }
    }

    suspend fun deleteDebt(debt: DebtEntity) = db.debtDao().delete(debt)

    // ---- Crypto
    suspend fun saveCrypto(asset: CryptoEntity) {
        db.cryptoDao().upsert(asset)
    }

    suspend fun deleteCrypto(asset: CryptoEntity) = db.cryptoDao().delete(asset)

    /** Refreshes coin prices and the USD rate. Returns the number of updated coins. */
    suspend fun refreshPrices(currencyCode: String): Int {
        val assets = db.cryptoDao().getAll()
        val ids = assets.map { it.coinId }.filter { it.isNotBlank() }
        val quotes = if (ids.isEmpty()) emptyMap() else prices.coinQuotes(ids)
        val t = now()
        val updated = assets.mapNotNull { a ->
            quotes[a.coinId]?.let { q -> a.copy(price = q.priceUsd, change24h = q.change24h, updatedAt = t) }
        }
        if (updated.isNotEmpty()) db.cryptoDao().upsertAll(updated)
        prices.usdRate(currencyCode)?.let { settingsRepo.setUsdRate(it) }
        return updated.size
    }

    // ---- Bills
    suspend fun saveBill(bill: BillEntity) {
        db.billDao().upsert(bill)
    }

    suspend fun deleteBill(bill: BillEntity) = db.billDao().delete(bill)

    suspend fun payBill(billId: Long, amount: Long, period: Int) = db.withTransaction {
        val bill = db.billDao().get(billId) ?: return@withTransaction
        db.txDao().upsert(
            TxEntity(
                amount = amount, income = false, category = bill.category,
                note = bill.title, timestamp = now(), source = TxSource.BILL, refId = bill.id,
            ),
        )
        db.billDao().upsert(bill.copy(lastPaidPeriod = period))
    }

    // ---- Birthdays
    suspend fun saveBirthday(b: BirthdayEntity) {
        db.birthdayDao().upsert(b)
    }

    suspend fun deleteBirthday(b: BirthdayEntity) = db.birthdayDao().delete(b)

    // ---- Planner
    suspend fun saveNote(n: NoteEntity) {
        db.noteDao().upsert(n)
    }

    suspend fun deleteNote(n: NoteEntity) = db.noteDao().delete(n)

    suspend fun clearDoneNotes() = db.noteDao().clearDone()

    // ---- Everything
    suspend fun clearAll() {
        db.withTransaction {
            db.txDao().clear()
            db.goalDao().clear()
            db.savingsOpDao().clear()
            db.loanDao().clear()
            db.debtDao().clear()
            db.cryptoDao().clear()
            db.billDao().clear()
            db.birthdayDao().clear()
            db.noteDao().clear()
        }
        settingsRepo.clear()
    }
}
