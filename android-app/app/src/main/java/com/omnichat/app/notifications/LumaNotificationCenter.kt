package com.omnichat.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.omnichat.app.MainActivity
import com.omnichat.app.R
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaInAppTone
import com.omnichat.app.ui.inbox.ConversationCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Manages Luma's separated Android notification channels (Personal, Groups, Channels),
 * clickable deep-link message notifications, and low-latency WhatsApp-style in-app tones.
 */
object LumaNotificationCenter {
    const val CHANNEL_PERSONAL = "luma_personal_messages"
    const val CHANNEL_GROUPS = "luma_group_messages"
    const val CHANNEL_CHANNELS = "luma_channel_messages"
    const val EXTRA_OPEN_CONVERSATION_ID = "extra_open_conversation_id"

    private const val SAMPLE_RATE = 44_100
    private const val MIN_TONE_INTERVAL_MS = 650L

    private val toneScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pcmCache = ConcurrentHashMap<LumaInAppTone, ShortArray>()

    @Volatile
    private var lastTonePlayMs = 0L

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existingIds = manager.notificationChannels.map { it.id }.toSet()

        val desired = listOf(
            NotificationChannel(
                CHANNEL_PERSONAL,
                "Personal Chats",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Direct personal Telegram messages."
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_GROUPS,
                "Group Chats",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Group chat messages."
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_CHANNELS,
                "Channels",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Telegram broadcast channel posts."
            }
        )
        desired.forEach { channel ->
            if (!existingIds.contains(channel.id)) {
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun isCategoryEnabled(category: ConversationCategory, customization: LumaCustomization): Boolean {
        return when (category) {
            ConversationCategory.PERSONAL -> customization.notifyPersonal
            ConversationCategory.GROUPS -> customization.notifyGroups
            ConversationCategory.WORK -> customization.notifyChannels
        }
    }

    fun postIncomingMessageNotification(
        context: Context,
        conversationId: String,
        title: String,
        senderName: String?,
        body: String,
        category: ConversationCategory,
        customization: LumaCustomization
    ) {
        if (!isCategoryEnabled(category, customization)) return
        if (!ReminderScheduler.hasPostNotificationsPermission(context)) return

        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channelId = when (category) {
            ConversationCategory.PERSONAL -> CHANNEL_PERSONAL
            ConversationCategory.GROUPS -> CHANNEL_GROUPS
            ConversationCategory.WORK -> CHANNEL_CHANNELS
        }

        val launchIntent = Intent(context.applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CONVERSATION_ID, conversationId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context.applicationContext,
            conversationId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayText = if (category == ConversationCategory.GROUPS && !senderName.isNullOrBlank()) {
            "$senderName: $body"
        } else {
            body
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_omnichat_notification)
            .setContentTitle(title)
            .setContentText(displayText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayText))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(
                when (category) {
                    ConversationCategory.PERSONAL -> NotificationCompat.PRIORITY_HIGH
                    ConversationCategory.GROUPS -> NotificationCompat.PRIORITY_DEFAULT
                    ConversationCategory.WORK -> NotificationCompat.PRIORITY_LOW
                }
            )
            .build()

        manager.notify(conversationId.hashCode(), notification)
    }

    fun clearConversationNotification(context: Context, conversationId: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.cancel(conversationId.hashCode())
    }

    /**
     * Plays a crisp synthesized WhatsApp-style pop/chime in foreground without requiring bundled media assets.
     */
    fun playInAppTone(tone: LumaInAppTone, ignoreRateLimit: Boolean = false) {
        if (tone == LumaInAppTone.OFF) return
        val now = SystemClock.elapsedRealtime()
        if (!ignoreRateLimit && now - lastTonePlayMs < MIN_TONE_INTERVAL_MS) return
        lastTonePlayMs = now

        toneScope.launch {
            runCatching {
                val samples = pcmCache.getOrPut(tone) { synthesizeToneSamples(tone) }
                val byteCount = samples.size * 2
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                try {
                    track.write(samples, 0, samples.size)
                    track.setVolume(0.35f)
                    track.play()
                    val durationMs = (samples.size * 1000L) / SAMPLE_RATE
                    Thread.sleep(durationMs + 40L)
                } finally {
                    runCatching { track.stop() }
                    track.release()
                }
            }
        }
    }

    private fun synthesizeToneSamples(tone: LumaInAppTone): ShortArray {
        val durationSec = when (tone) {
            LumaInAppTone.WHATSAPP_POP -> 0.145
            LumaInAppTone.SOFT_CHIME -> 0.19
            LumaInAppTone.CRYSTAL_DROP -> 0.115
            LumaInAppTone.OFF -> 0.01
        }
        val total = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(total)

        for (i in 0 until total) {
            val t = i.toDouble() / SAMPLE_RATE
            val wave = when (tone) {
                LumaInAppTone.WHATSAPP_POP -> {
                    // Warm two-step ascending bubble pop similar to WhatsApp's in-app incoming tone
                    val stepSwitch = 0.045
                    val env1 = exp(-t * 48.0) * (1.0 - exp(-t * 320.0))
                    val p1 = sin(2.0 * PI * 784.0 * t) * env1 * 0.72
                    val p2 = if (t >= stepSwitch) {
                        val lt = t - stepSwitch
                        val env2 = exp(-lt * 34.0) * (1.0 - exp(-lt * 360.0))
                        (sin(2.0 * PI * 1174.66 * lt) + 0.25 * sin(2.0 * PI * 2349.32 * lt)) * env2 * 0.85
                    } else 0.0
                    (p1 + p2).coerceIn(-1.0, 1.0)
                }
                LumaInAppTone.SOFT_CHIME -> {
                    val env = exp(-t * 22.0) * (1.0 - exp(-t * 280.0))
                    val f1 = sin(2.0 * PI * 659.25 * t) * 0.55
                    val f2 = sin(2.0 * PI * 987.77 * t) * 0.45
                    (f1 + f2) * env
                }
                LumaInAppTone.CRYSTAL_DROP -> {
                    val freq = 1046.5 + 420.0 * (1.0 - exp(-t * 45.0))
                    val env = exp(-t * 38.0) * (1.0 - exp(-t * 420.0))
                    sin(2.0 * PI * freq * t) * env
                }
                LumaInAppTone.OFF -> 0.0
            }
            out[i] = (wave * Short.MAX_VALUE * 0.75).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
