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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.window.Dialog
import com.omnichat.app.integration.telegram.MyTelegramProfile
import com.omnichat.app.integration.telegram.TelegramAuthStep
import com.omnichat.app.integration.telegram.TelegramUiState
import com.omnichat.app.integration.telegram.rememberTelegramBitmap
import com.omnichat.app.ui.theme.Ios18CollapsingHeader
import com.omnichat.app.ui.theme.LumaTheme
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
    profileBusy: Boolean,
    profileFeedback: String?,
    onRefreshProfile: () -> Unit,
    onUpdatePhoto: (Uri) -> Unit,
    onUpdateName: (String, String) -> Unit,
    onUpdateBio: (String) -> Unit,
    onUpdateUsername: (String) -> Unit,
    onUpdateBirthdate: (Int?, Int?, Int?) -> Unit,
    onOpenSavedMessages: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenTelegramAuth: () -> Unit,
    onDismissFeedback: () -> Unit,
    onOpenChats: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val tokens = LumaTheme.tokens
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isReady = telegramState.authStep is TelegramAuthStep.Ready
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listState = rememberLazyListState()
    val isCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 32
        }
    }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        val statusAction: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (profileBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = cs.primary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(0.5.dp, tokens.cardBorder),
                    modifier = Modifier.springClickable { onRefreshProfile() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh profile",
                            tint = cs.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = telegramState.connectionLabel,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (onBackClick != null) {
            IosPushTopBar(
                title = "Profile",
                subtitle = telegramState.connectionLabel,
                backLabel = "Settings",
                onBackClick = onBackClick
            )
        } else {
            Ios18CollapsingHeader(
                title = "Profile",
                isCollapsed = isCollapsed,
                trailingContent = statusAction
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background),
            contentPadding = PaddingValues(top = 6.dp, bottom = navBottom + 104.dp)
        ) {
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
                                .clip(tokens.avatarShape)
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
                            onClick = { onOpenChats?.invoke() },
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
            ProfileGroupCard(header = "IDENTITY") {
                val tokens = LumaTheme.tokens
                ProfileDetailRow(
                    icon = Icons.Default.AccountCircle,
                    iconBg = cs.primary,
                    title = "Profile Photo",
                    subtitle = "Update high-res photo from gallery",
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
                    iconBg = cs.secondary,
                    title = "Display Name",
                    subtitle = displayName,
                    onClick = { if (isReady) editingName = true else onOpenTelegramAuth() }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileDetailRow(
                    icon = Icons.Default.Share,
                    iconBg = tokens.statusWarning,
                    title = "Username",
                    subtitle = usernameDisplay,
                    onClick = { if (isReady) editingUsername = true else onOpenTelegramAuth() }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileDetailRow(
                    icon = Icons.Default.Info,
                    iconBg = tokens.statusSuccess,
                    title = "Bio",
                    subtitle = bioDisplay,
                    onClick = { if (isReady) editingBio = true else onOpenTelegramAuth() }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileDetailRow(
                    icon = Icons.Default.DateRange,
                    iconBg = tokens.statusDestructive,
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
                                    Text("Clear", fontSize = 12.sp, color = tokens.statusDestructive)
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
            }
        }

        item {
            Spacer(modifier = Modifier.height(14.dp))
            ProfileGroupCard(header = "ACCOUNT & SHARE") {
                ProfileDetailRow(
                    icon = Icons.Default.Share,
                    iconBg = cs.primary,
                    title = "Share Profile Link",
                    subtitle = myProfile?.username?.takeIf { it.isNotBlank() }?.let { "https://t.me/$it" }
                        ?: "Set a username to share your t.me link",
                    onClick = {
                        val uname = myProfile?.username?.takeIf { it.isNotBlank() }
                        if (uname == null) {
                            if (isReady) editingUsername = true else onOpenTelegramAuth()
                        } else {
                            val link = "https://t.me/$uname"
                            clipboard.setText(AnnotatedString(link))
                            localCopiedBanner = true
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, link)
                            }
                            runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Telegram Profile")) }
                        }
                    }
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileDetailRow(
                    icon = Icons.Default.Star,
                    iconBg = Color(0xFFFFCC00),
                    title = "Saved Messages",
                    subtitle = "$savedMessagesCount bookmarked items",
                    onClick = onOpenSavedMessages
                )
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(start = 58.dp))
                ProfileDetailRow(
                    icon = Icons.Default.Settings,
                    iconBg = Color(0xFF32ADE6),
                    title = "Telegram Session & Sign Out",
                    subtitle = "${telegramState.connectionLabel} • Manage account & API keys",
                    onClick = onOpenTelegramAuth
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
        Dialog(onDismissRequest = { editingName = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = tokens.dialogBg,
                border = BorderStroke(0.6.dp, tokens.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Edit Name", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editingName = false }) {
                            Text("Cancel", color = cs.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        TextButton(
                            onClick = {
                                onUpdateName(first, last)
                                editingName = false
                            },
                            enabled = first.isNotBlank()
                        ) {
                            Text("Save", color = cs.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (editingBio) {
        var bioText by remember(myProfile) { mutableStateOf(myProfile?.bio.orEmpty()) }
        Dialog(onDismissRequest = { editingBio = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = tokens.dialogBg,
                border = BorderStroke(0.6.dp, tokens.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Edit Bio", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editingBio = false }) {
                            Text("Cancel", color = cs.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        TextButton(
                            onClick = {
                                onUpdateBio(bioText)
                                editingBio = false
                            }
                        ) {
                            Text("Save", color = cs.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (editingUsername) {
        var uname by remember(myProfile) { mutableStateOf(myProfile?.username.orEmpty()) }
        Dialog(onDismissRequest = { editingUsername = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = tokens.dialogBg,
                border = BorderStroke(0.6.dp, tokens.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Edit Username", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { editingUsername = false }) {
                            Text("Cancel", color = cs.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        TextButton(
                            onClick = {
                                onUpdateUsername(uname)
                                editingUsername = false
                            }
                        ) {
                            Text("Save", color = cs.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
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
