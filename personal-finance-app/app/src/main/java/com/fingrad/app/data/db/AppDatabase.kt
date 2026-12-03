package com.fingrad.app.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TxEntity::class,
        GoalEntity::class,
        SavingsOpEntity::class,
        LoanEntity::class,
        DebtEntity::class,
        CryptoEntity::class,
        BillEntity::class,
        BirthdayEntity::class,
        NoteEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun txDao(): TxDao
    abstract fun goalDao(): GoalDao
    abstract fun savingsOpDao(): SavingsOpDao
    abstract fun loanDao(): LoanDao
    abstract fun debtDao(): DebtDao
    abstract fun cryptoDao(): CryptoDao
    abstract fun billDao(): BillDao
    abstract fun birthdayDao(): BirthdayDao
    abstract fun noteDao(): NoteDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "fingrad.db").build()
    }
}
