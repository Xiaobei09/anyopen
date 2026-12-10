package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.OpenHistoryEntity
import com.example.data.model.OpenRuleEntity
import com.example.data.model.RuleTargetAppEntity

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
