package com.fingrad.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.fingrad.app.FinGradApp
import com.fingrad.app.MainActivity
import com.fingrad.app.R
import com.fingrad.app.data.FinanceData
import com.fingrad.app.domain.Analytics
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** One notification. [key] keeps notifications of different things apart. */
data class Reminder(val key: String, val title: String, val text: String)

object Reminders {
    private const val CHANNEL = "reminders"
    private const val WORK = "daily_reminders"

    /** Everything worth a notification today. Pure, so it is easy to test. */
    fun collect(d: FinanceData, today: LocalDate): List<Reminder> {
        val currency = d.settings.currency
        val out = mutableListOf<Reminder>()
        fun inDays(n: Int) = when (n) {
            0 -> "Сегодня"
            1 -> "Завтра"
            else -> "Через $n ${Dates.daysWord(n)}"
        }

        for (b in Analytics.upcomingBirthdays(d, today)) {
            if (b.daysLeft == 0 || b.daysLeft == 1 || b.daysLeft == b.birthday.remindDays) {
                val text = listOfNotNull(inDays(b.daysLeft), b.turns?.let { "исполнится $it" }, b.birthday.note.ifBlank { null }).joinToString(" · ")
                out += Reminder("bday_${b.birthday.id}", "День рождения: ${b.birthday.name}", text)
            }
        }
        for (n in d.notes) {
            if (!n.done && n.date == today.toEpochDay()) out += Reminder("note_${n.id}", "Планер", n.text)
        }
        for (s in Analytics.billStatuses(d, today)) {
            if (s.thisMonth && !s.paid && s.daysLeft in 0..1) {
                out += Reminder("bill_${s.bill.id}", "Оплатить: ${s.bill.title}", "${inDays(s.daysLeft)} · ${Money.format(s.bill.amount, currency)}")
            }
        }
        for (l in d.loans.filter { !it.closed }) {
            val info = Analytics.loanInfo(l, today)
            if (info.daysLeft in 0..1) {
                out += Reminder("loan_${l.id}", "Платёж по кредиту: ${l.title}", "${inDays(info.daysLeft)} · ${Money.format(l.monthly, currency)}")
            }
        }
        return out
    }

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Напоминания", NotificationManager.IMPORTANCE_DEFAULT))
    }

    /** Runs once a day, around 9 in the morning. */
    fun schedule(context: Context) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(9, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMinutes()
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun post(context: Context, items: List<Reminder>) {
        if (items.isEmpty()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val manager = NotificationManagerCompat.from(context)
        for (r in items) {
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle(r.title)
                .setContentText(r.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(r.text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            try {
                manager.notify(r.key.hashCode(), n)
            } catch (_: SecurityException) {
                return
            }
        }
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? FinGradApp ?: return Result.success()
        val data = app.container.repository.data.first()
        Reminders.post(applicationContext, Reminders.collect(data, LocalDate.now()))
        return Result.success()
    }
}
