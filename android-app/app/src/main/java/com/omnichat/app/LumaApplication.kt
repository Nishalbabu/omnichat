package com.omnichat.app

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.util.Log
import com.omnichat.app.data.repository.OmniChatRepository
import com.omnichat.app.notifications.LumaLiveSyncService
import com.omnichat.app.notifications.LumaNotificationCenter
import com.omnichat.app.security.KeystoreCryptoManager
import com.omnichat.app.ui.chat.LumaTimeFormatter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application entry point pre-warming Room SQLite, SharedPreferences, Keystore,
 * notification channels, foreground state, and system 12h/24h clock format off the main thread.
 */
class LumaApplication : Application() {
    private val appExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("LumaApplication", "Uncaught background init error", throwable)
    }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + appExceptionHandler)
    private val prewarmResult = CompletableDeferred<Boolean>()

    @Volatile
    var prewarmedKeystoreReady: Boolean? = null
        private set

    suspend fun awaitPrewarmedKeystoreReady(): Boolean = prewarmResult.await()

    override fun onCreate() {
        super.onCreate()
        val ctx = applicationContext
        runCatching { LumaTimeFormatter.syncWithSystem(ctx) }
        runCatching { LumaNotificationCenter.ensureChannels(ctx) }

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            private var startedCount = 0

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) {
                startedCount++
                isAppInForeground = startedCount > 0
            }
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) {
                startedCount = (startedCount - 1).coerceAtLeast(0)
                isAppInForeground = startedCount > 0
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })

        appScope.launch {
            val ready = runCatching {
                val repo = OmniChatRepository.getInstance(ctx)
                repo.ensureInitialSeed()
                if (repo.customization.value.backgroundLiveSyncEnabled) {
                    LumaLiveSyncService.syncWithPreference(ctx, enabled = true)
                }
                KeystoreCryptoManager().isKeystoreReady()
            }.onFailure { err ->
                Log.w("LumaApplication", "Prewarm failed", err)
            }.getOrDefault(false)
            prewarmedKeystoreReady = ready
            prewarmResult.complete(ready)
        }
    }

    companion object {
        @Volatile
        var isAppInForeground: Boolean = false
            private set
    }
}
