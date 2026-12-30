package com.example.ui.components

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuGlow
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import kotlinx.coroutines.delay

object BiometricAuthHelper {
    fun canAuthenticate(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
        return manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock CLYDE",
        subtitle: String = "Verify your identity to access your ledger",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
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
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }

        try {
            prompt.authenticate(builder.build())
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Biometric authentication unavailable")
        }
    }
}

/**
 * Minimal sculpted Neumorphic biometric lock screen inspired by the user's dark check ring
 * and light fingerprint well references. No email, password, or sign-in/join chrome.
 */
@Composable
fun BiometricLockScreen(
    onUnlocked: () -> Unit
) {
    val ext = LocalClydeColors.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() as? FragmentActivity }
    var unlockedAnim by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }

    val triggerPrompt: () -> Unit = {
        statusError = null
        val host = activity
        if (host == null) {
            statusError = "Tap below to retry unlock"
        } else if (!BiometricAuthHelper.canAuthenticate(host)) {
            // No biometric/PIN enrolled on this device — avoid locking the user out permanently
            unlockedAnim = true
        } else {
            BiometricAuthHelper.authenticate(
                activity = host,
                onSuccess = { unlockedAnim = true },
                onError = { msg -> statusError = msg }
            )
        }
    }

    LaunchedEffect(Unit) {
        delay(220)
        triggerPrompt()
    }

    LaunchedEffect(unlockedAnim) {
        if (unlockedAnim) {
            delay(650)
            onUnlocked()
        }
    }

    val ringColor by animateColorAsState(
        targetValue = if (unlockedAnim) ext.positive else if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.Transparent,
        animationSpec = tween(300),
        label = "bio_ring_color"
    )
    val infinite = rememberInfiniteTransition(label = "bio_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bio_scale"
    )

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Raised outer sculpted ring + concave inner well
            Box(
                modifier = Modifier
                    .size(168.dp)
                    .scale(if (unlockedAnim) 1.04f else pulse)
                    .then(
                        if (unlockedAnim) {
                            Modifier.neuGlow(
                                glowColor = ext.positive,
                                offsetY = 0.dp,
                                blur = 22.dp,
                                alpha = if (ext.isDark) 0.34f else 0.24f,
                                isCircle = true
                            )
                        } else Modifier
                    )
                    .neuRaised(
                        offset = if (ext.isDark) 9.dp else 11.dp,
                        blur = if (ext.isDark) 22.dp else 24.dp,
                        surfaceColor = ext.neuSurface,
                        isCircle = true
                    )
                    .then(
                        if (unlockedAnim || ext.isDark) {
                            Modifier.border(
                                width = if (unlockedAnim) 4.dp else 1.2.dp,
                                color = ringColor,
                                shape = CircleShape
                            )
                        } else Modifier
                    )
                    .clip(CircleShape)
                    .clickable(enabled = !unlockedAnim) { triggerPrompt() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(114.dp)
                        .neuInset(
                            offset = 5.dp,
                            blur = 10.dp,
                            wellColor = ext.neuInset,
                            isCircle = true
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = unlockedAnim,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.7f)) togetherWith fadeOut(tween(180))
                        },
                        label = "bio_icon"
                    ) { ok ->
                        Icon(
                            imageVector = if (ok) SolarIcons.Check else SolarIcons.Fingerprint,
                            contentDescription = if (ok) "Unlocked" else "Tap to authenticate",
                            tint = if (ok) ext.positive else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(40.dp))

            AnimatedContent(
                targetState = unlockedAnim,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
                label = "bio_text"
            ) { ok ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (ok) "You're in" else "Welcome back",
                        fontFamily = ext.displayFont,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (ok) "Unlocked securely" else "Verify to open your space",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (statusError != null && !unlockedAnim) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = statusError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.danger,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(44.dp))

            // Tactile circular arrow trigger button matching the reference shots
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .neuRaised(
                        offset = if (ext.isDark) 6.dp else 7.dp,
                        blur = 14.dp,
                        surfaceColor = ext.neuSurfaceAlt,
                        isCircle = true
                    )
                    .clip(CircleShape)
                    .clickable(
                        enabled = !unlockedAnim,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = { triggerPrompt() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SolarIcons.ArrowRight,
                    contentDescription = "Unlock with biometrics",
                    tint = if (unlockedAnim) ext.positive else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

private tailrec fun Context?.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
