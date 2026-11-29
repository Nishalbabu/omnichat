package com.omnichat.app

import android.app.Application
import com.omnichat.app.data.repository.OmniChatRepository
import com.omnichat.app.security.KeystoreCryptoManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application entry point pre-warming Room SQLite, SharedPreferences, and Keystore
 * off the main thread in parallel with Activity launch.
 */
class LumaApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var prewarmedKeystoreReady: Boolean? = null
        private set

    override fun onCreate() {
        super.onCreate()
        val ctx = applicationContext
        appScope.launch {
            val repo = OmniChatRepository.getInstance(ctx)
            repo.ensureInitialSeed()
            prewarmedKeystoreReady = KeystoreCryptoManager().isKeystoreReady()
        }
    }
}
