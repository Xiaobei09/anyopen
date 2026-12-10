package com.rt334.anyopen.engine

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SystemAliasManagerTest {

    private lateinit var context: Context
    private lateinit var manager: SystemAliasManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        manager = SystemAliasManager(context)
        SystemEntryAlias.entries.forEach { alias ->
            context.packageManager.setComponentEnabledSetting(
                ComponentName(context.packageName, alias.className),
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    @Test
    fun `every alias exists in the manifest with the expected defaults`() {
        for (alias in SystemEntryAlias.entries) {
            val info = context.packageManager.getActivityInfo(
                ComponentName(context.packageName, alias.className),
                PackageManager.MATCH_DISABLED_COMPONENTS
            )
            assertTrue("${alias.name} must stay exported", info.exported)
            assertEquals(
                "${alias.name} manifest enabled state",
                alias.defaultEnabled,
                info.enabled
            )
        }
    }

    @Test
    fun `manager reports manifest defaults before any explicit toggle`() {
        val states = manager.getAllStates()

        SystemEntryAlias.entries.forEach { alias ->
            assertEquals("${alias.name} default", alias.defaultEnabled, states[alias])
        }
    }

    @Test
    fun `toggling one alias persists without touching the others`() {
        manager.setAliasEnabled(SystemEntryAlias.FILE_EDIT, true)
        manager.setAliasEnabled(SystemEntryAlias.FILE_VIEW, false)

        assertTrue(manager.isAliasEnabled(SystemEntryAlias.FILE_EDIT))
        assertFalse(manager.isAliasEnabled(SystemEntryAlias.FILE_VIEW))
        assertTrue(manager.isAliasEnabled(SystemEntryAlias.WEB_LINK))
        assertTrue(manager.isAliasEnabled(SystemEntryAlias.SHARE_TARGET))
    }
}
