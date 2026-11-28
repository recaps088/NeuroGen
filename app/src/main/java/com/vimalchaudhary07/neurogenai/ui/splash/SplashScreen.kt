package com.vimalchaudhary07.neurogenai.ui.splash

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vimalchaudhary07.neurogenai.R
import com.vimalchaudhary07.neurogenai.startup.StartupState
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme
import com.vimalchaudhary07.neurogenai.ui.theme.NeutralGray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun SplashScreen(
    startupState: StartupState = StartupState.Ready,
    isStateLoaded: Boolean = true,
    onSplashComplete: () -> Unit,
    onRetry: () -> Unit = {},
) {
    var startFade by remember { mutableStateOf(false) }
    var minDelayPassed by remember { mutableStateOf(false) }

    // Fade in over 600 ms
    val alphaAnim by animateFloatAsState(
        targetValue = if (startFade) 1f else 0f,
        animationSpec = tween(600),
        label = "splash_fade",
    )

    // Minimum 2 s splash duration
    LaunchedEffect(Unit) {
        startFade = true
        delay(2_000)
        minDelayPassed = true
    }

    // Monitor elapsed seconds to show retry warnings after 10s if not ready
    var secondsElapsed by remember { mutableStateOf(0) }
    LaunchedEffect(startupState, isStateLoaded) {
        if (startupState is StartupState.Ready && isStateLoaded) return@LaunchedEffect
        while (true) {
            delay(1000)
            secondsElapsed++
        }
    }

    val showRetryUI = secondsElapsed >= 10 && (startupState !is StartupState.Ready || !isStateLoaded)

    // Navigate once BOTH the minimum delay passed AND startup completed successfully AND state is loaded
    val isReady = startupState is StartupState.Ready && isStateLoaded
    LaunchedEffect(minDelayPassed, isReady) {
        if (minDelayPassed && isReady) {
            Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: splashDismissed")
            onSplashComplete()
        }
    }

    // Off-main-thread image decoding to prevent main thread blocking
    val context = LocalContext.current
    val logoPainter = produceState<BitmapPainter?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            try {
                context.resources.openRawResource(R.drawable.neurogen_logo).use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream)
                    BitmapPainter(bitmap.asImageBitmap())
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .alpha(alphaAnim),
        ) {
            if (logoPainter.value != null) {
                Image(
                    painter = logoPainter.value!!,
                    contentDescription = "NeuroGen Logo",
                    modifier = Modifier.size(120.dp),
                )
            } else {
                Box(modifier = Modifier.size(120.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "NeuroGen",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "PersonalPsychologist",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = NeutralGray,
            )

            // Dynamic Step Diagnostics Overlay on timeout
            if (showRetryUI) {
                Spacer(modifier = Modifier.height(36.dp))

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SECURE VAULT UNLOCKING",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Unlocking is taking longer than expected. Key decryption or migration might be processing.",
                            fontSize = 12.sp,
                            color = NeutralGray,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Current Step: ${startupState.javaClass.simpleName}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                secondsElapsed = 0 // Reset timer
                                onRetry()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Force Retry Database Unlock",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SplashScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        SplashScreen(onSplashComplete = {})
    }
}

@Preview(showBackground = true)
@Composable
fun SplashScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        SplashScreen(onSplashComplete = {})
    }
}
