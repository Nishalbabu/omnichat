package com.omnichat.app.ui.chat

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.omnichat.app.ui.inbox.ConversationItem
import java.io.File

/**
 * Exports a synced Telegram conversation cleanly into a local Markdown file
 * shareable via FileProvider without cloud dependencies.
 */
object ChatExportHelper {

    fun buildMarkdownTranscript(
        conversation: ConversationItem,
        messages: List<ChatMessage>
    ): String {
        val sb = StringBuilder()
        sb.append("# ").append(conversation.contactName).append("\n")
        sb.append("Exported from Luma · ${messages.size} messages\n\n---\n\n")
        messages.forEach { msg ->
            val sender = when {
                msg.isOutgoing -> "You"
                !msg.senderName.isNullOrBlank() -> msg.senderName
                else -> conversation.contactName
            }
            val body = msg.text.ifBlank {
                msg.media?.let { "[${it.type.name}${it.fileName?.let { fn -> ": $fn" } ?: ""}]" } ?: "[Media]"
            }
            sb.append("- **").append(sender).append("** (`").append(msg.timestamp).append("`): ")
                .append(body.replace("\n", "  \n  ")).append("\n")
        }
        return sb.toString()
    }

    fun exportTranscriptShareIntent(
        context: Context,
        conversation: ConversationItem,
        messages: List<ChatMessage>
    ): Intent? = runCatching {
        val safeName = conversation.contactName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(36)
            .ifBlank { "chat" }
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "Luma_${safeName}_transcript.md")
        file.writeText(buildMarkdownTranscript(conversation, messages), Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        Intent(Intent.ACTION_SEND).apply {
            type = "text/markdown"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Chat transcript: ${conversation.contactName}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }.getOrNull()
}
