package com.fingrad.app.data.db

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Income or expense. [amount] is positive, in minor units. */
@Immutable
@Entity(tableName = "transactions", indices = [Index("timestamp")])
data class TxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Long,
    val income: Boolean,
    val category: String,
    val note: String = "",
    val timestamp: Long,
    val source: Int = 0,
    /** Id of the bill or loan this payment belongs to, 0 for ordinary operations. */
    @ColumnInfo(defaultValue = "0") val refId: Long = 0,
)

/** A savings pot. [saved] is the current amount in the pot, [target] is 0 for open-ended pots. */
@Immutable
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val target: Long,
    val saved: Long,
    val icon: String,
    val color: Int,
    val deadline: Long? = null,
    val completed: Boolean = false,
    val createdAt: Long,
)

/** Money moved from the free balance into a pot (positive) or back (negative). */
@Immutable
@Entity(tableName = "savings_ops", indices = [Index("timestamp")])
data class SavingsOpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amount: Long,
    val timestamp: Long,
)

@Immutable
@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val principal: Long,
    val rate: Double,
    val termMonths: Int,
    val monthly: Long,
    val startDate: Long,
    val paymentDay: Int,
    val paidTotal: Long = 0,
    val paymentsMade: Int = 0,
    val closed: Boolean = false,
)

@Immutable
@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val person: String,
    val amount: Long,
    val returned: Long = 0,
    val iOwe: Boolean,
    val affectsBalance: Boolean,
    val createdAt: Long,
    val dueDate: Long? = null,
    val note: String = "",
    val closed: Boolean = false,
)

/** Crypto holding. Prices are in USD. */
@Immutable
@Entity(tableName = "crypto")
data class CryptoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val name: String,
    val coinId: String,
    val amount: Double,
    val buyPrice: Double,
    val price: Double,
    val change24h: Double = 0.0,
    val updatedAt: Long = 0,
)

/** Recurring monthly payment. [lastPaidPeriod] is yyyy*100+month of the last paid month. */
@Immutable
@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Long,
    val category: String,
    val day: Int,
    val lastPaidPeriod: Int = 0,
    val active: Boolean = true,
    /** [com.fingrad.app.domain.UtilityKind] id: which part of the house this bill belongs to. */
    @ColumnInfo(defaultValue = "other") val kind: String = "other",
    /** 0 for a monthly bill, 1..12 for a yearly one (e.g. property tax) due in that month. */
    @ColumnInfo(defaultValue = "0") val dueMonth: Int = 0,
)

/** Someone's birthday. [year] is 0 when unknown. */
@Immutable
@Entity(tableName = "birthdays")
data class BirthdayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val day: Int,
    val month: Int,
    val year: Int = 0,
    val note: String = "",
    /** Remind this many days in advance (plus the day before and the day itself). */
    val remindDays: Int = 3,
)

/** Planner entry. [date] is an epoch day, null for an undated note. */
@Immutable
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val done: Boolean = false,
    val date: Long? = null,
    val createdAt: Long,
)
