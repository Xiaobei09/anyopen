package com.rt334.anyopen.ui.viewmodel

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.rt334.anyopen.data.local.AnyOpenDatabase
import com.rt334.anyopen.data.repository.AnyOpenRepository
import com.rt334.anyopen.engine.InstalledAppInfo
import com.rt334.anyopen.engine.InstalledAppScanner
import com.rt334.anyopen.engine.SystemAliasManager
import com.rt334.anyopen.testing.FakePresetSeedStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnyOpenViewModelTest {

    private lateinit var context: Context
    private lateinit var db: AnyOpenDatabase
    private lateinit var repository: AnyOpenRepository
    private lateinit var aliasManager: SystemAliasManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnyOpenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnyOpenRepository(db.anyOpenDao(), FakePresetSeedStore())
        aliasManager = SystemAliasManager(context)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        db.close()
    }

    @Test
    fun `failed scan does not start the cache window`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val scanner = FakeScanner(context).apply { failNext = true }
        val viewModel = AnyOpenViewModel(repository, scanner, aliasManager)
        advanceUntilIdle()

        assertEquals(1, scanner.calls)

        viewModel.refreshInstalledApps()
        advanceUntilIdle()

        assertEquals(2, scanner.calls)
    }

    @Test
    fun `failed scan exposes the error flag`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val scanner = FakeScanner(context).apply { failNext = true }
        val viewModel = AnyOpenViewModel(repository, scanner, aliasManager)
        advanceUntilIdle()

        assertTrue(viewModel.scanError.value)
        assertTrue(viewModel.installedApps.value.isEmpty())
        assertFalse(viewModel.isScanningApps.value)
    }

    @Test
    fun `successful retry clears the scan error`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val scanner = FakeScanner(context).apply { failNext = true }
        val viewModel = AnyOpenViewModel(repository, scanner, aliasManager)
        advanceUntilIdle()
        assertTrue(viewModel.scanError.value)

        viewModel.refreshInstalledApps()
        advanceUntilIdle()

        assertFalse(viewModel.scanError.value)
        assertEquals(1, viewModel.installedApps.value.size)
    }

    @Test
    fun `successful scan is reused inside the ttl`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val scanner = FakeScanner(context)
        val viewModel = AnyOpenViewModel(repository, scanner, aliasManager)
        advanceUntilIdle()

        assertEquals(1, scanner.calls)

        viewModel.refreshInstalledApps()
        advanceUntilIdle()
        assertEquals(1, scanner.calls)

        viewModel.refreshInstalledApps(force = true)
        advanceUntilIdle()
        assertEquals(2, scanner.calls)
    }

    @Test
    fun `cache invalidation forces a rescan inside the ttl`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val scanner = FakeScanner(context)
        val viewModel = AnyOpenViewModel(repository, scanner, aliasManager)
        advanceUntilIdle()

        assertEquals(1, scanner.calls)

        scanner.invalidateCache("com.rt334.anyopen.fake")
        viewModel.refreshInstalledApps()
        advanceUntilIdle()

        assertEquals(2, scanner.calls)
    }

    private class FakeScanner(context: Context) : InstalledAppScanner(context) {
        var calls = 0
        var failNext = false

        override suspend fun scanAllVisibleApps(): List<InstalledAppInfo> {
            calls++
            if (failNext) {
                failNext = false
                error("scan failed")
            }
            return listOf(
                InstalledAppInfo(
                    packageName = "com.rt334.anyopen.fake",
                    label = "Fake",
                    isSystemApp = false,
                    launcherActivity = "",
                    exportedActivities = emptyList()
                )
            )
        }
    }
}
