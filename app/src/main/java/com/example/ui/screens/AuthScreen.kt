package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.ui.components.ClydePillButton
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuGlow
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) { onAuthSuccess(); return }
    val activity = context.findActivity() ?: run { onUnauthenticated(); return }
    val clientId = try { context.getString(R.string.default_web_client_id) } catch (_: Exception) { onUnauthenticated(); return }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else onUnauthenticated()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try { context.getString(R.string.default_web_client_id) } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else onAuthError("Unexpected credential type")
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
            catch (e: Exception) { Log.w("Auth", "Failed to clear credential state: ${e.message}") }
            finally {
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }
}

private data class OnboardingSlide(val lead: String, val highlight: String, val tail: String, val subtitle: String)

private val ONBOARDING_SLIDES = listOf(
    OnboardingSlide("Calm ledger for ", "every due", ".", "Track customer balances, credit cards, and cash flow in one soft space."),
    OnboardingSlide("Stay ahead of ", "billing cycles", ".", "Monitor unbilled spend, 1-tap settlements, and crisp shareable receipts."),
    OnboardingSlide("Share payment ", "stash via QR", ".", "Keep mobile wallets and bank accounts ready in a single tap.")
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onGuestMode: () -> Unit = {},
    onToggleDarkMode: () -> Unit = {}
) {
    val ext = LocalClydeColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var slideIdx by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Always follow the active theme palette in both light & dark modes
    val accentColor = ext.accent

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(4000)
            slideIdx = (slideIdx + 1) % ONBOARDING_SLIDES.size
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 30.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Subtle top breathing space instead of logo pill & theme toggle
            Spacer(Modifier.height(12.dp))

            // Frameless center content directly on the calm matte background (no extra card, no ring border)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val infinite = rememberInfiniteTransition(label = "coin_float")
                val floatY by infinite.animateFloat(
                    initialValue = -4f,
                    targetValue = 4f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "coin_y"
                )
                NeuClydeCoinEmblem(
                    accent = accentColor,
                    accentDeep = ext.accentDeep,
                    isDark = ext.isDark,
                    size = 162.dp,
                    modifier = Modifier.offset(y = floatY.dp)
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "CLYDE",
                    fontFamily = ext.displayFont,
                    fontSize = 13.sp,
                    letterSpacing = 7.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                )

                Spacer(Modifier.height(28.dp))

                AnimatedContent(
                    targetState = ONBOARDING_SLIDES[slideIdx],
                    transitionSpec = {
                        (fadeIn(tween(340)) + slideInVertically(tween(340)) { it / 4 }) togetherWith
                            (fadeOut(tween(220)) + slideOutVertically(tween(220)) { -it / 5 })
                    },
                    label = "onboarding_slide"
                ) { slide ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = buildAnnotatedString {
                                append(slide.lead)
                                withStyle(SpanStyle(color = accentColor)) { append(slide.highlight) }
                                append(slide.tail)
                            },
                            fontFamily = ext.displayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 31.sp,
                            lineHeight = 37.sp,
                            letterSpacing = (-0.8).sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = slide.subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }

                Spacer(Modifier.height(30.dp))

                // Flat minimal pager dots without shadow or glow
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    ONBOARDING_SLIDES.indices.forEach { i ->
                        val active = i == slideIdx
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 24.dp else 6.dp,
                            animationSpec = tween(260),
                            label = "pager_dot_w_$i"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (active) accentColor else ext.inkTertiary.copy(alpha = 0.35f),
                            animationSpec = tween(260),
                            label = "pager_dot_c_$i"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }

            // Bottom Actions directly on background with generous empty space
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.danger,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = accentColor, strokeWidth = 3.dp)
                    }
                } else {
                    ClydePillButton(
                        text = "Sign in with Google",
                        containerColor = accentColor,
                        onClick = {
                            errorMsg = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMsg = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isLoading = false }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "google_sign_in_button"
                    )
                    Spacer(Modifier.height(16.dp))
                    ClydePillButton(
                        text = "Continue as Guest (Testing)",
                        onClick = onGuestMode,
                        secondary = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "guest_mode_button"
                    )
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Private cloud ledger secured by Google Sign-In.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.inkTertiary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Theme-aware sculpted Neumorphic 3D coin matching the CLYDE launcher icon geometry:
 * layered outer rim, soft concave well, smooth arch, and dual capsule eyes.
 */
@Composable
private fun NeuClydeCoinEmblem(
    accent: Color,
    accentDeep: Color,
    isDark: Boolean,
    size: Dp = 160.dp,
    modifier: Modifier = Modifier
) {
    val rimLight = if (isDark) lerp(accent, Color.White, 0.22f) else lerp(accent, Color.White, 0.72f)
    val rimMid = if (isDark) lerp(accent, Color(0xFF1D2028), 0.36f) else lerp(accent, Color.White, 0.34f)
    val rimDeep = if (isDark) lerp(accentDeep, Color.Black, 0.45f) else accentDeep.copy(alpha = 0.78f)
    val innerWellTop = if (isDark) lerp(accentDeep, Color(0xFF11131A), 0.62f) else lerp(accent, Color.White, 0.56f)
    val innerWellBottom = if (isDark) lerp(accent, Color(0xFF1A1E26), 0.52f) else lerp(accent, Color.White, 0.26f)
    val glyphColorTop = if (isDark) lerp(accent, Color.White, 0.45f) else lerp(accentDeep, Color.White, 0.16f)
    val glyphColorBottom = if (isDark) accent else accentDeep

    Box(
        modifier = modifier
            .size(size)
            .neuGlow(
                glowColor = accent,
                offsetY = 10.dp,
                blur = 24.dp,
                alpha = if (isDark) 0.22f else 0.26f,
                isCircle = true
            )
            .neuRaised(
                offset = if (isDark) 6.dp else 8.dp,
                blur = if (isDark) 18.dp else 20.dp,
                surfaceColor = rimMid,
                rimBorder = false,
                isCircle = true
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val outerR = w * 0.495f

            // Subtle 3D coin thickness base shifted down slightly (matches Aave coin aesthetic)
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(rimMid, rimDeep),
                    startY = 0f,
                    endY = h
                ),
                radius = outerR,
                center = Offset(cx, cy)
            )

            // Raised glossy outer bezel face
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(rimLight, rimMid, rimDeep.copy(alpha = 0.82f)),
                    start = Offset(w * 0.14f, h * 0.08f),
                    end = Offset(w * 0.86f, h * 0.92f)
                ),
                radius = outerR * 0.94f,
                center = Offset(cx, cy - h * 0.014f)
            )

            // Soft concave inner coin well
            val wellR = outerR * 0.78f
            val wellCenter = Offset(cx, cy - h * 0.01f)
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(innerWellTop, innerWellBottom),
                    start = Offset(cx - wellR * 0.7f, cy - wellR * 0.7f),
                    end = Offset(cx + wellR * 0.7f, cy + wellR * 0.7f)
                ),
                radius = wellR,
                center = wellCenter
            )

            // Subtle inner bezel ring highlight
            drawCircle(
                color = Color.White.copy(alpha = if (isDark) 0.14f else 0.55f),
                radius = wellR,
                center = wellCenter,
                style = Stroke(width = w * 0.014f)
            )

            // Signature CLYDE arch (matching ic_clyde_fg geometry)
            val archStroke = w * 0.086f
            val archR = w * 0.245f
            val archTopLeft = Offset(cx - archR, wellCenter.y - archR * 0.78f)
            val archSize = Size(archR * 2f, archR * 2f)

            // Soft glyph drop shadow for tactile depth
            drawArc(
                color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.14f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = archTopLeft + Offset(0f, h * 0.022f),
                size = archSize,
                style = Stroke(width = archStroke, cap = StrokeCap.Round)
            )
            // Main sculpted arch
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(glyphColorTop, glyphColorBottom),
                    start = Offset(cx - archR, archTopLeft.y),
                    end = Offset(cx + archR, archTopLeft.y + archR)
                ),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = archTopLeft,
                size = archSize,
                style = Stroke(width = archStroke, cap = StrokeCap.Round)
            )

            // Two sculpted pill eyes (matching ic_clyde_fg)
            val eyeW = w * 0.082f
            val eyeH = w * 0.132f
            val eyeGap = w * 0.048f
            val eyeY = wellCenter.y + h * 0.012f
            val eyeCorner = CornerRadius(eyeW / 2f, eyeW / 2f)

            listOf(cx - eyeGap - eyeW, cx + eyeGap).forEach { ex ->
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (isDark) 0.32f else 0.12f),
                    topLeft = Offset(ex, eyeY + h * 0.018f),
                    size = Size(eyeW, eyeH),
                    cornerRadius = eyeCorner
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(glyphColorTop, glyphColorBottom),
                        startY = eyeY,
                        endY = eyeY + eyeH
                    ),
                    topLeft = Offset(ex, eyeY),
                    size = Size(eyeW, eyeH),
                    cornerRadius = eyeCorner
                )
            }
        }
    }
}
