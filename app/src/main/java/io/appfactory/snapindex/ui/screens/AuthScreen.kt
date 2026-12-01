package io.appfactory.snapindex.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.platform.AuthProvider
import io.appfactory.snapindex.ui.theme.CardWhite
import io.appfactory.snapindex.ui.theme.ElectricIndigo
import io.appfactory.snapindex.ui.theme.HighlighterMint
import io.appfactory.snapindex.ui.theme.StampMonoStyle

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AuthScreen(
    uiState: AuthUiState,
    onContinueWithGoogle: () -> Unit,
    onSwitchMode: (createAccount: Boolean) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmitEmail: () -> Unit,
    onForgotPassword: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onContinueOffline)
    val isReauth = uiState.mode == AuthMode.REAUTH
    val isCreate = uiState.mode == AuthMode.CREATE_ACCOUNT

    Surface(
        modifier =
        modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true }
            .testTag("screen_auth"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AuthTopBar(isReauth = isReauth, onBack = onContinueOffline)
            AuthHeroCard(isReauth = isReauth, isCreate = isCreate)
            if (!isReauth) {
                AuthModeSelector(isCreate = isCreate, onSwitchMode = onSwitchMode)
            }
            if (!isReauth || uiState.reauthProvider == AuthProvider.GOOGLE_FIREBASE) {
                GooglePrimaryButton(
                    isLoading = uiState.isLoading,
                    label = if (isReauth) "Verify with Google" else "Continue with Google",
                    onClick = onContinueWithGoogle,
                )
            }
            if (!isReauth) {
                EditorialDividerLabel("OR CONTINUE WITH EMAIL")
            }
            AuthEmailFormCard(
                uiState = uiState,
                isReauth = isReauth,
                isCreate = isCreate,
                onDisplayNameChange = onDisplayNameChange,
                onEmailChange = onEmailChange,
                onPasswordChange = onPasswordChange,
                onTogglePasswordVisibility = onTogglePasswordVisibility,
                onSubmitEmail = onSubmitEmail,
                onForgotPassword = onForgotPassword,
            )
            uiState.errorMessage?.let { msg -> AuthFeedbackBanner(msg, isError = true) }
            uiState.infoMessage?.let { msg -> AuthFeedbackBanner(msg, isError = false) }
            OutlinedButton(
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_continue_offline"),
            ) {
                Text(
                    if (isReauth) "Cancel & Keep Account" else "Continue Without Account (Offline Mode)",
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                "Core OCR, search, smart entity pills & local backup stay 100% available offline without signing in.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AuthTopBar(isReauth: Boolean, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Return to Settings")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                if (isReauth) "SECURITY VERIFICATION" else "OPTIONAL CLOUD SYNC",
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                if (isReauth) "Verify Sign-In" else "SnapIndex Account",
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AuthHeroCard(isReauth: Boolean, isCreate: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(ElectricIndigo))
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SnapIndexAuthHeroIllustration(modifier = Modifier.size(88.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    when {
                        isReauth -> "Confirm before deleting"
                        isCreate -> "Back up your index deck"
                        else -> "Sync across your devices"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        isReauth ->
                            "Confirm your recent sign-in so SnapIndex can safely erase cloud backups and close " +
                                "your account."
                        else ->
                            "Optional cloud sync saves your OCR index metadata, smart tags, pins, and rules — " +
                                "raw screenshot photos never leave your phone."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SnapIndexAuthHeroIllustration(modifier: Modifier = Modifier) {
    val cardBg = MaterialTheme.colorScheme.background
    val rule = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        rotate(degrees = -7f, pivot = Offset(w * 0.45f, h * 0.5f)) {
            drawRoundRect(
                color = ElectricIndigo.copy(alpha = 0.22f),
                topLeft = Offset(w * 0.14f, h * 0.12f),
                size = Size(w * 0.66f, h * 0.72f),
                cornerRadius = CornerRadius(12f, 12f),
            )
        }
        rotate(degrees = 4f, pivot = Offset(w * 0.55f, h * 0.5f)) {
            drawRoundRect(
                color = HighlighterMint.copy(alpha = 0.28f),
                topLeft = Offset(w * 0.18f, h * 0.16f),
                size = Size(w * 0.66f, h * 0.72f),
                cornerRadius = CornerRadius(12f, 12f),
            )
        }
        drawRoundRect(
            color = cardBg,
            topLeft = Offset(w * 0.16f, h * 0.18f),
            size = Size(w * 0.68f, h * 0.68f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawRect(
            color = ElectricIndigo,
            topLeft = Offset(w * 0.16f, h * 0.18f),
            size = Size(w * 0.68f, h * 0.09f),
        )
        drawLine(
            color = rule,
            start = Offset(w * 0.24f, h * 0.42f),
            end = Offset(w * 0.76f, h * 0.42f),
            strokeWidth = 3f,
        )
        drawLine(
            color = rule,
            start = Offset(w * 0.24f, h * 0.56f),
            end = Offset(w * 0.64f, h * 0.56f),
            strokeWidth = 3f,
        )
        drawCircle(
            color = HighlighterMint,
            radius = w * 0.12f,
            center = Offset(w * 0.72f, h * 0.74f),
        )
    }
}

@Composable
private fun AuthModeSelector(isCreate: Boolean, onSwitchMode: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !isCreate,
            onClick = { onSwitchMode(false) },
            label = { Text("Sign In", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.testTag("tab_auth_signin"),
        )
        FilterChip(
            selected = isCreate,
            onClick = { onSwitchMode(true) },
            label = { Text("Create Account", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.testTag("tab_auth_signup"),
        )
    }
}

@Composable
private fun GooglePrimaryButton(isLoading: Boolean, label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = CardWhite),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("btn_google_signin"),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = CardWhite,
            )
            Spacer(Modifier.size(10.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EditorialDividerLabel(label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Text(label, style = StampMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun AuthEmailFormCard(
    uiState: AuthUiState,
    isReauth: Boolean,
    isCreate: Boolean,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmitEmail: () -> Unit,
    onForgotPassword: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isCreate) {
                OutlinedTextField(
                    value = uiState.displayName,
                    onValueChange = onDisplayNameChange,
                    label = { Text("Name (optional)") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().testTag("input_auth_name"),
                )
            }
            OutlinedTextField(
                value = uiState.email,
                onValueChange = onEmailChange,
                enabled = !isReauth,
                label = { Text("Email address") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions =
                KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth().testTag("input_auth_email"),
            )
            if (!isReauth || uiState.reauthProvider != AuthProvider.GOOGLE_FIREBASE) {
                PasswordOutlinedField(
                    uiState = uiState,
                    isCreate = isCreate,
                    isReauth = isReauth,
                    onPasswordChange = onPasswordChange,
                    onTogglePasswordVisibility = onTogglePasswordVisibility,
                    onSubmitEmail = onSubmitEmail,
                    onForgotPassword = onForgotPassword,
                )
            }
        }
    }
}

@Composable
private fun PasswordOutlinedField(
    uiState: AuthUiState,
    isCreate: Boolean,
    isReauth: Boolean,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmitEmail: () -> Unit,
    onForgotPassword: () -> Unit,
) {
    OutlinedTextField(
        value = uiState.password,
        onValueChange = onPasswordChange,
        label = { Text(if (isCreate) "Password (min 6 characters)" else "Password") },
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(
                onClick = onTogglePasswordVisibility,
                modifier = Modifier.testTag("btn_toggle_password"),
            ) {
                val toggleDesc =
                    if (uiState.isPasswordVisible) "Hide password" else "Show password"
                Icon(
                    if (uiState.isPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = toggleDesc,
                )
            }
        },
        visualTransformation =
        if (uiState.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        keyboardOptions =
        KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmitEmail() }),
        modifier = Modifier.fillMaxWidth().testTag("input_auth_password"),
    )
    if (!isCreate && !isReauth) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = onForgotPassword,
                enabled = !uiState.isLoading,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_forgot_password"),
            ) {
                Text("Forgot password?")
            }
        }
    }
    Button(
        onClick = onSubmitEmail,
        enabled = !uiState.isLoading,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_auth_submit"),
    ) {
        Text(
            when {
                isReauth -> "Verify & Permanently Delete"
                isCreate -> "Create Account"
                else -> "Sign In with Email"
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AuthFeedbackBanner(message: String, isError: Boolean) {
    val border = if (isError) MaterialTheme.colorScheme.error else HighlighterMint
    val container =
        if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    val textColor =
        if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, border),
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor,
            modifier = Modifier.padding(14.dp),
        )
    }
}
