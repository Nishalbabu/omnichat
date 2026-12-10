package com.omnichat.app.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnichat.app.integration.telegram.GifChoiceItem
import com.omnichat.app.integration.telegram.StickerPackItem
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.theme.springClickable

private val CURATED_EMOJIS = listOf(
    "😀", "😂", "🥹", "😍", "🤩", "😎", "🥳", "🤔",
    "🙏", "🔥", "❤️", "💯", "✨", "🎉", "👏", "🙌",
    "🤝", "👍", "👎", "👀", "🚀", "⚡", "💡", "📌",
    "☕", "🍕", "🎵", "🎮", "💼", "📅", "✅", "❗",
    "😅", "🫠", "🫶", "💬", "🫡", "🤗", "🌟", "☕"
)

/**
 * Tabbed Emoji, Telegram Sticker Pack, and Saved GIF selector sheet.
 */
@Composable
fun EmojiStickerGifDialog(
    stickerPacks: List<StickerPackItem>,
    savedGifs: List<GifChoiceItem>,
    onLoadMedia: () -> Unit,
    onInsertEmoji: (String) -> Unit,
    onSendSticker: (fileId: Int, emoji: String) -> Unit,
    onSendGif: (fileId: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        onLoadMedia()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 28.dp)
                .heightIn(min = 320.dp, max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Emoji", "Stickers", "GIFs").forEachIndexed { idx, label ->
                            val selected = activeTab == idx
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .springClickable { activeTab = idx }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .springClickable(onClick = onDismiss)
                    ) {
                        Text(
                            text = "Done",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (activeTab) {
                    0 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(6),
                            contentPadding = PaddingValues(4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(CURATED_EMOJIS) { emoji ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .springClickable {
                                            onInsertEmoji(emoji)
                                        }
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = emoji, fontSize = 26.sp)
                                }
                            }
                        }
                    }
                    1 -> {
                        val allStickers = remember(stickerPacks) {
                            stickerPacks.flatMap { it.stickers }
                        }
                        if (allStickers.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "No installed Telegram sticker packs loaded yet.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.5.sp
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                contentPadding = PaddingValues(4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(allStickers, key = { "${it.fileId}_${it.emoji}" }) { sticker ->
                                    val bmp = rememberTelegramBitmap(sticker.localPath, maxDimPx = 180)
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                            .springClickable {
                                                onSendSticker(sticker.fileId, sticker.emoji)
                                                onDismiss()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = sticker.emoji,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(62.dp)
                                            )
                                        } else {
                                            Text(text = sticker.emoji.ifBlank { "✨" }, fontSize = 28.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (savedGifs.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "No saved Telegram GIFs found yet.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.5.sp
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(savedGifs, key = { it.fileId }) { gif ->
                                    val bmp = rememberTelegramBitmap(gif.previewPath, maxDimPx = 220)
                                    Box(
                                        modifier = Modifier
                                            .height(86.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                            .springClickable {
                                                onSendGif(gif.fileId)
                                                onDismiss()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = "GIF",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(86.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.Black.copy(alpha = 0.55f),
                                            modifier = Modifier.align(Alignment.BottomStart).padding(5.dp)
                                        ) {
                                            Text(
                                                text = "GIF",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
