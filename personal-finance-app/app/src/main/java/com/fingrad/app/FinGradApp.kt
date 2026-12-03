package com.fingrad.app

import android.app.Application
import com.fingrad.app.data.FinanceRepository
import com.fingrad.app.data.db.AppDatabase
import com.fingrad.app.data.net.PriceService
import com.fingrad.app.data.prefs.SettingsRepository
import com.fingrad.app.notify.Reminders

/** Manual dependency container: the app is small enough not to need a DI framework. */
class AppContainer(app: Application) {
    private val db = AppDatabase.create(app)
    private val settings = SettingsRepository(app)
    val repository = FinanceRepository(db, settings, PriceService())
}

class FinGradApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Reminders.createChannel(this)
        // WorkManager is unavailable in some test environments; reminders are optional there.
        runCatching { Reminders.schedule(this) }
    }
}
