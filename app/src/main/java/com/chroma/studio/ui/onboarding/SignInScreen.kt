package com.chroma.studio.ui.onboarding

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.R
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.SavedAccount
import com.chroma.studio.data.SavedAccountManager
import com.chroma.studio.ui.components.IosAvatarView
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Apple HIG Sign In Screen for Oscellion Studio.
 * Unified with OscellionHigTheme, OscellionInsetGroup, pill gradient CTAs, and native iOS reset sheet.
 */
@Composable
fun SignInScreen(
    onBack: () -> Unit,
    onLoginSuccess: () -> Unit,
    onCreateAccount: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onAppleSignIn: () -> Unit = {},
    appleLoading: Boolean = false,
    onExploreGuest: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    savedAccounts: List<SavedAccount> = emptyList(),
    googleLoading: Boolean = false,
    discoverRepo: DiscoverRepository? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val auth = remember { FirebaseAuth.getInstance() }
    val repo = remember(discoverRepo) { discoverRepo ?: DiscoverRepository() }
    val appDark = LocalOscellionColors.current.isDark

    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }

    var showForgotSheet by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var resetLoading by remember { mutableStateOf(false) }
    var resetSent by remember { mutableStateOf(false) }
    var resetError by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (showForgotSheet) {
            if (!resetLoading) showForgotSheet = false
        } else {
            onBack()
        }
    }

    fun performSignIn() {
        val cleanIdentifier = identifier.trim()
        if (cleanIdentifier.isBlank()) {
            loginError = "Please enter your handle or email."
            return
        }
        if (password.isBlank()) {
            loginError = "Please enter your password."
            return
        }

        scope.launch {
            isSigningIn = true
            loginError = null
            try {
                val normalized = cleanIdentifier.removePrefix("@").lowercase()
                val isEmailFormat = normalized.contains("@")
                val customEmail = "$normalized@oscellion.com"
                val remoteProfile = if (!isEmailFormat) repo.getUserByUsername(normalized) else null
                val resolvedEmail = when {
                    isEmailFormat -> normalized
                    remoteProfile != null && remoteProfile.customEmail.isNotBlank() -> remoteProfile.customEmail.lowercase()
                    else -> savedAccounts.find { it.username.equals(normalized, ignoreCase = true) }?.email ?: customEmail
                }

                val authResult = try {
                    auth.signInWithEmailAndPassword(resolvedEmail, password).await()
                } catch (e: Exception) {
                    if (!isEmailFormat && remoteProfile != null && remoteProfile.email.isNotBlank() && !remoteProfile.email.equals(resolvedEmail, ignoreCase = true)) {
                        auth.signInWithEmailAndPassword(remoteProfile.email.lowercase(), password).await()
                    } else {
                        throw e
                    }
                }
                val user = authResult.user ?: throw IllegalStateException("Authentication failed: No user returned")

                val profile = repo.getUserProfile(user.uid) ?: remoteProfile
                if (profile != null) {
                    SavedAccountManager.saveFromProfile(context, profile, resolvedEmail)
                } else {
                    SavedAccountManager.saveAccount(
                        context,
                        SavedAccount(
                            uid = user.uid,
                            username = normalized.substringBefore("@"),
                            displayName = normalized.substringBefore("@"),
                            email = resolvedEmail,
                            lastLoginMillis = System.currentTimeMillis()
                        )
                    )
                }

                Toast.makeText(context, "Welcome back, ${profile?.displayName ?: cleanIdentifier}!", Toast.LENGTH_SHORT).show()
                onLoginSuccess()
            } catch (_: FirebaseAuthInvalidCredentialsException) {
                loginError = "Incorrect password or credentials. Please try again."
            } catch (_: FirebaseAuthInvalidUserException) {
                loginError = "No account found with this handle or email."
            } catch (_: FirebaseNetworkException) {
                loginError = "Network error. Check your internet connection."
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: e.message ?: ""
                loginError = when {
                    msg.contains("password", ignoreCase = true) || msg.contains("credential", ignoreCase = true) ->
                        "Incorrect password. Please verify and try again."
                    msg.contains("no user", ignoreCase = true) || msg.contains("user-not-found", ignoreCase = true) ->
                        "Account not found. Tap Create a New Studio Account instead."
                    msg.contains("network", ignoreCase = true) ->
                        "Network connection failed. Check your internet connection."
                    else -> e.localizedMessage ?: "Sign in failed. Please check your credentials."
                }
            } finally {
                isSigningIn = false
            }
        }
    }

    OscellionHigTheme(darkTheme = appDark) {
        val colors = OscellionHigTheme.colors
        val typography = OscellionHigTheme.typography

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bgGrouped)
                .statusBarsPadding()
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                OscellionOnboardingTopBar(
                    stepIndex = null,
                    onBack = onBack
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Sign in",
                        style = typography.largeTitle,
                        color = colors.labelPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Sign in with your Oscellion handle, email, or connected account.",
                        style = typography.subheadline,
                        color = colors.labelSecondary
                    )

                    if (savedAccounts.isNotEmpty()) {
                        OscellionSectionHeader(title = "SAVED ACCOUNTS")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            savedAccounts.forEach { acc ->
                                val isSelected = identifier.equals(acc.username, ignoreCase = true) ||
                                    identifier.equals(acc.email, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) colors.accentTint else colors.bgSurface)
                                        .border(
                                            width = if (isSelected) 1.dp else 0.5.dp,
                                            color = if (isSelected) colors.accentBorder else colors.borderSubtle,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            identifier = acc.username.ifBlank { acc.email }
                                            loginError = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    IosAvatarView(
                                        name = acc.displayName.ifBlank { acc.username },
                                        avatarUrl = acc.avatarUrl,
                                        size = 28.dp,
                                        gender = acc.gender
                                    )
                                    Column {
                                        Text(
                                            text = acc.displayName.ifBlank { acc.username },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.labelPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "@${acc.username}",
                                            fontSize = 11.5.sp,
                                            color = if (isSelected) colors.accent else colors.labelSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OscellionSectionHeader(title = "CREDENTIALS")
                    OscellionInsetGroup {
                        OscellionLabeledInputRow(
                            label = "Account",
                            value = identifier,
                            onValueChange = {
                                identifier = it
                                loginError = null
                            },
                            placeholder = "@handle or email",
                            imeAction = ImeAction.Next,
                            onImeAction = { focus.moveFocus(FocusDirection.Down) }
                        )
                        OscellionHairlineDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Password",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.labelPrimary,
                                modifier = Modifier.width(68.dp)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (password.isEmpty()) {
                                    Text(
                                        text = "Required",
                                        style = typography.body,
                                        color = colors.labelTertiary
                                    )
                                }
                                BasicTextField(
                                    value = password,
                                    onValueChange = {
                                        password = it
                                        loginError = null
                                    },
                                    singleLine = true,
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    textStyle = typography.body.copy(color = colors.labelPrimary),
                                    cursorBrush = SolidColor(colors.accent),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focus.clearFocus()
                                            performSignIn()
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (password.isNotEmpty()) {
                                Text(
                                    text = if (passwordVisible) "Hide" else "Show",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accent,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { passwordVisible = !passwordVisible }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, end = 6.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "Forgot password?",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(role = Role.Button) {
                                    resetEmail = if (identifier.contains("@")) identifier.trim() else ""
                                    resetError = null
                                    resetSent = false
                                    showForgotSheet = true
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Divider
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 0.5.dp, color = colors.separator)
                        Text(
                            text = "or",
                            fontSize = 12.5.sp,
                            color = colors.labelTertiary
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 0.5.dp, color = colors.separator)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OscellionPillSurfaceButton(
                        text = if (googleLoading) "Connecting to Google…" else "Continue with Google",
                        enabled = !googleLoading && !isSigningIn,
                        isLoading = googleLoading,
                        onClick = onGoogleSignIn,
                        leadingIcon = { GoogleGIcon(modifier = Modifier.size(18.dp)) }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OscellionPillSurfaceButton(
                        text = if (appleLoading) "Connecting to Apple…" else "Continue with Apple",
                        enabled = !appleLoading && !isSigningIn,
                        isLoading = appleLoading,
                        onClick = onAppleSignIn,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_apple_logo),
                                contentDescription = "Apple",
                                tint = colors.labelPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OscellionPillPlainButton(
                        text = "Create a New Studio Account",
                        textColor = colors.accent,
                        onClick = onCreateAccount
                    )
                    OscellionPillPlainButton(
                        text = "Continue as Guest",
                        textColor = colors.labelSecondary,
                        onClick = onExploreGuest
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Terms & Privacy Policy",
                        fontSize = 12.sp,
                        color = colors.labelTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button, onClick = onOpenTerms)
                            .padding(vertical = 8.dp)
                    )
                }

                OscellionBottomDock {
                    AnimatedVisibility(
                        visible = loginError != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        loginError?.let { OscellionErrorBanner(message = it) }
                    }
                    OscellionPillPrimaryButton(
                        text = if (isSigningIn) "Signing In…" else "Sign In",
                        enabled = !isSigningIn && identifier.isNotBlank() && password.isNotBlank(),
                        isLoading = isSigningIn,
                        onClick = {
                            focus.clearFocus()
                            performSignIn()
                        }
                    )
                }
            }

            // Forgot Password iOS Bottom Sheet
            OscellionBottomSheetOverlay(
                visible = showForgotSheet,
                onDismiss = { if (!resetLoading) showForgotSheet = false }
            ) {
                Text(
                    text = "Reset Password",
                    style = typography.title3,
                    color = colors.labelPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Enter your email or @handle. We'll send a reset link to your registered address.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.labelSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                OscellionInsetGroup {
                    OscellionLabeledInputRow(
                        label = "Account",
                        value = resetEmail,
                        onValueChange = {
                            resetEmail = it.trim()
                            resetError = null
                        },
                        placeholder = "Email or @handle",
                        imeAction = ImeAction.Done,
                        onImeAction = { focus.clearFocus() }
                    )
                }

                if (resetError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OscellionErrorBanner(message = resetError!!)
                }

                if (resetSent) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.greenTint)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Reset link sent to $resetEmail. Check your inbox and spam folder.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.greenText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                OscellionPillPrimaryButton(
                    text = if (resetSent) "Done" else if (resetLoading) "Sending…" else "Send Reset Link",
                    enabled = !resetLoading,
                    isLoading = resetLoading,
                    onClick = {
                        if (resetSent) {
                            showForgotSheet = false
                            return@OscellionPillPrimaryButton
                        }
                        val targetInput = resetEmail.trim().removePrefix("@").lowercase()
                        if (targetInput.isBlank()) {
                            resetError = "Enter your @handle or email address."
                            return@OscellionPillPrimaryButton
                        }
                        scope.launch {
                            resetLoading = true
                            resetError = null
                            try {
                                val resolvedTarget = if (targetInput.contains("@")) {
                                    targetInput
                                } else {
                                    val prof = repo.getUserByUsername(targetInput)
                                    val recoveryEmail = prof?.email?.takeIf {
                                        it.contains("@") && !it.endsWith("@oscellion.com")
                                    } ?: prof?.customEmail?.takeIf { it.contains("@") }
                                    recoveryEmail ?: "$targetInput@oscellion.com"
                                }
                                auth.sendPasswordResetEmail(resolvedTarget).await()
                                resetEmail = resolvedTarget
                                resetSent = true
                            } catch (e: Exception) {
                                resetError = e.localizedMessage ?: "Failed to send reset email."
                            } finally {
                                resetLoading = false
                            }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                OscellionPillPlainButton(
                    text = "Cancel",
                    onClick = { if (!resetLoading) showForgotSheet = false }
                )
            }
        }
    }
}
