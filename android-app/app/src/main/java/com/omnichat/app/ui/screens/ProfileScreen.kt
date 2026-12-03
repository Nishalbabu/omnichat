package com.omnichat.app.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.integration.telegram.MyTelegramProfile
import com.omnichat.app.integration.telegram.TelegramAuthStep
import com.omnichat.app.integration.telegram.TelegramUiState
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.theme.springClickable
import java.text.DateFormatSymbols
import java.util.Calendar

/**
 * Dedicated iOS 18 Profile Studio screen allowing live editing of Telegram DP, Name, Bio,
 * Date of Birth, Username, shareable t.me handle, and workspace shortcuts.
 */
@Composable
fun ProfileScreen(
    telegramState: TelegramUiState,
    myProfile: MyTelegramProfile?,
    syncedChatCount: Int,
    savedDownloadsCount: Int,
    savedMessagesCount: Int,
    separateGroupsChannelsTab: Boolean,
    profileBusy: Boolean,
    profileFeedback: String?,
    onRefreshProfile: () -> Unit,
    onUpdatePhoto: (Uri) -> Unit,
    onUpdateName: (String, String) -> Unit,
    onUpdateBio: (String) -> Unit,
    onUpdateUsername: (String) -> Unit,
    onUpdateBirthdate: (Int?, Int?, Int?) -> Unit,
    onToggleMergeGroups: (Boolean) -> Unit,
    onOpenSavedMessages: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenTelegramAuth: () -> Unit,
    onDismissFeedback: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isReady = telegramState.authStep is TelegramAuthStep.Ready
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdatePhoto(uri)
        }
    }

    var editingName by remember { mutableStateOf(false) }
    var editingBio by remember { mutableStateOf(false) }
    var editingUsername by remember { mutableStateOf(false) }
    var localCopiedBanner by remember { mutableStateOf(false) }

    val displayName = myProfile?.fullName
        ?: (telegramState.authStep as? TelegramAuthStep.Ready)?.accountLabel
        ?: "Connect Telegram"
    val phoneDisplay = myProfile?.phoneNumber?.takeIf { it.isNotBlank() }
        ?: (telegramState.authStep as? TelegramAuthStep.Ready)?.phoneNumber?.takeIf { it.isNotBlank() }
        ?: "Not signed in"
    val usernameDisplay = myProfile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "Not set"
    val bioDisplay = myProfile?.bio?.takeIf { it.isNotBlank() } ?: "Add a short bio about yourself"
    val dobDisplay = remember(myProfile?.birthDay, myProfile?.birthMonth, myProfile?.birthYear) {
        val d = myProfile?.birthDay
        val m = myProfile?.birthMonth
        val y = myProfile?.birthYear
        if (d != null && m != null && m in 1..12) {
            val monthName = DateFormatSymbols().shortMonths.getOrNull(m - 1) ?: m.toString()
            if (y != null && y > 0) "$d $monthName $y" else "$d $monthName"
        } else {
            "Not set"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = navBottom + 104.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Profile",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                    color = cs.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (profileBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = cs.primary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surface,
                        border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier.springClickable { onRefreshProfile() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh profile",
                                tint = cs.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = telegramState.connectionLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            AnimatedVisibility(visible = !profileFeedback.isNullOrBlank() || localCopiedBanner) {
                val msg = if (localCopiedBanner) "Profile link copied to clipboard" else profileFeedback.orEmpty()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable {
                            localCopiedBanner = false
                            onDismissFeedback()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = cs.primary.copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, cs.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = msg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Dismiss",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary
                        )
                    }
                }
            }
        }

        // Hero Avatar & Identity Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                color = cs.surface,
                border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val avatarPath = myProfile?.bigPhotoLocalPath ?: myProfile?.smallPhotoLocalPath
                    val avatarBitmap = rememberTelegramBitmap(avatarPath, 320)
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .springClickable {
                                if (isReady) {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                } else {
                                    onOpenTelegramAuth()
                                }
                            },
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(cs.primary, Color(0xFF5E5CE6))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap,
                                    contentDescription = displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                val initials = displayName
                                    .split(Regex("\\s+"))
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercaseChar().toString() }
                                    .ifEmpty { "L" }
                                Text(
                                    text = initials,
                                    color = Color.White,
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.background,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                            shadowElevation = 4.dp
                        ) {
                            Text(
                                text = "Edit DP",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = displayName,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (myProfile?.isPremium == true) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFAF52DE).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "★ PRO",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFAF52DE),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = listOfNotNull(
                            phoneDisplay,
                            myProfile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                        ).joinToString("  •  "),
                        fontSize = 13.5.sp,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (!myProfile?.bio.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = myProfile?.bio.orEmpty(),
                            fontSize = 13.5.sp,
                            color = cs.onSurface.copy(alpha = 0.86f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileStatTile(
                            label = "Chats",
                            value = syncedChatCount.toString(),
                            onClick = {},
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatTile(
                            label = "Downloads",
                            value = savedDownloadsCount.toString(),
                            onClick = onOpenDownloads,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatTile(
                            label = "Saved",
                            value = savedMessagesCount.toString(),
                            onClick = onOpenSavedMessages,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(10.dp))
            ProfileGroupCard(header = "TELEGRAM PROFILE") {
                ProfileDetailRow(
                    icon = Icons.Default.AccountCircle,
                    iconBg = Color(0xFF007AFF),
                    title = "Profile Photo (DP)",
                    subtitle = "Choose a high-res photo from gallery",
                    onClick = {
                        if (isReady) {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } else {
                            onOpenTelegramAuth()
                        }
                    }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileDetailRow(
                    icon = Icons.Default.Person,
                    iconBg = Color(0xFF5856D6),
                    title = "Display Name",
                    subtitle = displayName,
                    onClick = { if (isReady) editingName = true else onOpenTelegramAuth() }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileDetailRow(
                    icon = Icons.Default.Info,
                    iconBg = Color(0xFF34C759),
                    title = "Bio",
                    subtitle = bioDisplay,
                    onClick = { if (isReady) editingBio = true else onOpenTelegramAuth() }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileDetailRow(
                    icon = Icons.Default.DateRange,
                    iconBg = Color(0xFFFF2D55),
                    title = "Date of Birth",
                    subtitle = dobDisplay,
                    onClick = {
                        if (!isReady) {
                            onOpenTelegramAuth()
                        } else {
                            val cal = Calendar.getInstance()
                            val initYear = myProfile?.birthYear ?: (cal.get(Calendar.YEAR) - 22)
                            val initMonth = (myProfile?.birthMonth ?: (cal.get(Calendar.MONTH) + 1)) - 1
                            val initDay = myProfile?.birthDay ?: cal.get(Calendar.DAY_OF_MONTH)
                            DatePickerDialog(
                                context,
                                { _, year, month0, day ->
                                    onUpdateBirthdate(day, month0 + 1, year)
                                },
                                initYear,
                                initMonth,
                                initDay
                            ).show()
                        }
                    },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (myProfile?.birthDay != null && isReady) {
                                TextButton(onClick = { onUpdateBirthdate(null, null, null) }) {
                                    Text("Clear", fontSize = 12.sp, color = Color(0xFFFF3B30))
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileDetailRow(
                    icon = Icons.Default.Share,
                    iconBg = Color(0xFFFF9500),
                    title = "Username",
                    subtitle = usernameDisplay,
                    onClick = { if (isReady) editingUsername = true else onOpenTelegramAuth() }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(14.dp))
            ProfileGroupCard(header = "EXTRA FEATURES & WORKSPACE") {
                if (!myProfile?.username.isNullOrBlank()) {
                    ProfileDetailRow(
                        icon = Icons.Default.Share,
                        iconBg = Color(0xFF0A84FF),
                        title = "Share Profile Link",
                        subtitle = "https://t.me/${myProfile?.username}",
                        onClick = {
                            val link = "https://t.me/${myProfile?.username}"
                            clipboard.setText(AnnotatedString(link))
                            localCopiedBanner = true
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, link)
                            }
                            runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Telegram Profile")) }
                        }
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                }
                ProfileDetailRow(
                    icon = Icons.Default.Star,
                    iconBg = Color(0xFFFFCC00),
                    title = "Saved Messages",
                    subtitle = "$savedMessagesCount bookmarked items",
                    onClick = onOpenSavedMessages
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileToggleRow(
                    icon = Icons.Default.Settings,
                    iconBg = Color(0xFF30B0C7),
                    title = "Merge Chats & Groups",
                    subtitle = "Show Direct, Groups & Channels in one Chats tab",
                    checked = !separateGroupsChannelsTab,
                    onCheckedChange = { merge -> onToggleMergeGroups(!merge) }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileDetailRow(
                    icon = Icons.Default.Settings,
                    iconBg = Color(0xFF8E8E93),
                    title = "Appearance & Customization",
                    subtitle = "Wallpaper, accent tint, bubble style & notifications",
                    onClick = onOpenCustomize
                )
            }
        }

        if (myProfile != null) {
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Telegram User ID: ${myProfile.userId}  •  Synced directly via TDLib",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )
            }
        }
    }

    if (editingName) {
        var first by remember(myProfile) { mutableStateOf(myProfile?.firstName.orEmpty()) }
        var last by remember(myProfile) { mutableStateOf(myProfile?.lastName.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingName = false },
            containerColor = cs.surface,
            title = { Text("Edit Name", color = cs.onSurface, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = first,
                        onValueChange = { first = it },
                        label = { Text("First Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = last,
                        onValueChange = { last = it },
                        label = { Text("Last Name (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateName(first, last)
                        editingName = false
                    },
                    enabled = first.isNotBlank()
                ) {
                    Text("Save", color = cs.primary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingName = false }) {
                    Text("Cancel", color = cs.onSurfaceVariant)
                }
            }
        )
    }

    if (editingBio) {
        var bioText by remember(myProfile) { mutableStateOf(myProfile?.bio.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingBio = false },
            containerColor = cs.surface,
            title = { Text("Edit Bio", color = cs.onSurface, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = bioText,
                        onValueChange = { if (it.length <= 70) bioText = it },
                        label = { Text("Bio") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "${bioText.length}/70 characters",
                        fontSize = 11.5.sp,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateBio(bioText)
                        editingBio = false
                    }
                ) {
                    Text("Save", color = cs.primary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBio = false }) {
                    Text("Cancel", color = cs.onSurfaceVariant)
                }
            }
        )
    }

    if (editingUsername) {
        var uname by remember(myProfile) { mutableStateOf(myProfile?.username.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingUsername = false },
            containerColor = cs.surface,
            title = { Text("Edit Username", color = cs.onSurface, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = uname,
                        onValueChange = { uname = it.removePrefix("@").replace(" ", "") },
                        label = { Text("Username") },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Minimum 5 characters (a-z, 0-9, underscores). Leave blank to remove.",
                        fontSize = 11.5.sp,
                        color = cs.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateUsername(uname)
                        editingUsername = false
                    }
                ) {
                    Text("Save", color = cs.primary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingUsername = false }) {
                    Text("Cancel", color = cs.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun ProfileGroupCard(
    header: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = header,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(start = 10.dp, bottom = 6.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = cs.surface,
            border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.6f))
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun ProfileDetailRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = cs.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ProfileToggleRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = cs.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = cs.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun ProfileStatTile(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.springClickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = cs.background,
        border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = cs.onSurfaceVariant
            )
        }
    }
}
