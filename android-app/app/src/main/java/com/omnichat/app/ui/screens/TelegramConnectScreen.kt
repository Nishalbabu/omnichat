package com.omnichat.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnichat.app.integration.telegram.TelegramAuthStep
import com.omnichat.app.integration.telegram.TelegramUiState
import com.omnichat.app.ui.theme.LumaBrandMark
import com.omnichat.app.ui.theme.springClickable

/**
 * Pure iOS 18 Luma onboarding & Telegram TDLib session screen with animated step transitions
 * and Luma dark-mode tinted logo emblem.
 */
@Composable
fun TelegramConnectScreen(
    telegramState: TelegramUiState,
    isOnboarding: Boolean = false,
    onSaveCredentials: (apiId: String, apiHash: String) -> Unit,
    onSubmitPhone: (String) -> Unit,
    onSubmitCode: (String) -> Unit,
    onSubmitPassword: (String) -> Unit,
    onSyncChats: () -> Unit,
    onLogout: (clearCredentials: Boolean) -> Unit,
    onBackClick: () -> Unit
) {
    var apiIdInput by rememberSaveable {
        mutableStateOf(if (telegramState.savedApiId > 0) telegramState.savedApiId.toString() else "")
    }
    var apiHashInput by rememberSaveable { mutableStateOf("") }
    var phoneInput by rememberSaveable { mutableStateOf("") }
    var codeInput by rememberSaveable { mutableStateOf("") }
    var passwordInput by rememberSaveable { mutableStateOf("") }

    val currentStepIndex = when (telegramState.authStep) {
        TelegramAuthStep.CredentialsMissing -> 0
        TelegramAuthStep.Initializing -> 0
        TelegramAuthStep.WaitPhoneNumber -> 1
        TelegramAuthStep.WaitCode -> 2
        is TelegramAuthStep.WaitPassword -> 3
        is TelegramAuthStep.Ready -> 4
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val headerBg = if (isDark) Color(0xEB121214) else Color(0xF5F9F9FB)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (!isOnboarding) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = headerBg,
                    tonalElevation = 0.dp
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .clip(CircleShape)
                                    .springClickable(pressedScale = 0.92f, onClick = onBackClick)
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Back",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = "Settings",
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Telegram Session",
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (isOnboarding) Modifier.statusBarsPadding() else Modifier)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LumaBrandMark(size = 76.dp)

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = when (val s = telegramState.authStep) {
                            is TelegramAuthStep.Ready -> s.accountLabel
                            else -> "Luma"
                        },
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Text(
                        text = if (telegramState.authStep is TelegramAuthStep.Ready) {
                            telegramState.connectionLabel
                        } else {
                            "Fast, fluid Telegram messaging"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (telegramState.authStep !is TelegramAuthStep.Ready) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(4) { step ->
                                val active = step <= currentStepIndex
                                val barColor by animateColorAsState(
                                    targetValue = if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    label = "stepPillColor"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = if (step == currentStepIndex) 28.dp else 18.dp, height = 4.dp)
                                        .clip(CircleShape)
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(visible = telegramState.errorMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = telegramState.errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    AnimatedContent(
                        targetState = telegramState.authStep,
                        transitionSpec = {
                            (slideInHorizontally { it / 4 } + fadeIn())
                                .togetherWith(slideOutHorizontally { -it / 4 } + fadeOut())
                        },
                        label = "authStepTransition"
                    ) { step ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (step) {
                                TelegramAuthStep.CredentialsMissing -> {
                                    Text(
                                        text = "Telegram API Keys",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Enter your personal api_id and api_hash from my.telegram.org. Encrypted locally via Android Keystore.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IosStyledTextField(
                                        value = apiIdInput,
                                        onValueChange = { apiIdInput = it },
                                        label = "api_id (numeric)",
                                        keyboardType = KeyboardType.Number
                                    )
                                    IosStyledTextField(
                                        value = apiHashInput,
                                        onValueChange = { apiHashInput = it },
                                        label = "api_hash",
                                        isPassword = true
                                    )
                                    IosPrimaryButton(
                                        text = "Continue",
                                        enabled = !telegramState.isBusy,
                                        onClick = { onSaveCredentials(apiIdInput, apiHashInput) }
                                    )
                                }

                                TelegramAuthStep.Initializing -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.4.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "Connecting...",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Setting up your Telegram session",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                TelegramAuthStep.WaitPhoneNumber -> {
                                    Text(
                                        text = "Your Phone Number",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Confirm your country code and enter your Telegram phone number (e.g. +919876543210).",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IosStyledTextField(
                                        value = phoneInput,
                                        onValueChange = { phoneInput = it },
                                        label = "+countrycode phone number",
                                        keyboardType = KeyboardType.Phone
                                    )
                                    IosPrimaryButton(
                                        text = if (telegramState.isBusy) "Sending Code..." else "Continue",
                                        enabled = !telegramState.isBusy,
                                        onClick = { onSubmitPhone(phoneInput) }
                                    )
                                    if (!telegramState.credentialsFromSecretsFile) {
                                        TextButton(
                                            onClick = { onLogout(true) },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Text(
                                                text = "Change api_id / api_hash",
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }

                                TelegramAuthStep.WaitCode -> {
                                    Text(
                                        text = "Verification Code",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Enter the code sent to your Telegram app or SMS.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IosStyledTextField(
                                        value = codeInput,
                                        onValueChange = { codeInput = it },
                                        label = "Verification code",
                                        keyboardType = KeyboardType.Number
                                    )
                                    IosPrimaryButton(
                                        text = if (telegramState.isBusy) "Verifying..." else "Verify",
                                        enabled = !telegramState.isBusy,
                                        onClick = { onSubmitCode(codeInput) }
                                    )
                                }

                                is TelegramAuthStep.WaitPassword -> {
                                    Text(
                                        text = "Two-Step Password",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (step.hint.isNotBlank()) {
                                        Text(
                                            text = "Hint: ${step.hint}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IosStyledTextField(
                                        value = passwordInput,
                                        onValueChange = { passwordInput = it },
                                        label = "Cloud password",
                                        isPassword = true
                                    )
                                    IosPrimaryButton(
                                        text = if (telegramState.isBusy) "Unlocking..." else "Unlock Luma",
                                        enabled = !telegramState.isBusy,
                                        onClick = { onSubmitPassword(passwordInput) }
                                    )
                                }

                                is TelegramAuthStep.Ready -> {
                                    if (step.phoneNumber.isNotEmpty()) {
                                        Text(
                                            text = "+${step.phoneNumber}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "Direct chats, Groups, Channels, and media sync directly into Luma.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IosPrimaryButton(
                                        text = if (telegramState.isBusy) "Syncing..." else "Sync Telegram Chats",
                                        enabled = !telegramState.isBusy,
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = onSyncChats
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .springClickable(
                                                enabled = !telegramState.isBusy,
                                                pressedScale = 0.97f,
                                                onClick = { onLogout(false) }
                                            ),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 13.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Log Out Session",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color(0xFF30D158),
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Private & Official TDLib Client",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Powered by TDLib (BSL 1.0) on device. Your credentials and Room cache stay private on your phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosStyledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Color.Transparent
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun IosPrimaryButton(
    text: String,
    enabled: Boolean,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.size(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}
