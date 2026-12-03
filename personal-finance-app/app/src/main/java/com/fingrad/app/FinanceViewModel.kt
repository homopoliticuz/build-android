package com.fingrad.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.FinanceRepository
import com.fingrad.app.data.db.BillEntity
import com.fingrad.app.data.db.BirthdayEntity
import com.fingrad.app.data.db.NoteEntity
import com.fingrad.app.data.db.CryptoEntity
import com.fingrad.app.data.db.DebtEntity
import com.fingrad.app.data.db.GoalEntity
import com.fingrad.app.data.db.LoanEntity
import com.fingrad.app.data.db.TxEntity
import com.fingrad.app.data.prefs.AppSettings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A short message for the snackbar, optionally with an undo action. */
data class UiMessage(val text: String, val actionLabel: String? = null, val action: (() -> Unit)? = null)

/** Every user action. Default bodies make it trivial to provide a no-op implementation for previews. */
interface FinanceActions {
    fun saveTx(tx: TxEntity) {}
    fun deleteTx(tx: TxEntity) {}
    fun saveGoal(goal: GoalEntity) {}
    fun deleteGoal(goal: GoalEntity) {}
    fun deposit(goalId: Long, amount: Long) {}
    fun withdraw(goalId: Long, amount: Long) {}
    fun purchaseGoal(goalId: Long) {}
    fun saveLoan(loan: LoanEntity, creditToBalance: Boolean) {}
    fun payLoan(loanId: Long, amount: Long) {}
    fun deleteLoan(loan: LoanEntity) {}
    fun saveDebt(debt: DebtEntity) {}
    fun repayDebt(debtId: Long, amount: Long) {}
    fun deleteDebt(debt: DebtEntity) {}
    fun saveCrypto(asset: CryptoEntity) {}
    fun deleteCrypto(asset: CryptoEntity) {}
    fun refreshPrices() {}
    fun saveBill(bill: BillEntity) {}
    fun deleteBill(bill: BillEntity) {}
    fun payBill(billId: Long, amount: Long, period: Int) {}
    fun createFund(title: String, amount: Long) {}
    fun saveBirthday(b: BirthdayEntity) {}
    fun deleteBirthday(b: BirthdayEntity) {}
    fun saveNote(n: NoteEntity) {}
    fun deleteNote(n: NoteEntity) {}
    fun clearDoneNotes() {}
    fun saveSettings(settings: AppSettings) {}
    fun clearAll() {}
}

object NoActions : FinanceActions

class FinanceViewModel(private val repo: FinanceRepository) : ViewModel(), FinanceActions {

    val state: StateFlow<FinanceData?> = repo.data.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<UiMessage> = _messages

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    /** Fire-and-forget; returns Unit so actions can use expression bodies. */
    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
    private fun say(text: String) = _messages.tryEmit(UiMessage(text))

    override fun saveTx(tx: TxEntity) = launch {
        repo.saveTx(tx)
        if (tx.id == 0L) say(if (tx.income) "Доход добавлен" else "Записано")
    }

    override fun deleteTx(tx: TxEntity) = launch {
        repo.deleteTx(tx)
        _messages.tryEmit(UiMessage("Операция удалена", "Вернуть") { launch { repo.saveTx(tx) } })
    }

    override fun saveGoal(goal: GoalEntity) = launch { repo.saveGoal(goal) }

    override fun deleteGoal(goal: GoalEntity) = launch {
        repo.deleteGoal(goal)
        say("Удалено")
    }

    override fun deposit(goalId: Long, amount: Long) = launch {
        repo.deposit(goalId, amount)
        say("Пополнено")
    }

    override fun withdraw(goalId: Long, amount: Long) = launch { repo.withdraw(goalId, amount) }

    override fun purchaseGoal(goalId: Long) = launch {
        repo.purchaseGoal(goalId)
        say("Цель достигнута")
    }

    override fun saveLoan(loan: LoanEntity, creditToBalance: Boolean) = launch { repo.saveLoan(loan, creditToBalance) }

    override fun payLoan(loanId: Long, amount: Long) = launch {
        repo.payLoan(loanId, amount)
        say("Платёж внесён")
    }

    override fun deleteLoan(loan: LoanEntity) = launch { repo.deleteLoan(loan) }

    override fun saveDebt(debt: DebtEntity) = launch { repo.saveDebt(debt) }

    override fun repayDebt(debtId: Long, amount: Long) = launch {
        repo.repayDebt(debtId, amount)
        say("Возврат записан")
    }

    override fun deleteDebt(debt: DebtEntity) = launch { repo.deleteDebt(debt) }

    override fun saveCrypto(asset: CryptoEntity) = launch { repo.saveCrypto(asset) }

    override fun deleteCrypto(asset: CryptoEntity) = launch { repo.deleteCrypto(asset) }

    override fun refreshPrices() {
        if (_refreshing.value) return
        val code = state.value?.settings?.currency?.code ?: return
        _refreshing.value = true
        launch {
            try {
                val n = repo.refreshPrices(code)
                say(if (n > 0) "Курсы обновлены" else "Курс доллара обновлён")
            } catch (e: Exception) {
                say("Не удалось обновить курсы. Проверьте интернет")
            } finally {
                _refreshing.value = false
            }
        }
    }

    override fun saveBill(bill: BillEntity) = launch { repo.saveBill(bill) }

    override fun deleteBill(bill: BillEntity) = launch { repo.deleteBill(bill) }

    override fun payBill(billId: Long, amount: Long, period: Int) = launch {
        repo.payBill(billId, amount, period)
        say("Оплачено")
    }

    override fun createFund(title: String, amount: Long) = launch { repo.createFund(title, amount) }

    override fun saveBirthday(b: BirthdayEntity) = launch { repo.saveBirthday(b) }

    override fun deleteBirthday(b: BirthdayEntity) = launch { repo.deleteBirthday(b) }

    override fun saveNote(n: NoteEntity) = launch { repo.saveNote(n) }

    override fun deleteNote(n: NoteEntity) = launch {
        repo.deleteNote(n)
        _messages.tryEmit(UiMessage("Заметка удалена", "Вернуть") { launch { repo.saveNote(n) } })
    }

    override fun clearDoneNotes() = launch { repo.clearDoneNotes() }

    override fun saveSettings(settings: AppSettings) = launch { repo.saveSettings(settings) }

    override fun clearAll() = launch { repo.clearAll() }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { FinanceViewModel(container.repository) }
        }
    }
}
