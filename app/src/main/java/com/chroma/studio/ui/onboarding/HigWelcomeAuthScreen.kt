package com.chroma.studio.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.ui.theme.LocalOscellionColors
import kotlinx.coroutines.delay

/**
 * Screen 0 — Apple HIG Welcome & Studio Authentication Entry.
 * Integrates the Apple HIG design tokens, pill button hierarchy, and bottom utility layout
 * with real Google OAuth, Sign In, New Account Wizard, Guest Exploration, and Replay Intro.
 */
@Composable
fun HigWelcomeAuthScreen(
    modifier: Modifier = Modifier,
    isGoogleLoading: Boolean = false,
    isBusy: Boolean = false,
    savedAccountName: String? = null,
    externalToast: Pair<String, Boolean>? = null,
    externalToastKey: Int = 0,
    onContinueWithGoogle: () -> Unit = {},
    onCreateNewAccount: () -> Unit = {},
    onSignInWithHandle: () -> Unit = {},
    onContinueAsGuest: () -> Unit = {},
    onOpenTerms: () -> Unit = {}
) {
    val appDark = LocalOscellionColors.current.isDark
    var showSplashReplay by remember { mutableStateOf(false) }
    var splashRunId by remember { mutableIntStateOf(0) }
    var toastPayload by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    LaunchedEffect(externalToastKey) {
        if (externalToastKey > 0 && externalToast != null) {
            toastPayload = externalToast
            delay(3000L)
            toastPayload = null
        }
    }

    BackHandler(enabled = showSplashReplay) {
        showSplashReplay = false
    }

    OscellionHigTheme(darkTheme = appDark) {
        val colors = OscellionHigTheme.colors
        val typography = OscellionHigTheme.typography

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bgGrouped)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Utility Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OscellionCompactPillButton(
                        text = if (!savedAccountName.isNullOrBlank()) "Sign In · $savedAccountName" else "Sign In",
                        onClick = {
                            if (!isBusy) onSignInWithHandle()
                        }
                    )
                    OscellionCompactPillButton(
                        text = "Replay Intro",
                        onClick = {
                            splashRunId++
                            showSplashReplay = true
                        },
                        leadingIcon = {
                            ReplayIcon(
                                tint = colors.labelPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    )
                }

                // Centered Hero Welcome + Actions
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    OscellionAppEmblem(
                        size = 66.dp,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                splashRunId++
                                showSplashReplay = true
                            }
                        )
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Welcome to",
                        style = typography.subheadline.copy(fontWeight = FontWeight.Medium),
                        color = colors.labelSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Oscellion",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.1).sp,
                        color = colors.labelPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Create  ·  Share  ·  Explore",
                        fontSize = 14.sp,
                        color = colors.labelSecondary,
                        letterSpacing = 0.2.sp
                    )
                    Spacer(modifier = Modifier.height(36.dp))

                    OscellionPillSurfaceButton(
                        text = if (isGoogleLoading) "Connecting to Google…" else "Continue with Google",
                        enabled = !isBusy && !isGoogleLoading,
                        isLoading = isGoogleLoading,
                        onClick = onContinueWithGoogle,
                        leadingIcon = { GoogleGIcon(modifier = Modifier.size(18.dp)) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OscellionPillPlainButton(
                        text = "Create a New Studio Account",
                        textColor = colors.accent,
                        onClick = {
                            if (!isBusy && !isGoogleLoading) onCreateNewAccount()
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OscellionPillPlainButton(
                        text = "Continue as Guest",
                        textColor = colors.labelSecondary,
                        onClick = {
                            if (!isBusy && !isGoogleLoading) onContinueAsGuest()
                        }
                    )
                }

                // Subtle Legal Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val legalLabel = remember(colors) {
                        buildAnnotatedString {
                            append("By continuing, you agree to our ")
                            withStyle(
                                SpanStyle(
                                    color = colors.accent,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) {
                                append("Terms & Privacy Policy")
                            }
                        }
                    }
                    Text(
                        text = legalLabel,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = colors.labelTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClick = onOpenTerms)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Floating Pill Toast Notification
            AnimatedVisibility(
                visible = toastPayload != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp, start = 20.dp, end = 20.dp)
            ) {
                toastPayload?.let { (message, isError) ->
                    Box(
                        modifier = Modifier
                            .shadow(10.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                if (isError) colors.red
                                else if (colors.isDark) colors.bgElevated
                                else Color(0xFF1D1D1F)
                            )
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = message,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Replayable V2 Bevel Splash Overlay
            OscellionSplashOverlay(
                visible = showSplashReplay,
                runId = splashRunId,
                onDismiss = { showSplashReplay = false }
            )
        }
    }
}
