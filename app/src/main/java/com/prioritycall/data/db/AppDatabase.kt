package com.prioritycall.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.prioritycall.data.db.dao.AutoAnswerConfigDao
import com.prioritycall.data.db.dao.CallEventDao
import com.prioritycall.data.db.dao.TrustedContactDao
import com.prioritycall.data.db.entity.AutoAnswerConfigEntity
import com.prioritycall.data.db.entity.CallEventEntity
import com.prioritycall.data.db.entity.TrustedContactEntity

@Database(
    entities = [
        TrustedContactEntity::class,
        AutoAnswerConfigEntity::class,
        CallEventEntity::class,
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun trustedContactDao(): TrustedContactDao
    abstract fun autoAnswerConfigDao(): AutoAnswerConfigDao
    abstract fun callEventDao(): CallEventDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE auto_answer_configuration ADD COLUMN daysOfWeek TEXT")
                database.execSQL("ALTER TABLE trusted_contacts ADD COLUMN rank INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE trusted_contacts ADD COLUMN scheduleEnabled INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE trusted_contacts ADD COLUMN scheduleStart TEXT")
                database.execSQL("ALTER TABLE trusted_contacts ADD COLUMN scheduleEnd TEXT")
                database.execSQL("ALTER TABLE trusted_contacts ADD COLUMN daysOfWeek TEXT")
                database.execSQL("ALTER TABLE call_events ADD COLUMN callerNumberHash TEXT")
            }
        }
        
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE auto_answer_configuration ADD COLUMN unknownCallerBehavior TEXT NOT NULL DEFAULT 'RING'")
                database.execSQL("ALTER TABLE auto_answer_configuration ADD COLUMN notifyOnAutoAnswer INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "prioritycall.db"
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build().also { INSTANCE = it }
            }
    }
}
