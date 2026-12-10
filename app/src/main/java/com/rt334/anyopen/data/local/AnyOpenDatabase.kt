package com.rt334.anyopen.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleTargetAppEntity

@Database(
    entities = [
        OpenRuleEntity::class,
        RuleTargetAppEntity::class,
        OpenHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AnyOpenDatabase : RoomDatabase() {
    abstract fun anyOpenDao(): AnyOpenDao

    companion object {
        @Volatile
        private var INSTANCE: AnyOpenDatabase? = null

        /** Version 1 databases predate the rule switch; existing rows stay enabled. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE open_rules ADD COLUMN enabled INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        fun getInstance(context: Context): AnyOpenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AnyOpenDatabase::class.java,
                    "anyopen_routes.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
