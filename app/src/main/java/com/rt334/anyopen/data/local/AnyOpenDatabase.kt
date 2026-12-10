package com.rt334.anyopen.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.rt334.anyopen.data.model.OpenHistoryEntity
import com.rt334.anyopen.data.model.OpenRuleEntity
import com.rt334.anyopen.data.model.RuleTargetAppEntity

@Database(
    entities = [
        OpenRuleEntity::class,
        RuleTargetAppEntity::class,
        OpenHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AnyOpenDatabase : RoomDatabase() {
    abstract fun anyOpenDao(): AnyOpenDao

    companion object {
        @Volatile
        private var INSTANCE: AnyOpenDatabase? = null

        fun getInstance(context: Context): AnyOpenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AnyOpenDatabase::class.java,
                    "anyopen_routes.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
