package com.fingrad.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TxDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<TxEntity>>

    @Upsert
    suspend fun upsert(tx: TxEntity): Long

    @Delete
    suspend fun delete(tx: TxEntity)

    @Query("DELETE FROM transactions")
    suspend fun clear()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY completed ASC, createdAt ASC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun get(id: Long): GoalEntity?

    @Upsert
    suspend fun upsert(goal: GoalEntity): Long

    @Delete
    suspend fun delete(goal: GoalEntity)

    @Query("DELETE FROM goals")
    suspend fun clear()
}

@Dao
interface SavingsOpDao {
    @Query("SELECT * FROM savings_ops ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<SavingsOpEntity>>

    @Upsert
    suspend fun upsert(op: SavingsOpEntity): Long

    @Query("DELETE FROM savings_ops")
    suspend fun clear()
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans ORDER BY closed ASC, id ASC")
    fun observeAll(): Flow<List<LoanEntity>>

    @Query("SELECT * FROM loans WHERE id = :id")
    suspend fun get(id: Long): LoanEntity?

    @Upsert
    suspend fun upsert(loan: LoanEntity): Long

    @Delete
    suspend fun delete(loan: LoanEntity)

    @Query("DELETE FROM loans")
    suspend fun clear()
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY closed ASC, createdAt DESC")
    fun observeAll(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun get(id: Long): DebtEntity?

    @Upsert
    suspend fun upsert(debt: DebtEntity): Long

    @Delete
    suspend fun delete(debt: DebtEntity)

    @Query("DELETE FROM debts")
    suspend fun clear()
}

@Dao
interface CryptoDao {
    @Query("SELECT * FROM crypto ORDER BY id ASC")
    fun observeAll(): Flow<List<CryptoEntity>>

    @Query("SELECT * FROM crypto")
    suspend fun getAll(): List<CryptoEntity>

    @Upsert
    suspend fun upsert(asset: CryptoEntity): Long

    @Upsert
    suspend fun upsertAll(assets: List<CryptoEntity>)

    @Delete
    suspend fun delete(asset: CryptoEntity)

    @Query("DELETE FROM crypto")
    suspend fun clear()
}

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY day ASC, id ASC")
    fun observeAll(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun get(id: Long): BillEntity?

    @Upsert
    suspend fun upsert(bill: BillEntity): Long

    @Delete
    suspend fun delete(bill: BillEntity)

    @Query("DELETE FROM bills")
    suspend fun clear()
}

@Dao
interface BirthdayDao {
    @Query("SELECT * FROM birthdays ORDER BY month ASC, day ASC, name ASC")
    fun observeAll(): Flow<List<BirthdayEntity>>

    @Upsert
    suspend fun upsert(b: BirthdayEntity): Long

    @Delete
    suspend fun delete(b: BirthdayEntity)

    @Query("DELETE FROM birthdays")
    suspend fun clear()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY done ASC, date IS NULL, date ASC, createdAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Upsert
    suspend fun upsert(n: NoteEntity): Long

    @Delete
    suspend fun delete(n: NoteEntity)

    @Query("DELETE FROM notes WHERE done = 1")
    suspend fun clearDone()

    @Query("DELETE FROM notes")
    suspend fun clear()
}
