package com.recuro.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.recuro.app.data.local.converters.Converters
import com.recuro.app.data.local.dao.EntryDao
import com.recuro.app.data.local.dao.HolidayDao
import com.recuro.app.data.local.dao.MonthlyPaymentDao
import com.recuro.app.data.local.dao.OccurrenceDao
import com.recuro.app.data.local.dao.ReasonDefDao
import com.recuro.app.data.local.dao.StatusDefDao
import com.recuro.app.data.local.dao.TrackerDao
import com.recuro.app.data.local.entity.Entry
import com.recuro.app.data.local.entity.Holiday
import com.recuro.app.data.local.entity.Occurrence
import com.recuro.app.data.local.entity.ReasonDef
import com.recuro.app.data.local.entity.StatusDef
import com.recuro.app.data.local.entity.Tracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.recuro.app.data.local.entity.MonthlyPayment


@Database(
    entities = [
        Tracker::class,
        Occurrence::class,
        StatusDef::class,
        ReasonDef::class,
        Entry::class,
        Holiday::class,
        MonthlyPayment::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class RecuroDatabase : RoomDatabase() {

    abstract fun trackerDao(): TrackerDao
    abstract fun occurrenceDao(): OccurrenceDao
    abstract fun statusDefDao(): StatusDefDao
    abstract fun reasonDefDao(): ReasonDefDao
    abstract fun entryDao(): EntryDao
    abstract fun holidayDao(): HolidayDao
    abstract fun monthlyPaymentDao(): MonthlyPaymentDao

    companion object {
        private const val DB_NAME = "recuro.db"

        @Volatile
        private var instance: RecuroDatabase? = null

        private val bundledHolidays = listOf(
            Holiday(month = 1, day = 26, year = null, name = "Republic Day", isBundled = true),
            Holiday(month = 8, day = 15, year = null, name = "Independence Day", isBundled = true),
            Holiday(month = 10, day = 2, year = null, name = "Gandhi Jayanti", isBundled = true)
        )

        fun getInstance(context: Context): RecuroDatabase =
            instance ?: synchronized(this) {
                instance ?: run {
                    lateinit var built: RecuroDatabase
                    built = Room.databaseBuilder(
                        context.applicationContext,
                        RecuroDatabase::class.java,
                        DB_NAME
                    )
                        // No destructive fallback: this is a paid, offline-only app --
                        // losing a user's tracker history on an update would be the
                        // single worst thing we could ship. Every future schema change
                        // must come with a real Migration.
                        .addCallback(object : Callback() {
                            override fun onCreate(db: SupportSQLiteDatabase) {
                                super.onCreate(db)
                                // Seed the 3 bundled holidays exactly once, on first
                                // ever database creation for this install.
                                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                                    built.holidayDao().insertAll(bundledHolidays)
                                }
                            }
                        })
                        .addMigrations(*Migrations.ALL)
                        .build()
                    instance = built
                    built
                }
            }
    }
}
