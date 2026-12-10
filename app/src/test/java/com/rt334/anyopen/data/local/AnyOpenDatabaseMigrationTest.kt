package com.rt334.anyopen.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Recreates the version 1 schema captured from the generated Room implementation,
 * then opens it through the current database to exercise every migration.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnyOpenDatabaseMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "anyopen-migration-test.db"

    @Before
    fun setUp() {
        context.deleteDatabase(databaseName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun `migration from version 1 keeps rules and enables them by default`() = runTest {
        createVersion1Database()

        val db = openDatabase()
        try {
            val ruleWithTargets = db.anyOpenDao().getAllRulesWithTargetsOnce().single()

            assertEquals("旧规则", ruleWithTargets.rule.name)
            assertTrue(ruleWithTargets.rule.enabled)
            assertEquals(1, ruleWithTargets.targets.size)
            assertEquals("com.example.legacy", ruleWithTargets.targets.single().packageName)
        } finally {
            db.close()
        }
    }

    @Test
    fun `migrated database reopens and keeps the disabled state`() = runTest {
        createVersion1Database()

        var db = openDatabase()
        val rule = db.anyOpenDao().getAllRulesWithTargetsOnce().single().rule
        db.anyOpenDao().updateRule(rule.copy(enabled = false))
        db.close()

        db = openDatabase()
        try {
            val reopened = db.anyOpenDao().getAllRulesWithTargetsOnce().single().rule
            assertFalse(reopened.enabled)
            assertEquals(1, reopened.id)
            assertEquals("旧规则", reopened.name)
        } finally {
            db.close()
        }
    }

    @Test
    fun `legacy history rows survive with a zero matched rule id`() = runTest {
        createVersion1Database()

        val db = openDatabase()
        try {
            db.query(
                "SELECT matchedRuleName, matchedRuleId FROM open_history",
                null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("旧规则", cursor.getString(0))
                assertEquals(0L, cursor.getLong(1))
            }
        } finally {
            db.close()
        }
    }

    private fun openDatabase(): AnyOpenDatabase =
        Room.databaseBuilder(context, AnyOpenDatabase::class.java, databaseName)
            .addMigrations(AnyOpenDatabase.MIGRATION_1_2, AnyOpenDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

    private fun createVersion1Database() {
        val legacy = context.openOrCreateDatabase(databaseName, Context.MODE_PRIVATE, null)
        try {
            legacy.execSQL(
                "CREATE TABLE IF NOT EXISTS `open_rules` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`matchCategory` TEXT NOT NULL, " +
                    "`matchPattern` TEXT NOT NULL, " +
                    "`sourceAction` TEXT NOT NULL, " +
                    "`overrideMimeType` TEXT NOT NULL, " +
                    "`forwardActionMode` TEXT NOT NULL, " +
                    "`autoLaunch` INTEGER NOT NULL, " +
                    "`iconKey` TEXT NOT NULL, " +
                    "`isPreset` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL)"
            )
            legacy.execSQL(
                "CREATE TABLE IF NOT EXISTS `rule_target_apps` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`ruleId` INTEGER NOT NULL, " +
                    "`packageName` TEXT NOT NULL, " +
                    "`activityName` TEXT NOT NULL, " +
                    "`customOverrideMime` TEXT NOT NULL, " +
                    "`customForwardMode` TEXT NOT NULL, " +
                    "`isDefault` INTEGER NOT NULL, " +
                    "`sortOrder` INTEGER NOT NULL, " +
                    "`addedAt` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`ruleId`) REFERENCES `open_rules`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE )"
            )
            legacy.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_rule_target_apps_ruleId` " +
                    "ON `rule_target_apps` (`ruleId`)"
            )
            legacy.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_rule_target_apps_packageName` " +
                    "ON `rule_target_apps` (`packageName`)"
            )
            legacy.execSQL(
                "CREATE TABLE IF NOT EXISTS `open_history` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`displayName` TEXT NOT NULL, " +
                    "`uriString` TEXT NOT NULL, " +
                    "`mimeType` TEXT NOT NULL, " +
                    "`sourceAction` TEXT NOT NULL, " +
                    "`targetPackageName` TEXT NOT NULL, " +
                    "`targetAppName` TEXT NOT NULL, " +
                    "`matchedRuleName` TEXT NOT NULL, " +
                    "`overrideMimeUsed` TEXT NOT NULL, " +
                    "`timestamp` INTEGER NOT NULL)"
            )
            legacy.execSQL(
                "CREATE TABLE IF NOT EXISTS room_master_table " +
                    "(id INTEGER PRIMARY KEY,identity_hash TEXT)"
            )
            legacy.execSQL(
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                    "VALUES(42, 'b851a44bf7e45fca6381c60a0b28adfd')"
            )
            legacy.execSQL(
                "INSERT INTO open_rules " +
                    "(id, name, matchCategory, matchPattern, sourceAction, overrideMimeType, " +
                    "forwardActionMode, autoLaunch, iconKey, isPreset, createdAt) VALUES " +
                    "(1, '旧规则', 'EXTENSION', 'md', 'ACTION_VIEW', 'text/plain', " +
                    "'KEEP_ORIGINAL', 0, 'code', 0, 1000)"
            )
            legacy.execSQL(
                "INSERT INTO rule_target_apps " +
                    "(id, ruleId, packageName, activityName, customOverrideMime, " +
                    "customForwardMode, isDefault, sortOrder, addedAt) VALUES " +
                    "(1, 1, 'com.example.legacy', '', '', '', 1, 0, 1000)"
            )
            legacy.execSQL(
                "INSERT INTO open_history " +
                    "(id, displayName, uriString, mimeType, sourceAction, " +
                    "targetPackageName, targetAppName, matchedRuleName, " +
                    "overrideMimeUsed, timestamp) VALUES " +
                    "(1, '旧记录', 'https://example.com/legacy', 'text/uri-list', 'VIEW', " +
                    "'com.example.legacy', '旧应用', '旧规则', '', 2000)"
            )
            legacy.version = 1
        } finally {
            legacy.close()
        }
    }
}
