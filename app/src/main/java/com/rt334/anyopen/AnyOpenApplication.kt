package com.rt334.anyopen

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.rt334.anyopen.data.local.AnyOpenDatabase
import com.rt334.anyopen.data.local.SharedPreferencesPresetSeedStore
import com.rt334.anyopen.data.local.SharedPreferencesThemeModeStore
import com.rt334.anyopen.data.local.ThemeModeStore
import com.rt334.anyopen.data.repository.AnyOpenRepository
import com.rt334.anyopen.engine.InstalledAppScanner
import com.rt334.anyopen.engine.SystemAliasManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AnyOpenApplication : Application() {

    /**
     * Process-lifetime scope for writes that must survive an Activity being finished
     * (for example, recording open history right after dispatching an intent).
     */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_LOCALE_CHANGED -> appScanner.invalidateCache()
                else -> intent?.data?.schemeSpecificPart
                    ?.takeIf { it.isNotBlank() }
                    ?.let(appScanner::invalidateCache)
            }
        }
    }

    lateinit var database: AnyOpenDatabase
        private set
    lateinit var repository: AnyOpenRepository
        private set
    lateinit var appScanner: InstalledAppScanner
        private set
    lateinit var aliasManager: SystemAliasManager
        private set
    lateinit var themeModeStore: ThemeModeStore
        private set

    override fun onCreate() {
        super.onCreate()
        database = AnyOpenDatabase.getInstance(this)
        repository = AnyOpenRepository(
            database.anyOpenDao(),
            SharedPreferencesPresetSeedStore(this)
        )
        appScanner = InstalledAppScanner(this)
        aliasManager = SystemAliasManager(this)
        themeModeStore = SharedPreferencesThemeModeStore(this)
        registerCacheInvalidation()

        applicationScope.launch {
            repository.ensureDefaultPresetsSeeded()
        }
    }

    private fun registerCacheInvalidation() {
        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val localeFilter = IntentFilter(Intent.ACTION_LOCALE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageChangeReceiver, packageFilter, Context.RECEIVER_NOT_EXPORTED)
            registerReceiver(packageChangeReceiver, localeFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(packageChangeReceiver, packageFilter)
            @Suppress("DEPRECATION")
            registerReceiver(packageChangeReceiver, localeFilter)
        }
    }
}
