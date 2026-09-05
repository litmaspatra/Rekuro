package com.recuro.app

import android.app.Application
import com.recuro.app.data.local.RecuroDatabase
import com.recuro.app.data.repository.EntryRepository
import com.recuro.app.data.repository.PaymentRepository
import com.recuro.app.data.repository.TrackerRepository
import com.recuro.app.notification.ReminderNotifier
import com.recuro.app.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Deliberately no Hilt/Dagger here -- for an app this size, a handwritten
 * container is fewer moving parts, no annotation-processor build-time cost,
 * and nothing to misconfigure. Repositories are lazy singletons built from
 * the one Room database instance.
 */
class RecuroApplication : Application() {

    val database: RecuroDatabase by lazy { RecuroDatabase.getInstance(this) }

    val trackerRepository: TrackerRepository by lazy {
        TrackerRepository(
            trackerDao = database.trackerDao(),
            occurrenceDao = database.occurrenceDao(),
            statusDefDao = database.statusDefDao(),
            reasonDefDao = database.reasonDefDao()
        )
    }

    val entryRepository: EntryRepository by lazy {
        EntryRepository(
            entryDao = database.entryDao(),
            holidayDao = database.holidayDao()
        )
    }

    val paymentRepository: PaymentRepository by lazy {
        PaymentRepository(database.monthlyPaymentDao())
    }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderNotifier.ensureChannel(this)

        // Data retention: only the last 6 months of entries are kept, to save
        // space. E.g. in September, everything from before ~March gets deleted.
        CoroutineScope(Dispatchers.IO).launch {
            entryRepository.pruneOldEntries()
            paymentRepository.pruneOldPayments()
        }
    }
}
