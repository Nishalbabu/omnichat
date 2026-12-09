package com.omnichat.app.ui.chat

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnichat.app.ui.theme.springClickable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class PhotoCropPreset(val label: String) {
    ORIGINAL("Original"),
    SQUARE("1:1 Square"),
    FOUR_THREE("4:3")
}

/**
 * Lightweight pre-send photo editor supporting rotation, aspect crop, formatted caption,
 * and View-Once (10s self-destruct) timer before TDLib upload.
 */
@Composable
fun PhotoEditorDialog(
    imageUri: Uri,
    onDismiss: () -> Unit,
    onSendEdited: (localFilePath: String, caption: String, selfDestructSecs: Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var baseBitmap by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var rotationDeg by rememberSaveable(imageUri) { mutableIntStateOf(0) }
    var cropPresetName by rememberSaveable(imageUri) { mutableStateOf(PhotoCropPreset.ORIGINAL.name) }
    val cropPreset = PhotoCropPreset.entries.firstOrNull { it.name == cropPresetName } ?: PhotoCropPreset.ORIGINAL
    var caption by rememberSaveable(imageUri) { mutableStateOf("") }
    var viewOnce by rememberSaveable(imageUri) { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(imageUri) {
        baseBitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(imageUri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }.getOrNull()
        }
    }

    val previewBitmap = remember(baseBitmap, rotationDeg, cropPreset) {
        val src = baseBitmap ?: return@remember null
        transformBitmap(src, rotationDeg, cropPreset)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val compactHeight = maxHeight < 480.dp
                val columnModifier = if (compactHeight) {
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                }
                Column(modifier = columnModifier) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit Photo",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(CircleShape)
                                .springClickable { rotationDeg = (rotationDeg + 90) % 360 }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Rotate 90 degrees",
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(text = "Rotate", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .springClickable(onClick = onDismiss)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = if (compactHeight) {
                        Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black)
                    } else {
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black)
                    },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Photo preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("Loading image...", color = Color.White.copy(alpha = 0.7f))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhotoCropPreset.entries.forEach { preset ->
                        val active = cropPreset == preset
                        Surface(
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(CircleShape)
                                .springClickable { cropPresetName = preset.name }
                        ) {
                            Text(
                                text = preset.label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("View Once (10s Self-Destruct)", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Deletes automatically after viewing", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = viewOnce, onCheckedChange = { viewOnce = it })
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    placeholder = { Text("Add a caption...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        if (isExporting) return@Button
                        isExporting = true
                        scope.launch {
                            val outPath = withContext(Dispatchers.IO) {
                                val full = runCatching {
                                    context.contentResolver.openInputStream(imageUri)?.use { stream ->
                                        BitmapFactory.decodeStream(stream)
                                    }
                                }.getOrNull() ?: previewBitmap ?: return@withContext null
                                val finalBmp = transformBitmap(full, rotationDeg, cropPreset)
                                val uploadDir = File(context.filesDir, "td_uploads").apply { mkdirs() }
                                val outFile = File(uploadDir, "edited_${System.currentTimeMillis()}.jpg")
                                outFile.outputStream().use { os ->
                                    finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, os)
                                }
                                outFile.absolutePath
                            }
                            isExporting = false
                            if (outPath != null) {
                                onSendEdited(outPath, caption.trim(), if (viewOnce) 10 else 0)
                            }
                        }
                    },
                    enabled = !isExporting && previewBitmap != null,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isExporting) "Preparing..." else "Send Photo")
                }
            }
            }
        }
    }
}

private fun transformBitmap(src: Bitmap, rotationDeg: Int, preset: PhotoCropPreset): Bitmap {
    val rotated = if (rotationDeg % 360 != 0) {
        val m = Matrix().apply { postRotate(rotationDeg.toFloat()) }
        Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    } else {
        src
    }
    return when (preset) {
        PhotoCropPreset.ORIGINAL -> rotated
        PhotoCropPreset.SQUARE -> {
            val side = minOf(rotated.width, rotated.height).coerceAtLeast(1)
            val x = ((rotated.width - side) / 2).coerceAtLeast(0)
            val y = ((rotated.height - side) / 2).coerceAtLeast(0)
            Bitmap.createBitmap(rotated, x, y, side, side)
        }
        PhotoCropPreset.FOUR_THREE -> {
            val targetW: Int
            val targetH: Int
            if (rotated.width * 3 > rotated.height * 4) {
                targetH = rotated.height
                targetW = ((targetH * 4) / 3).coerceAtMost(rotated.width)
            } else {
                targetW = rotated.width
                targetH = ((targetW * 3) / 4).coerceAtMost(rotated.height)
            }
            val x = ((rotated.width - targetW) / 2).coerceAtLeast(0)
            val y = ((rotated.height - targetH) / 2).coerceAtLeast(0)
            Bitmap.createBitmap(rotated, x, y, targetW.coerceAtLeast(1), targetH.coerceAtLeast(1))
        }
    }
}
