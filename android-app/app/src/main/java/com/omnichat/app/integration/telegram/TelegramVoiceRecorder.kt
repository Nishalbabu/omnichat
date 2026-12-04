package com.omnichat.app.integration.telegram

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Lightweight audio recorder saving compressed M4A voice notes ready for TDLib [org.drinkless.tdlib.TdApi.InputMessageVoiceNote].
 */
class TelegramVoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L

    fun start(): Result<File> = runCatching {
        stopAndDiscard()
        val dir = File(context.applicationContext.cacheDir, "luma_voice_notes").apply { mkdirs() }
        val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context.applicationContext)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(96_000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        currentFile = file
        startTimeMs = System.currentTimeMillis()
        file
    }

    fun stopAndFinish(): Pair<File, Int>? {
        val mr = recorder ?: return null
        val file = currentFile
        val elapsedSecs = (((System.currentTimeMillis() - startTimeMs) + 499L) / 1000L).toInt().coerceAtLeast(1)
        recorder = null
        currentFile = null
        return runCatching {
            mr.stop()
            mr.release()
            if (file != null && file.exists() && file.length() > 256L) {
                file to elapsedSecs
            } else {
                file?.delete()
                null
            }
        }.getOrElse {
            runCatching { mr.release() }
            file?.delete()
            null
        }
    }

    fun stopAndDiscard() {
        val mr = recorder
        val file = currentFile
        recorder = null
        currentFile = null
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.release() }
        }
        file?.delete()
    }
}
