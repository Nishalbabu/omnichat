package com.omnichat.app.ui.screens

import android.content.Context
import android.content.DialogInterface
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.omnichat.app.data.preferences.PasscodeVerifyOutcome
import com.omnichat.app.ui.theme.LumaTheme
import com.omnichat.app.ui.theme.springClickable

private const val PIN_LENGTH = 4

/**
 * Full-screen iOS 18 Privacy Shield overlay with 4-digit passcode keypad and native Android BiometricPrompt unlock.
 */
@Composable
fun LumaAppLockOverlay(
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit,
    title: String = "Luma Locked",
    allowDecoyPin: Boolean = true,
    onVerifyOutcome: ((String) -> PasscodeVerifyOutcome)? = null,
    onUnlockedWithMode: ((isDecoy: Boolean) -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val triggerBiometric = remember(context, onUnlocked, onUnlockedWithMode) {
        {
            launchNativeBiometricPrompt(
                context = context,
                onSuccess = {
                    onUnlockedWithMode?.invoke(false) ?: onUnlocked()
                }
            )
        }
    }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            triggerBiometric()
        }
    }

    val appendDigit: (String) -> Unit = { digit ->
        if (enteredPin.length < PIN_LENGTH) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val next = enteredPin + digit
            errorText = null
            if (next.length == PIN_LENGTH) {
                val outcome = onVerifyOutcome?.invoke(next)
                    ?: if (onVerifyPin(next)) PasscodeVerifyOutcome.REAL_UNLOCK else PasscodeVerifyOutcome.INVALID
                val accepted = when (outcome) {
                    PasscodeVerifyOutcome.NONE_REQUIRED, PasscodeVerifyOutcome.REAL_UNLOCK -> {
                        onUnlockedWithMode?.invoke(false) ?: onUnlocked()
                        true
                    }
                    PasscodeVerifyOutcome.DECOY_UNLOCK -> if (allowDecoyPin) {
                        onUnlockedWithMode?.invoke(true) ?: onUnlocked()
                        true
                    } else {
                        false
                    }
                    PasscodeVerifyOutcome.INVALID -> false
                }
                if (!accepted) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    enteredPin = ""
                    errorText = "Incorrect passcode"
                }
            } else {
                enteredPin = next
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = cs.background.copy(alpha = 0.98f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(cs.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = cs.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = title,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = errorText ?: "Enter your 4-digit passcode",
                    fontSize = 13.5.sp,
                    color = if (errorText != null) LumaTheme.tokens.statusDestructive else cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(PIN_LENGTH) { idx ->
                        val filled = idx < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(if (filled) cs.primary else Color.Transparent)
                                .border(
                                    1.6.dp,
                                    if (filled) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.5f),
                                    CircleShape
                                )
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                ).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { d ->
                            PasscodeKeyButton(label = d, onClick = { appendDigit(d) })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    if (biometricEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        PasscodeKeyButton(
                            label = "Bio",
                            isSubtle = true,
                            onClick = triggerBiometric
                        )
                    } else {
                        Spacer(modifier = Modifier.size(72.dp))
                    }
                    PasscodeKeyButton(label = "0", onClick = { appendDigit("0") })
                    Surface(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .springClickable(pressedScale = 0.9f) {
                                if (enteredPin.isNotEmpty()) {
                                    enteredPin = enteredPin.dropLast(1)
                                }
                            },
                        shape = CircleShape,
                        color = Color.Transparent
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Backspace",
                                tint = cs.onSurface,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PasscodeKeyButton(
    label: String,
    isSubtle: Boolean = false,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .size(72.dp)
            .springClickable(
                pressedScale = 0.90f,
                role = Role.Button,
                contentDescription = label,
                onClick = onClick
            )
            .clip(CircleShape),
        shape = CircleShape,
        color = if (isSubtle) cs.primary.copy(alpha = 0.12f) else cs.surface,
        border = BorderStroke(0.6.dp, cs.outlineVariant.copy(alpha = 0.45f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = if (isSubtle) 15.sp else 26.sp,
                fontWeight = if (isSubtle) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSubtle) cs.primary else cs.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Suppress("DEPRECATION")
private fun launchNativeBiometricPrompt(
    context: Context,
    onSuccess: () -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    runCatching {
        val cancellation = CancellationSignal()
        val builder = BiometricPrompt.Builder(context)
            .setTitle("Unlock Luma")
            .setSubtitle("Verify your identity to view chats")
            .setNegativeButton("Use Passcode", context.mainExecutor) { _: DialogInterface, _: Int -> }
        builder.build().authenticate(
            cancellation,
            context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }
            }
        )
    }
}

/**
 * Dialog configured from Settings -> Privacy & Storage to enable, change, or disable App Lock.
 */
@Composable
fun PasscodeSetupDialog(
    hasPasscode: Boolean,
    hasDecoyPasscode: Boolean = false,
    biometricEnabled: Boolean,
    onSavePin: (String) -> Unit,
    onSaveDecoyPin: (String) -> Unit = {},
    onClearDecoyPin: () -> Unit = {},
    onToggleBiometric: (Boolean) -> Unit,
    onDisableLock: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var pinInput by remember { mutableStateOf("") }
    var confirmInput by remember { mutableStateOf("") }
    var decoyInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        title = {
            Text(
                text = if (hasPasscode) "App Lock & Dual-PIN" else "Enable Passcode Lock",
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Protect Luma with a 4-digit passcode. Optional Decoy PIN opens a clean view hiding your Stealth Vault.",
                    fontSize = 13.sp,
                    color = cs.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) pinInput = it; error = null },
                    label = { Text(if (hasPasscode) "New 4-digit PIN (optional)" else "Enter 4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) confirmInput = it; error = null },
                    label = { Text("Confirm 4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (hasPasscode || pinInput.length == 4) {
                    OutlinedTextField(
                        value = decoyInput,
                        onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) decoyInput = it; error = null },
                        label = {
                            Text(if (hasDecoyPasscode) "Update Decoy 4-digit PIN (optional)" else "Decoy 4-digit PIN (optional)")
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Biometric Unlock",
                            fontSize = 14.5.sp,
                            color = cs.onSurface
                        )
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = onToggleBiometric
                        )
                    }
                }
                if (error != null) {
                    Text(text = error.orEmpty(), fontSize = 12.sp, color = LumaTheme.tokens.statusDestructive)
                }
                if (hasDecoyPasscode) {
                    TextButton(
                        onClick = {
                            onClearDecoyPin()
                            decoyInput = ""
                        }
                    ) {
                        Text("Remove Decoy PIN", color = cs.onSurfaceVariant)
                    }
                }
                if (hasPasscode) {
                    TextButton(
                        onClick = {
                            onDisableLock()
                            onDismiss()
                        }
                    ) {
                        Text("Disable Passcode Lock", color = LumaTheme.tokens.statusDestructive)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val changingMain = pinInput.isNotEmpty()
                    if (changingMain) {
                        if (pinInput.length != 4) {
                            error = "Enter a 4-digit PIN"
                            return@TextButton
                        }
                        if (pinInput != confirmInput) {
                            error = "Passcodes do not match"
                            return@TextButton
                        }
                    } else if (!hasPasscode) {
                        error = "Enter a 4-digit PIN"
                        return@TextButton
                    }

                    if (decoyInput.isNotEmpty()) {
                        if (decoyInput.length != 4) {
                            error = "Decoy PIN must be 4 digits"
                            return@TextButton
                        }
                        if (changingMain && decoyInput == pinInput) {
                            error = "Decoy PIN must differ from real PIN"
                            return@TextButton
                        }
                    }

                    if (changingMain) onSavePin(pinInput)
                    if (decoyInput.length == 4) onSaveDecoyPin(decoyInput)
                    onDismiss()
                }
            ) {
                Text("Save", color = cs.primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = cs.onSurfaceVariant)
            }
        }
    )
}
