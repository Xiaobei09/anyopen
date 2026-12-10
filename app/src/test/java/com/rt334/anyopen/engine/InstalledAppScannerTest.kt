package com.rt334.anyopen.engine

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InstalledAppScannerTest {

    @Test
    fun `scan keeps exported activities from the bulk package query`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        installTestPackage(context)

        val app = InstalledAppScanner(context)
            .scanAllVisibleApps()
            .firstOrNull { it.packageName == PACKAGE }

        assertTrue("scanner should expose the installed package", app != null)
        assertTrue(
            "exported activity without an intent filter should survive the bulk PackageInfo load",
            app!!.exportedActivities.any { it.className == EXPORTED_ACTIVITY }
        )
    }

    @Test
    fun `invalidate cache refreshes a renamed app label`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        installTestPackage(context, label = "Old Label")
        val scanner = InstalledAppScanner(context)
        assertEquals("Old Label", scanner.getAppLabel(PACKAGE))

        installTestPackage(context, label = "New Label")
        scanner.invalidateCache(PACKAGE)

        assertEquals("New Label", scanner.getAppLabel(PACKAGE))
    }

    private fun installTestPackage(context: Context, label: String = "Test Target") {
        val packageManager = context.packageManager
        val shadowPackageManager = shadowOf(packageManager)
        val appInfo = ApplicationInfo().apply {
            packageName = PACKAGE
            name = label
            flags = 0
            nonLocalizedLabel = label
        }

        fun activity(name: String) = ActivityInfo().apply {
            packageName = PACKAGE
            this.name = name
            exported = true
            enabled = true
            applicationInfo = appInfo
        }

        // Mirror a real install: the launcher component exists first, then the
        // package carries the full activity list used by the bulk query.
        shadowPackageManager.addActivityIfNotPresent(ComponentName(PACKAGE, LAUNCHER_ACTIVITY))
        shadowPackageManager.addIntentFilterForActivity(
            ComponentName(PACKAGE, LAUNCHER_ACTIVITY),
            IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                addCategory(Intent.CATEGORY_DEFAULT)
            }
        )
        shadowPackageManager.installPackage(
            PackageInfo().apply {
                packageName = PACKAGE
                applicationInfo = appInfo
                activities = arrayOf(
                    activity(LAUNCHER_ACTIVITY),
                    activity(EXPORTED_ACTIVITY)
                )
            }
        )
    }

    private companion object {
        const val PACKAGE = "com.rt334.anyopen.testtarget"
        const val LAUNCHER_ACTIVITY = "$PACKAGE.MainActivity"
        const val EXPORTED_ACTIVITY = "$PACKAGE.ShareActivity"
    }
}
