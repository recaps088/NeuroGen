package com.vimalchaudhary07.neurogenai.ui.system

import android.util.Log
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.R
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.model.AuthUiState
import com.vimalchaudhary07.neurogenai.ui.theme.CrisisRed
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme
import com.vimalchaudhary07.neurogenai.ui.theme.NeutralGray
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val TAG = "BiometricLockScreen"

// ─────────────────────────────────────────────────────────────────────────────
//  Lock Screen — displays the secure PIN pad by default.
//  If biometric is enabled, immediately triggers the native biometric prompt
//  which overlays this screen. If canceled/dismissed, the user is already
//  on the PIN pad.
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun BiometricLockScreen(
    viewModel: IAuthViewModel,
    userName: String = "there",
    onUnlocked: () -> Unit,
) {
    val uiState by viewModel.authUiState.collectAsStateWithLifecycle()
    var pinCode by remember { mutableStateOf("") }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Shake animation for wrong PIN
    val shakeOffset = remember { Animatable(0f) }

    // ── Effects ───────────────────────────────────────────────────────────────

    // Navigate away once unlocked
    LaunchedEffect(uiState.isLocked) {
        if (!uiState.isLocked) onUnlocked()
    }

    // Shake + clear on PIN error
    LaunchedEffect(uiState.pinError) {
        if (uiState.pinError) {
            coroutineScope.launch {
                repeat(3) {
                    shakeOffset.animateTo(10f, tween(50, easing = LinearEasing))
                    shakeOffset.animateTo(-10f, tween(50, easing = LinearEasing))
                }
                shakeOffset.animateTo(0f)
            }
            pinCode = ""
        }
    }

    // ── Biometric Prompt (built once, reused) ─────────────────────────────────
    val biometricPrompt = remember(context) {
        val activity = context as? FragmentActivity ?: return@remember null
        BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(context),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    Log.d(TAG, "Biometric succeeded")
                    viewModel.onBiometricResult(true)
                }
                override fun onAuthenticationFailed() {
                    Log.d(TAG, "Biometric attempt failed — user can retry")
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    Log.d(TAG, "Biometric error: $errorCode - $errString")
                }
            },
        )
    }

    val promptInfo = remember {
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock NeuroGen")
            .setSubtitle("This app belongs to $userName")
            .setNegativeButtonText("Use PIN Instead")
            .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
    }

    // Auto-launch biometric prompt when screen first appears if biometric is enabled
    LaunchedEffect(uiState.biometricEnabled) {
        if (uiState.biometricEnabled && biometricPrompt != null) {
            Log.d(TAG, "Auto-launching biometric prompt")
            biometricPrompt.authenticate(promptInfo)
        }
    }

    // ── UI Layout ─────────────────────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(16.dp))

            LockScreenHeader(userName = userName)

            // PINdots / Error message
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                PinModeContent(
                    pinError = uiState.pinError,
                    pinCode = pinCode,
                    shakeOffset = shakeOffset.value,
                )
            }

            // PIN Keypad grid with embedded fingerprint button (if enabled)
            Column {
                NumericKeypad(
                    onDigit = { digit ->
                        if (pinCode.length < 4) {
                            pinCode += digit
                            if (pinCode.length == 4) viewModel.submitPin(pinCode)
                        }
                    },
                    onBack = { if (pinCode.isNotEmpty()) pinCode = pinCode.dropLast(1) },
                    showBiometricLink = uiState.biometricEnabled,
                    onSwitchToBiometric = {
                        biometricPrompt?.authenticate(promptInfo)
                    },
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// LockScreenHeader
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun LockScreenHeader(userName: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = painterResource(id = R.drawable.neurogen_logo),
            contentDescription = "NeuroGen Logo",
            modifier = Modifier.size(80.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Welcome back",
            fontSize = 22.sp,
            fontFamily = MaterialTheme.typography.displayLarge.fontFamily,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = userName,
            fontSize = 18.sp,
            fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
            fontWeight = FontWeight.Medium,
            color = NeutralGray,
            textAlign = TextAlign.Center,
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PinModeContent — 4 dot indicators + optional error
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PinModeContent(
    pinError: Boolean,
    pinCode: String,
    shakeOffset: Float,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (pinError) {
            Text(
                text = "Incorrect PIN or temporarily locked. Try again later.",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = CrisisRed,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
        PinDots(pinCode = pinCode, pinError = pinError, shakeOffset = shakeOffset)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PinDots
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PinDots(pinCode: String, pinError: Boolean, shakeOffset: Float) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.offset(x = shakeOffset.dp),
    ) {
        repeat(4) { index ->
            val active = index < pinCode.length
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            active && pinError -> CrisisRed
                            active            -> MaterialTheme.colorScheme.primary
                            else              -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
                        },
                    ),
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// NumericKeypad
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NumericKeypad(
    onDigit: (String) -> Unit,
    onBack: () -> Unit,
    showBiometricLink: Boolean,
    onSwitchToBiometric: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Rows 1, 2, 3
        val digitRows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )

        digitRows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { digit ->
                    KeypadCell(
                        onClick = { onDigit(digit) }
                    ) {
                        Text(
                            text = digit,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Row 4: Biometric (left), 0 (center), Backspace (right)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            // Left cell: Fingerprint button if enabled, otherwise empty space
            if (showBiometricLink) {
                KeypadCell(
                    onClick = onSwitchToBiometric,
                    isTransparent = true
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = "Trigger fingerprint",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp),
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(68.dp))
            }

            // Center cell: 0
            KeypadCell(
                onClick = { onDigit("0") }
            ) {
                Text(
                    text = "0",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // Right cell: Backspace button
            KeypadCell(
                onClick = onBack,
                isTransparent = true
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Backspace",
                    tint = NeutralGray,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun KeypadCell(
    onClick: () -> Unit,
    isTransparent: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(
                if (isTransparent) Color.Transparent
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Preview-only mock
// ─────────────────────────────────────────────────────────────────────────────
private class MockAuthViewModel : IAuthViewModel {
    private val _uiState = MutableStateFlow(
        AuthUiState(isStateLoaded = true, isLocked = true, biometricEnabled = true, biometricAvailable = true),
    )
    override val uiState: StateFlow<AuthUiState> = _uiState
    override fun unlock() { _uiState.value = _uiState.value.copy(isLocked = false) }
    override fun lock()   { _uiState.value = _uiState.value.copy(isLocked = true) }
    override fun submitPin(pin: String) {
        if (pin == "1234") unlock() else _uiState.value = _uiState.value.copy(pinError = true)
    }
}

@Preview(showBackground = true)
@Composable
fun BiometricLockScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        BiometricLockScreen(viewModel = MockAuthViewModel(), onUnlocked = {})
    }
}

@Preview(showBackground = true)
@Composable
fun BiometricLockScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        BiometricLockScreen(viewModel = MockAuthViewModel(), onUnlocked = {})
    }
}
