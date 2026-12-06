package com.omnichat.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.omnichat.app.MainActivity
import com.omnichat.app.R
import com.omnichat.app.data.preferences.LumaCustomization
import com.omnichat.app.data.preferences.LumaInAppTone
import com.omnichat.app.ui.inbox.ConversationCategory
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Modern iOS-styled MessagingStyle system notifications with circular contact avatars,
 * grouped conversation stacks, inline Direct Reply, Mark-as-Read actions, and soft in-app audio chimes.
 */
object LumaNotificationCenter {

    const val EXTRA_OPEN_CONVERSATION_ID = "luma_open_conversation_id"
    const val EXTRA_TD_CHAT_ID = "luma_td_chat_id"
    const val EXTRA_TD_MESSAGE_ID = "luma_td_message_id"
    const val EXTRA_TITLE = "luma_notification_title"
    const val EXTRA_CATEGORY = "luma_notification_category"
    const val KEY_TEXT_REPLY = "luma_inline_reply"
    const val ACTION_INLINE_REPLY = "com.omnichat.app.ACTION_INLINE_REPLY"
    const val ACTION_MARK_READ = "com.omnichat.app.ACTION_MARK_READ"
    const val ACTION_MUTE_CHAT = "com.omnichat.app.ACTION_MUTE_CHAT"
    const val ACTION_SNOOZE_1H = "com.omnichat.app.ACTION_SNOOZE_1H"

    private const val CHANNEL_PERSONAL = "luma_personal_chats"
    private const val CHANNEL_GROUPS = "luma_group_chats"
    private const val CHANNEL_CHANNELS = "luma_channels"
    private const val CHANNEL_TRANSFERS = "luma_file_transfers"
    private const val GROUP_KEY_MESSAGES = "luma_messages_group"
    private const val SUMMARY_NOTIFICATION_ID = 94001
    private const val MAX_STACKED_MESSAGES = 6

    private val toneExecutor = Executors.newSingleThreadExecutor()
    private val lastToneMs = AtomicLong(0L)
    private val conversationHistories = ConcurrentHashMap<String, ArrayList<NotificationCompat.MessagingStyle.Message>>()
    private val activeSummaryEntries = ConcurrentHashMap<String, Pair<String, String>>()

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_PERSONAL,
                    "Personal Chats",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Direct messages from people"
                    enableVibration(true)
                    enableLights(true)
                },
                NotificationChannel(
                    CHANNEL_GROUPS,
                    "Groups",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Group conversations"
                },
                NotificationChannel(
                    CHANNEL_CHANNELS,
                    "Channels",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Channel broadcasts"
                },
                NotificationChannel(
                    CHANNEL_TRANSFERS,
                    "Downloads & Exports",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "File download & export progress"
                    setShowBadge(false)
                }
            )
            channels.forEach { manager.createNotificationChannel(it) }
        }
    }

    fun isCategoryEnabled(
        category: ConversationCategory,
        customization: LumaCustomization
    ): Boolean = when (category) {
        ConversationCategory.PERSONAL -> customization.notifyPersonal
        ConversationCategory.GROUPS -> customization.notifyGroups
        ConversationCategory.WORK -> customization.notifyChannels
    }

    fun postIncomingMessageNotification(
        context: Context,
        conversationId: String,
        tdChatId: Long = 0L,
        tdMessageId: Long = 0L,
        title: String,
        senderName: String?,
        body: String,
        avatarPath: String? = null,
        category: ConversationCategory,
        customization: LumaCustomization,
        silent: Boolean = false,
        hidePreviewOnLockscreen: Boolean = !customization.notifyShowPreview
    ) {
        if (!isCategoryEnabled(category, customization)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ensureChannels(context)
        val senderLabel = senderName?.takeIf { it.isNotBlank() } ?: title
        val normalizedBody = body.ifBlank { "New message" }
        val accentInt = when (category) {
            ConversationCategory.PERSONAL -> (customization.accent.lightColor and 0xFFFFFFFFL).toInt()
            ConversationCategory.GROUPS -> 0xFF5856D6.toInt()
            ConversationCategory.WORK -> 0xFF34C759.toInt()
        }
        val avatarIcon = createCircularAvatarIcon(avatarPath, senderLabel, accentInt)
        val senderPerson = Person.Builder()
            .setName(senderLabel)
            .setKey("${conversationId}_$senderLabel")
            .apply { if (avatarIcon != null) setIcon(avatarIcon) }
            .build()

        val messageItem = NotificationCompat.MessagingStyle.Message(
            normalizedBody,
            System.currentTimeMillis(),
            senderPerson
        )

        val history = synchronized(conversationHistories) {
            val list = conversationHistories.getOrPut(conversationId) { ArrayList() }
            list.add(messageItem)
            while (list.size > MAX_STACKED_MESSAGES) {
                list.removeAt(0)
            }
            ArrayList(list)
        }
        activeSummaryEntries[conversationId] = title to normalizedBody

        renderMessagingNotification(
            context = context,
            conversationId = conversationId,
            tdChatId = tdChatId,
            tdMessageId = tdMessageId,
            title = title,
            history = history,
            category = category,
            accentInt = accentInt,
            onlyAlertOnce = silent,
            silent = silent,
            hidePreviewOnLockscreen = hidePreviewOnLockscreen,
            shortcutPerson = senderPerson,
            shortcutIcon = avatarIcon
        )
    }

    fun appendOutgoingReplyNotification(
        context: Context,
        conversationId: String,
        tdChatId: Long,
        tdMessageId: Long,
        title: String,
        replyText: String,
        category: ConversationCategory,
        customization: LumaCustomization
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val mePerson = Person.Builder().setName("You").setKey("luma_me").build()
        val replyItem = NotificationCompat.MessagingStyle.Message(
            replyText,
            System.currentTimeMillis(),
            mePerson
        )
        val history = synchronized(conversationHistories) {
            val list = conversationHistories.getOrPut(conversationId) { ArrayList() }
            list.add(replyItem)
            while (list.size > MAX_STACKED_MESSAGES) {
                list.removeAt(0)
            }
            ArrayList(list)
        }
        val accentInt = (customization.accent.lightColor and 0xFFFFFFFFL).toInt()
        renderMessagingNotification(
            context = context,
            conversationId = conversationId,
            tdChatId = tdChatId,
            tdMessageId = tdMessageId,
            title = title,
            history = history,
            category = category,
            accentInt = accentInt,
            onlyAlertOnce = true,
            silent = true,
            hidePreviewOnLockscreen = !customization.notifyShowPreview
        )
    }

    private fun renderMessagingNotification(
        context: Context,
        conversationId: String,
        tdChatId: Long,
        tdMessageId: Long,
        title: String,
        history: List<NotificationCompat.MessagingStyle.Message>,
        category: ConversationCategory,
        accentInt: Int,
        onlyAlertOnce: Boolean,
        silent: Boolean = false,
        hidePreviewOnLockscreen: Boolean = false,
        shortcutPerson: Person? = null,
        shortcutIcon: IconCompat? = null
    ) {
        val channelId = when (category) {
            ConversationCategory.PERSONAL -> CHANNEL_PERSONAL
            ConversationCategory.GROUPS -> CHANNEL_GROUPS
            ConversationCategory.WORK -> CHANNEL_CHANNELS
        }
        val requestCodeBase = conversationId.hashCode() and 0x0FFFFFFF

        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CONVERSATION_ID, conversationId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            requestCodeBase,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        pushConversationShortcut(
            context = context,
            conversationId = conversationId,
            title = title,
            person = shortcutPerson,
            icon = shortcutIcon
        )

        val mePerson = Person.Builder().setName("You").setKey("luma_me").build()
        val style = NotificationCompat.MessagingStyle(mePerson)
            .setConversationTitle(if (category != ConversationCategory.PERSONAL) title else null)
            .setGroupConversation(category == ConversationCategory.GROUPS)
        history.forEach { style.addMessage(it) }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_omnichat_notification)
            .setStyle(style)
            .setColor(accentInt)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setSilent(silent)
            .setShortcutId(conversationId)
            .setGroup(GROUP_KEY_MESSAGES)
            .setShowWhen(true)
            .setNumber(history.size)
            .setContentIntent(openPendingIntent)

        if (hidePreviewOnLockscreen) {
            val publicVersion = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_omnichat_notification)
                .setContentTitle("Luma")
                .setContentText("New message")
                .setColor(accentInt)
                .setNumber(history.size)
                .build()
            builder
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion)
        } else {
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        }

        // Direct Reply + Mark Read + Mute quick actions for interactive chats
        if (tdChatId != 0L && category != ConversationCategory.WORK) {
            val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
                .setLabel("Reply to $title")
                .build()
            val replyIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
                action = ACTION_INLINE_REPLY
                putExtra(EXTRA_OPEN_CONVERSATION_ID, conversationId)
                putExtra(EXTRA_TD_CHAT_ID, tdChatId)
                putExtra(EXTRA_TD_MESSAGE_ID, tdMessageId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_CATEGORY, category.name)
            }
            val replyMutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_MUTABLE
            } else {
                0
            }
            val replyPendingIntent = PendingIntent.getBroadcast(
                context,
                requestCodeBase + 1,
                replyIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or replyMutableFlag
            )
            val replyAction = NotificationCompat.Action.Builder(
                android.R.drawable.ic_menu_send,
                "Reply",
                replyPendingIntent
            )
                .addRemoteInput(remoteInput)
                .setAllowGeneratedReplies(true)
                .build()
            builder.addAction(replyAction)
        }

        if (tdChatId != 0L) {
            val markReadIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
                action = ACTION_MARK_READ
                putExtra(EXTRA_OPEN_CONVERSATION_ID, conversationId)
                putExtra(EXTRA_TD_CHAT_ID, tdChatId)
                putExtra(EXTRA_TD_MESSAGE_ID, tdMessageId)
            }
            val markReadPendingIntent = PendingIntent.getBroadcast(
                context,
                requestCodeBase + 2,
                markReadIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.checkbox_on_background,
                    "Mark read",
                    markReadPendingIntent
                ).build()
            )

            val snoozeIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
                action = ACTION_SNOOZE_1H
                putExtra(EXTRA_OPEN_CONVERSATION_ID, conversationId)
                putExtra(EXTRA_TD_CHAT_ID, tdChatId)
                putExtra(EXTRA_TITLE, title)
            }
            val snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                requestCodeBase + 4,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_menu_recent_history,
                    "Snooze 1h",
                    snoozePendingIntent
                ).build()
            )

            if (category == ConversationCategory.WORK) {
                val muteIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
                    action = ACTION_MUTE_CHAT
                    putExtra(EXTRA_OPEN_CONVERSATION_ID, conversationId)
                    putExtra(EXTRA_TD_CHAT_ID, tdChatId)
                    putExtra(EXTRA_TITLE, title)
                }
                val mutePendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCodeBase + 3,
                    muteIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(
                    NotificationCompat.Action.Builder(
                        android.R.drawable.ic_lock_silent_mode,
                        "Mute",
                        mutePendingIntent
                    ).build()
                )
            }
        }

        val notifId = conversationId.hashCode()
        runCatching {
            val manager = NotificationManagerCompat.from(context)
            manager.notify(notifId, builder.build())
            updateGroupSummaryNotification(
                context = context,
                channelId = channelId,
                accentInt = accentInt,
                hidePreviewOnLockscreen = hidePreviewOnLockscreen
            )
        }
    }

    private fun updateGroupSummaryNotification(
        context: Context,
        channelId: String,
        accentInt: Int,
        hidePreviewOnLockscreen: Boolean
    ) {
        val entries = activeSummaryEntries.entries.toList()
        val manager = NotificationManagerCompat.from(context)
        if (entries.size < 2) {
            runCatching { manager.cancel(SUMMARY_NOTIFICATION_ID) }
            return
        }
        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle("${entries.size} conversations")
            .setSummaryText("Luma")
        entries.take(6).forEach { (_, pair) ->
            val line = if (hidePreviewOnLockscreen) pair.first else "${pair.first}: ${pair.second}"
            inboxStyle.addLine(line)
        }

        val openHomeIntent = PendingIntent.getActivity(
            context,
            94002,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summaryBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_omnichat_notification)
            .setStyle(inboxStyle)
            .setContentTitle("${entries.size} new chats")
            .setColor(accentInt)
            .setGroup(GROUP_KEY_MESSAGES)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .setSilent(true)
            .setContentIntent(openHomeIntent)

        if (hidePreviewOnLockscreen) {
            summaryBuilder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        }
        runCatching {
            manager.notify(SUMMARY_NOTIFICATION_ID, summaryBuilder.build())
        }
    }

    private fun pushConversationShortcut(
        context: Context,
        conversationId: String,
        title: String,
        person: Person?,
        icon: IconCompat?
    ) {
        runCatching {
            val shortcutIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra(EXTRA_OPEN_CONVERSATION_ID, conversationId)
            }
            val builder = ShortcutInfoCompat.Builder(context, conversationId)
                .setShortLabel(title.ifBlank { "Chat" })
                .setLongLived(true)
                .setCategories(setOf("android.shortcut.conversation"))
                .setIntent(shortcutIntent)
            if (person != null) builder.setPerson(person)
            if (icon != null) builder.setIcon(icon)
            ShortcutManagerCompat.pushDynamicShortcut(context, builder.build())
        }
    }

    fun clearConversationNotification(context: Context, conversationId: String) {
        synchronized(conversationHistories) {
            conversationHistories.remove(conversationId)
        }
        activeSummaryEntries.remove(conversationId)
        runCatching {
            val manager = NotificationManagerCompat.from(context)
            manager.cancel(conversationId.hashCode())
            if (activeSummaryEntries.size < 2) {
                manager.cancel(SUMMARY_NOTIFICATION_ID)
            }
        }
    }

    fun updateTransferProgressNotification(
        context: Context,
        fileId: Int,
        fileName: String,
        progressPercent: Int,
        completed: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannels(context)
        val notifId = 950000 + (fileId and 0x0FFFF)
        val label = fileName.ifBlank { "Telegram Media" }
        val builder = NotificationCompat.Builder(context, CHANNEL_TRANSFERS)
            .setSmallIcon(R.drawable.ic_omnichat_notification)
            .setContentTitle(if (completed) "Saved: $label" else "Downloading $label")
            .setContentText(if (completed) "Saved to Downloads/Telegram" else "$progressPercent%")
            .setSilent(true)
            .setAutoCancel(completed)
            .setOngoing(!completed)
        if (!completed) {
            builder.setProgress(100, progressPercent.coerceIn(0, 100), progressPercent <= 0)
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }

    private fun createCircularAvatarIcon(
        avatarPath: String?,
        displayLabel: String,
        fallbackColorInt: Int
    ): IconCompat? {
        val sizePx = 144
        val sourceBitmap = if (!avatarPath.isNullOrBlank() && File(avatarPath).exists()) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(avatarPath, bounds)
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                val sampleSize = (maxDim / sizePx).coerceAtLeast(1)
                BitmapFactory.decodeFile(
                    avatarPath,
                    BitmapFactory.Options().apply { inSampleSize = sampleSize }
                )
            }.getOrNull()
        } else {
            null
        }

        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = sizePx / 2f

        if (sourceBitmap != null) {
            canvas.drawCircle(radius, radius, radius, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            val minSide = minOf(sourceBitmap.width, sourceBitmap.height)
            val left = (sourceBitmap.width - minSide) / 2
            val top = (sourceBitmap.height - minSide) / 2
            val srcRect = Rect(left, top, left + minSide, top + minSide)
            val dstRect = Rect(0, 0, sizePx, sizePx)
            canvas.drawBitmap(sourceBitmap, srcRect, dstRect, paint)
            sourceBitmap.recycle()
        } else {
            paint.color = fallbackColorInt
            canvas.drawCircle(radius, radius, radius, paint)
            val initials = displayLabel.trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifEmpty { "L" }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = sizePx * 0.40f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            val textY = radius - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(initials, radius, textY, textPaint)
        }
        return IconCompat.createWithBitmap(out)
    }

    /**
     * Plays a crisp, low-latency synthesized incoming pop chime when messages arrive in-app.
     */
    fun playInAppTone(tone: LumaInAppTone, ignoreRateLimit: Boolean = false) {
        if (tone == LumaInAppTone.OFF) return
        val now = System.currentTimeMillis()
        val prev = lastToneMs.get()
        if (!ignoreRateLimit && now - prev < 550L) return
        lastToneMs.set(now)

        toneExecutor.execute {
            runCatching {
                val sampleRate = 24000
                val notes: List<Triple<Double, Double, Double>> = when (tone) {
                    LumaInAppTone.WHATSAPP_POP -> listOf(
                        Triple(740.0, 0.0, 0.055),
                        Triple(1110.0, 0.042, 0.095)
                    )
                    LumaInAppTone.SOFT_CHIME -> listOf(
                        Triple(587.33, 0.0, 0.085),
                        Triple(880.0, 0.060, 0.12)
                    )
                    LumaInAppTone.CRYSTAL_DROP -> listOf(
                        Triple(987.77, 0.0, 0.075),
                        Triple(1318.5, 0.048, 0.115)
                    )
                    LumaInAppTone.OFF -> emptyList()
                }
                if (notes.isEmpty()) return@runCatching
                val totalSecs = 0.18
                val numSamples = (sampleRate * totalSecs).toInt()
                val pcm = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    var sum = 0.0
                    for ((freq, start, dur) in notes) {
                        val localT = t - start
                        if (localT in 0.0..dur) {
                            val env = exp(-localT * 26.0) * (1.0 - exp(-localT * 190.0))
                            sum += sin(2.0 * PI * freq * localT) * env * 0.42
                        }
                    }
                    pcm[i] = (sum.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(210L)
                track.stop()
                track.release()
            }
        }
    }
}
