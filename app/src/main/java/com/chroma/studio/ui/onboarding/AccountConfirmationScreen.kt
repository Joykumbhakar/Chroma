package com.chroma.studio.ui.onboarding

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.theme.LocalOscellionColors

/**
 * Screen 1 — Account Found Confirmation (Apple HIG).
 *
 * Implements Returning User confirmation flow:
 * - "Account Found" pill tag
 * - "Continue as $firstName?"
 * - Inset profile card with user avatar (real photo or MacOSGeometricAvatar) & verified seal
 * - Bottom dock with "Continue as $firstName" primary pill CTA & "Use a Different Account"
 */
@Composable
fun AccountConfirmationScreen(
    profile: UserProfile,
    email: String,
    isLoading: Boolean = false,
    onContinue: () -> Unit,
    onNotMine: () -> Unit
) {
    val appDark = LocalOscellionColors.current.isDark

    OscellionHigTheme(darkTheme = appDark) {
        val colors = OscellionHigTheme.colors
        val typography = OscellionHigTheme.typography
        val palette = MacAvatarPalettes[0]
        val fullName = profile.displayName.ifBlank { "Studio Creator" }
        val firstName = remember(fullName) {
            fullName.trim().substringBefore(" ").ifBlank { "Creator" }
        }
        val cleanHandle = profile.username.ifBlank { "creator" }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgGrouped)
                .statusBarsPadding()
        ) {
            OscellionOnboardingTopBar(
                stepIndex = null,
                onBack = onNotMine
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accentTint)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CheckCircleOutlineIcon(tint = colors.accent, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Account Found",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accent
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Continue as $firstName?",
                    style = typography.largeTitle.copy(fontSize = 27.sp),
                    color = colors.labelPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "We found a studio profile associated with your Google account.",
                    style = typography.subheadline,
                    color = colors.labelSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                Spacer(modifier = Modifier.height(28.dp))

                OscellionInsetGroup(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            if (profile.avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = profile.avatarUrl,
                                    contentDescription = fullName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                        .border(0.75.dp, colors.borderSubtle, CircleShape)
                                )
                            } else {
                                MacOSGeometricAvatar(
                                    palette = palette,
                                    size = 84.dp
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(25.dp)
                                    .clip(CircleShape)
                                    .background(colors.bgSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                VerifiedSealIcon(
                                    accentColor = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = fullName,
                            style = typography.title3,
                            color = colors.labelPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "@$cleanHandle",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.accent
                        )

                        if (email.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.fillTertiary)
                                    .padding(horizontal = 13.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                GoogleGIcon(modifier = Modifier.size(13.dp))
                                Text(
                                    text = email,
                                    style = typography.footnote,
                                    color = colors.labelSecondary
                                )
                            }
                        }
                    }
                }
            }

            OscellionBottomDock {
                OscellionPillPrimaryButton(
                    text = if (isLoading) "Signing in…" else "Continue as $firstName",
                    enabled = !isLoading,
                    isLoading = isLoading,
                    onClick = onContinue
                )
                OscellionPillPlainButton(
                    text = "Use a Different Account",
                    onClick = {
                        if (!isLoading) onNotMine()
                    }
                )
            }
        }
    }
}
