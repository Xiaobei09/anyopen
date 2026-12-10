package com.rt334.anyopen

import android.app.Application
import com.rt334.anyopen.data.local.AnyOpenDatabase
import com.rt334.anyopen.data.local.SharedPreferencesPresetSeedStore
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

    lateinit var database: AnyOpenDatabase
        private set
    lateinit var repository: AnyOpenRepository
        private set
    lateinit var appScanner: InstalledAppScanner
        private set
    lateinit var aliasManager: SystemAliasManager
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

        applicationScope.launch {
            repository.ensureDefaultPresetsSeeded()
        }
    }
}
