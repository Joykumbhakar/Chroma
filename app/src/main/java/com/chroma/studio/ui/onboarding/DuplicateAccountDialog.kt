package com.chroma.studio.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chroma.studio.ui.theme.LocalOscellionColors

/**
 * DuplicateAccountDialog — Screen 0 Apple HIG "Account Already Registered" iOS Bottom Sheet.
 *
 * Triggered when tapping Sign Up / Create Account with a Google email that already belongs
 * to an Oscellion Studio profile:
 * - Circular animated gradient NOTICE badge (tap to replay)
 * - Google email identity pill
 * - "Sign In" -> navigates to AccountConfirmationScreen (Screen 1)
 * - "Use Another Account" -> switches Google account
 * - "Cancel" -> returns to Welcome screen
 */
@Composable
fun DuplicateAccountDialog(
    email: String,
    onGoToLogin: () -> Unit,
    onUseDifferentAccount: () -> Unit,
    onDismiss: () -> Unit
) {
    val appDark = LocalOscellionColors.current.isDark
    var badgeReplayKey by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = appDark)

        OscellionHigTheme(darkTheme = appDark) {
            val colors = OscellionHigTheme.colors
            val typography = OscellionHigTheme.typography

            Box(modifier = Modifier.fillMaxSize()) {
                OscellionBottomSheetOverlay(
                    visible = true,
                    onDismiss = onDismiss
                ) {
                    Spacer(modifier = Modifier.height(6.dp))

                    CircularAnimatedGradientBadge(
                        variant = BadgeVariant.NOTICE,
                        replayKey = badgeReplayKey,
                        onClick = { badgeReplayKey++ }
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Account Already Registered",
                        style = typography.title3,
                        color = colors.labelPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This Google account is already connected to an Oscellion Studio profile. Sign in to continue or choose another account.",
                        fontSize = 14.5.sp,
                        lineHeight = 20.sp,
                        color = colors.labelSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )

                    if (email.isNotBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.fillTertiary)
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GoogleGIcon(modifier = Modifier.size(14.dp))
                            Text(
                                text = email,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.labelPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    OscellionPillPrimaryButton(
                        text = "Sign In",
                        onClick = onGoToLogin
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OscellionPillTonalButton(
                        text = "Use Another Account",
                        onClick = onUseDifferentAccount
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OscellionPillPlainButton(
                        text = "Cancel",
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}
