package com.mrdartsidetm.wasm.ui.components

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.mrdartsidetm.wasm.ui.motion.wasmElasticClickable
import com.mrdartsidetm.wasm.ui.surfaceContainerHigh
import com.mrdartsidetm.wasm.ui.surfaceContainerHighest
import com.mrdartsidetm.wasm.ui.theme.GoogleSansFlexOnboarding875
import com.mrdartsidetm.wasm.util.AppLockCrypto
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

fun isBiometricAvailable(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    return manager.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
    ) == BiometricManager.BIOMETRIC_SUCCESS
}

fun launchBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    negativeButtonText: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit = {}
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                    errorCode != BiometricPrompt.ERROR_CANCELED
                ) {
                    onError(errString.toString())
                }
            }
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        .setNegativeButtonText(negativeButtonText)
        .build()
    prompt.authenticate(info)
}

/**
 * Shared full-page M3 Expressive PIN dot indicator + numeric keypad.
 */
@Composable
private fun WasmNumericPinPadLayout(
    title: String,
    subtitle: String,
    dotCount: Int,
    enteredLength: Int,
    errorMessage: String?,
    shakeOffsetX: Float,
    showBackButton: Boolean = false,
    onBack: (() -> Unit)? = null,
    showBiometricButton: Boolean = false,
    onBiometricClick: (() -> Unit)? = null,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    footerContent: @Composable () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showBackButton && onBack != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    FilledTonalIconButton(
                        onClick = onBack,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(42.dp))
            }

            Spacer(modifier = Modifier.weight(0.6f))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = GoogleSansFlexOnboarding875,
                    fontWeight = FontWeight(875)
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(26.dp))

            // Animated dot field (dynamically switches between 4, 6, or 5 dots for fail-safe)
            AnimatedContent(
                targetState = dotCount,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                label = "PinDotCountTransition"
            ) { targetDots ->
                Row(
                    modifier = Modifier.offset { IntOffset(shakeOffsetX.roundToInt(), 0) },
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(targetDots) { index ->
                        val filled = index < enteredLength
                        val fillColor by animateColorAsState(
                            targetValue = when {
                                errorMessage != null -> MaterialTheme.colorScheme.error
                                filled -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            label = "PinDotFill"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = when {
                                errorMessage != null -> MaterialTheme.colorScheme.error
                                filled -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                            label = "PinDotBorder"
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(fillColor)
                                .border(1.5.dp, borderColor, CircleShape)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = errorMessage ?: "",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.height(22.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            footerContent()

            Spacer(modifier = Modifier.weight(0.8f))

            // Full-page numeric keypad (1..9, Fingerprint/spacer, 0, Backspace)
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEach { rowDigits ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowDigits.forEach { digit ->
                            PinKeypadDigitButton(
                                label = digit,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDigit(digit[0])
                                }
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBiometricButton && onBiometricClick != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .size(74.dp)
                                .wasmElasticClickable(shape = CircleShape, onClick = onBiometricClick)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Unlock with Fingerprint",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(74.dp))
                    }

                    PinKeypadDigitButton(
                        label = "0",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDigit('0')
                        }
                    )

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(74.dp)
                            .wasmElasticClickable(shape = CircleShape) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onBackspace()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PinKeypadDigitButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .size(74.dp)
            .wasmElasticClickable(shape = CircleShape, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 26.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Full-screen App Lock gate supporting 4-digit PIN and/or Fingerprint authentication.
 */
@Composable
fun AppLockGateScreen(
    expectedPinHash: String?,
    expectedPinSalt: String?,
    biometricEnabled: Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasPin = !expectedPinHash.isNullOrBlank() && !expectedPinSalt.isNullOrBlank()
    val canUseBiometric = biometricEnabled && isBiometricAvailable(context)

    var pin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val shake = remember { Animatable(0f) }

    fun triggerBiometric() {
        val activity = context.findFragmentActivity() ?: return
        launchBiometricPrompt(
            activity = activity,
            title = "Unlock Wasm",
            subtitle = "Verify your fingerprint to continue",
            negativeButtonText = if (hasPin) "Use 4-digit PIN" else "Cancel",
            onSuccess = onUnlocked,
            onError = { msg -> errorMessage = msg }
        )
    }

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric) {
            triggerBiometric()
        }
    }

    if (!hasPin && canUseBiometric) {
        // Fingerprint-only mode: present clean lock card with biometric retry
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Wasm is Locked",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = GoogleSansFlexOnboarding875,
                        fontWeight = FontWeight(875)
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage ?: "Touch the fingerprint sensor to unlock.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { triggerBiometric() },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Unlock with Fingerprint")
                }
            }
        }
        return
    }

    WasmNumericPinPadLayout(
        title = "Wasm Locked",
        subtitle = if (canUseBiometric) "Enter your 4-digit PIN or use Fingerprint" else "Enter your 4-digit App Lock PIN",
        dotCount = AppLockCrypto.APP_LOCK_PIN_LENGTH,
        enteredLength = pin.length,
        errorMessage = errorMessage,
        shakeOffsetX = shake.value,
        showBiometricButton = canUseBiometric,
        onBiometricClick = { triggerBiometric() },
        onDigit = { ch ->
            if (pin.length < AppLockCrypto.APP_LOCK_PIN_LENGTH) {
                val next = pin + ch
                pin = next
                errorMessage = null
                if (next.length == AppLockCrypto.APP_LOCK_PIN_LENGTH) {
                    if (AppLockCrypto.verifyPin(next, expectedPinHash, expectedPinSalt)) {
                        onUnlocked()
                    } else {
                        pin = ""
                        errorMessage = "Incorrect 4-digit PIN"
                        scope.launch {
                            for (offset in listOf(-24f, 24f, -16f, 16f, -8f, 0f)) {
                                shake.animateTo(offset, spring(stiffness = 1200f))
                            }
                        }
                    }
                }
            }
        },
        onBackspace = {
            if (pin.isNotEmpty()) {
                pin = pin.dropLast(1)
                errorMessage = null
            }
        }
    )
}

enum class ChatLockPinMode {
    VERIFY_OR_FAILSAFE,
    CREATE
}

/**
 * Full-page 6-digit numeric PIN screen for Chat Lock ("Chats Hidden").
 *
 * - Strictly 6-digit numeric PIN (no 4-digit, no fingerprint).
 * - In [ChatLockPinMode.VERIFY_OR_FAILSAFE], displays a `"Forgot PIN?"` option that switches
 *   into Fail Safe Code mode and converts the 6-digit dot field into a 5-digit dot field (`80085`).
 */
@Composable
fun ChatLockPinScreen(
    mode: ChatLockPinMode,
    expectedPinHash: String?,
    expectedPinSalt: String?,
    onVerified: () -> Unit,
    onPinCreated: (String) -> Unit,
    onFailSafeTriggered: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var firstDraftPin by remember { mutableStateOf<String?>(null) }
    var isFailSafeMode by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val shake = remember { Animatable(0f) }

    fun triggerError(msg: String) {
        pin = ""
        errorMessage = msg
        scope.launch {
            for (offset in listOf(-24f, 24f, -16f, 16f, -8f, 0f)) {
                shake.animateTo(offset, spring(stiffness = 1200f))
            }
        }
    }

    val targetDotCount = if (mode == ChatLockPinMode.VERIFY_OR_FAILSAFE && isFailSafeMode) {
        AppLockCrypto.CHAT_LOCK_FAILSAFE_LENGTH
    } else {
        AppLockCrypto.CHAT_LOCK_PIN_LENGTH
    }

    val title = when {
        mode == ChatLockPinMode.CREATE && firstDraftPin == null -> "Create 6-Digit Chat Lock PIN"
        mode == ChatLockPinMode.CREATE -> "Confirm 6-Digit Chat Lock PIN"
        isFailSafeMode -> "Enter Fail Safe Code"
        else -> "Chats Hidden"
    }

    val subtitle = when {
        mode == ChatLockPinMode.CREATE && firstDraftPin == null ->
            "Set a 6-digit numeric PIN to lock and hide chats"
        mode == ChatLockPinMode.CREATE ->
            "Re-enter your 6-digit PIN to confirm"
        isFailSafeMode ->
            "Enter the 5-digit Fail Safe Code to open all chat locks and reset your 6-digit PIN"
        else ->
            "Enter your 6-digit Chat Lock PIN"
    }

    WasmNumericPinPadLayout(
        title = title,
        subtitle = subtitle,
        dotCount = targetDotCount,
        enteredLength = pin.length,
        errorMessage = errorMessage,
        shakeOffsetX = shake.value,
        showBackButton = true,
        onBack = onBack,
        showBiometricButton = false,
        onDigit = { ch ->
            if (pin.length < targetDotCount) {
                val next = pin + ch
                pin = next
                errorMessage = null

                if (next.length == targetDotCount) {
                    when {
                        mode == ChatLockPinMode.CREATE && firstDraftPin == null -> {
                            if (!AppLockCrypto.isValidChatLockPin(next)) {
                                triggerError("PIN cannot start with 80085")
                            } else {
                                firstDraftPin = next
                                pin = ""
                            }
                        }
                        mode == ChatLockPinMode.CREATE -> {
                            if (next == firstDraftPin) {
                                onPinCreated(next)
                            } else {
                                firstDraftPin = null
                                triggerError("PINs did not match. Try again")
                            }
                        }
                        isFailSafeMode -> {
                            if (AppLockCrypto.isChatLockFailSafeCode(next)) {
                                onFailSafeTriggered()
                            } else {
                                triggerError("Incorrect Fail Safe Code")
                            }
                        }
                        else -> {
                            if (AppLockCrypto.verifyPin(next, expectedPinHash, expectedPinSalt)) {
                                onVerified()
                            } else {
                                triggerError("Incorrect 6-digit PIN")
                            }
                        }
                    }
                }
            }
        },
        onBackspace = {
            if (pin.isNotEmpty()) {
                pin = pin.dropLast(1)
                errorMessage = null
            }
        },
        footerContent = {
            if (mode == ChatLockPinMode.VERIFY_OR_FAILSAFE) {
                TextButton(
                    onClick = {
                        isFailSafeMode = !isFailSafeMode
                        pin = ""
                        errorMessage = null
                    }
                ) {
                    Text(
                        text = if (isFailSafeMode) "Back to 6-digit PIN" else "Forgot PIN?",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    )
}

/**
 * Full-page 4-digit PIN setup screen launched from General Settings -> App Lock.
 */
@Composable
fun AppLockFourDigitSetupScreen(
    onPinCreated: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var firstDraftPin by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val shake = remember { Animatable(0f) }

    WasmNumericPinPadLayout(
        title = if (firstDraftPin == null) "Set 4-Digit App PIN" else "Confirm 4-Digit App PIN",
        subtitle = if (firstDraftPin == null) {
            "Choose a 4-digit numeric PIN for App Lock"
        } else {
            "Re-enter your 4-digit PIN to confirm"
        },
        dotCount = AppLockCrypto.APP_LOCK_PIN_LENGTH,
        enteredLength = pin.length,
        errorMessage = errorMessage,
        shakeOffsetX = shake.value,
        showBackButton = true,
        onBack = onBack,
        onDigit = { ch ->
            if (pin.length < AppLockCrypto.APP_LOCK_PIN_LENGTH) {
                val next = pin + ch
                pin = next
                errorMessage = null
                if (next.length == AppLockCrypto.APP_LOCK_PIN_LENGTH) {
                    if (firstDraftPin == null) {
                        firstDraftPin = next
                        pin = ""
                    } else if (next == firstDraftPin) {
                        onPinCreated(next)
                    } else {
                        firstDraftPin = null
                        pin = ""
                        errorMessage = "PINs did not match. Try again"
                        scope.launch {
                            for (offset in listOf(-24f, 24f, -16f, 16f, -8f, 0f)) {
                                shake.animateTo(offset, spring(stiffness = 1200f))
                            }
                        }
                    }
                }
            }
        },
        onBackspace = {
            if (pin.isNotEmpty()) {
                pin = pin.dropLast(1)
                errorMessage = null
            }
        }
    )
}

/**
 * Dialog inside General Settings to configure App Lock (4-digit PIN and/or Fingerprint).
 */
@Composable
fun AppLockSettingsDialog(
    appLockEnabled: Boolean,
    hasPin: Boolean,
    biometricEnabled: Boolean,
    onDismiss: () -> Unit,
    onSetupOrChangePin: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onDisableAppLock: () -> Unit
) {
    val context = LocalContext.current
    val biometricSupported = remember(context) { isBiometricAvailable(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("App Lock", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Protect Wasm with a 4-digit numeric PIN, Fingerprint, or both.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    onClick = onSetupOrChangePin
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasPin) "Change 4-Digit PIN" else "Set 4-Digit PIN",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (hasPin) "4-digit PIN is configured" else "Required unless using Fingerprint only",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.Lock, contentDescription = null)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Fingerprint Unlock",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (biometricSupported) {
                                    "Use device fingerprint to unlock Wasm"
                                } else {
                                    "No fingerprint enrolled on this device"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = biometricEnabled,
                            enabled = biometricSupported,
                            onCheckedChange = onToggleBiometric
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
        dismissButton = {
            if (appLockEnabled) {
                TextButton(
                    onClick = onDisableAppLock,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Turn Off App Lock")
                }
            }
        }
    )
}
