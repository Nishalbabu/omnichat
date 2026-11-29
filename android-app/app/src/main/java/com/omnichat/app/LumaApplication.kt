package com.omnichat.app

import android.app.Application
import com.omnichat.app.data.repository.OmniChatRepository
import com.omnichat.app.security.KeystoreCryptoManager
import com.omnichat.app.ui.chat.LumaTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application entry point pre-warming Room SQLite, SharedPreferences, Keystore,
 * and system 12h/24h clock format off the main thread in parallel with Activity launch.
 */
class LumaApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var prewarmedKeystoreReady: Boolean? = null
        private set

    override fun onCreate() {
        super.onCreate()
        val ctx = applicationContext
        LumaTimeFormatter.syncWithSystem(ctx)
        appScope.launch {
            val repo = OmniChatRepository.getInstance(ctx)
            repo.ensureInitialSeed()
            prewarmedKeystoreReady = KeystoreCryptoManager().isKeystoreReady()
        }
    }
}
