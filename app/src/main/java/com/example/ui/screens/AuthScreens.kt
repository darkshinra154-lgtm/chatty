package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.UiStrings
import com.example.viewmodel.AuthUiState

@Composable
fun WelcomeScreen(
    strings: UiStrings,
    languageCode: String,
    onToggleLanguage: () -> Unit,
    onGetStarted: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_welcome_hero_1798238689090) else null
    val previewIcon = if (LocalInspectionMode.current) painterResource(R.drawable.digital_chat_icon_fg_1798238688208) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                AssistChip(
                    onClick = onToggleLanguage,
                    modifier = Modifier.testTag("welcome_lang_toggle"),
                    leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (languageCode == "ar") "English" else "العربية") },
                )
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            ) {
                AsyncImage(
                    model = R.drawable.img_welcome_hero_1798238689090,
                    contentDescription = strings.appName,
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(Modifier.height(24.dp))
            AsyncImage(
                model = R.drawable.digital_chat_icon_fg_1798238688208,
                contentDescription = strings.appName,
                placeholder = previewIcon,
                error = previewIcon,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(68.dp).clip(RoundedCornerShape(18.dp)),
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.tagline,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HighlightPill(Icons.Rounded.Security, "Passport.js")
                HighlightPill(Icons.Rounded.Storage, "PostgreSQL")
                HighlightPill(Icons.Rounded.Videocam, "WebRTC")
            }

            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onGetStarted,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("welcome_get_started"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.getStarted, style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("welcome_offline_btn"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.continueOffline, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HighlightPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    strings: UiStrings,
    serverUrl: String,
    authUi: AuthUiState,
    onBack: () -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onContinueOffline: (String, String) -> Unit,
    onUpdateServerUrl: (String) -> Unit,
) {
    BackHandler { onBack() }
    var isRegister by remember { mutableStateOf(false) }
    var authMethod by remember { mutableStateOf("PASSWORD") } // PASSWORD, OTP, MAGIC
    var displayName by remember { mutableStateOf("") }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var otpCountdown by remember { mutableIntStateOf(0) }
    var acceptedTerms by remember { mutableStateOf(true) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var methodInfo by remember { mutableStateOf<String?>(null) }
    var editableServer by remember(serverUrl) { mutableStateOf(serverUrl) }

    LaunchedEffect(otpCountdown) {
        if (otpCountdown > 0) {
            kotlinx.coroutines.delay(1000)
            otpCountdown--
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isRegister) strings.createAccount else strings.signIn) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isRegister,
                    onClick = { isRegister = false; methodInfo = null },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(strings.signIn) }
                SegmentedButton(
                    selected = isRegister,
                    onClick = { isRegister = true; authMethod = "PASSWORD"; methodInfo = null },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(strings.createAccount) }
            }

            if (!isRegister) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PASSWORD" to "Password", "OTP" to "OTP Code", "MAGIC" to "Magic Link").forEach { (id, label) ->
                        FilterChip(
                            selected = authMethod == id,
                            onClick = { authMethod = id; methodInfo = null },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            if (isRegister) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(strings.displayName) },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
                )
            }

            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text(strings.emailOrPhone) },
                supportingText = if (isRegister) {
                    { Text("Email, +E.164 phone, or @username (3–24 chars: letters, digits, _)") }
                } else null,
                leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("auth_identifier_input"),
            )

            if (authMethod == "PASSWORD" || isRegister) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(strings.password) },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
                )
            } else if (authMethod == "OTP") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text("6-Digit OTP") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("auth_otp_input"),
                    )
                    FilledTonalButton(
                        onClick = {
                            otpSent = true
                            otpCountdown = 60
                            methodInfo = "OTP request prepared for ${identifier.ifBlank { "your account" }}. Configure SMTP/SMS credentials in server/.env for live delivery."
                        },
                        enabled = identifier.isNotBlank() && otpCountdown == 0,
                    ) {
                        Text(if (otpCountdown > 0) "${otpCountdown}s" else if (otpSent) "Resend" else "Send OTP")
                    }
                }
            }

            if (isRegister) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(checked = acceptedTerms, onCheckedChange = { acceptedTerms = it })
                    Text(
                        "I accept the Terms of Use and Privacy Policy (zero-tracking self-hosted design).",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else if (authMethod == "PASSWORD") {
                TextButton(
                    onClick = { showForgotDialog = true },
                    modifier = Modifier.align(Alignment.End),
                ) { Text("Forgot password?") }
            }

            OutlinedTextField(
                value = editableServer,
                onValueChange = { editableServer = it },
                label = { Text("Node.js Server URL") },
                leadingIcon = { Icon(Icons.Rounded.Dns, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { onUpdateServerUrl(editableServer) }) {
                        Icon(Icons.Rounded.Check, contentDescription = "Apply server URL")
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            methodInfo?.let { info ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(info, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }

            if (authUi.error != null) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        authUi.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = {
                    onUpdateServerUrl(editableServer)
                    when {
                        isRegister -> onRegister(displayName, identifier, password)
                        authMethod == "OTP" -> methodInfo = "OTP verification endpoint: POST /api/v1/auth/otp/verify (requires live SMTP/SMS server)."
                        authMethod == "MAGIC" -> methodInfo = "Magic link endpoint: POST /api/v1/auth/otp/request (requires configured SMTP server in server/.env)."
                        else -> onLogin(identifier, password)
                    }
                },
                enabled = !authUi.isLoading && identifier.isNotBlank() && when {
                    isRegister -> acceptedTerms && password.length >= 6
                    authMethod == "OTP" -> otpCode.length == 6
                    authMethod == "MAGIC" -> identifier.contains("@")
                    else -> password.length >= 6
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_submit_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                if (authUi.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(
                        when {
                            isRegister -> strings.createAccount
                            authMethod == "OTP" -> "Verify OTP Code"
                            authMethod == "MAGIC" -> "Send Magic Link"
                            else -> strings.signIn
                        },
                    )
                }
            }

            OutlinedButton(
                onClick = { onContinueOffline(displayName.ifBlank { "Digital User" }, identifier.ifBlank { "local@digitalchat" }) },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auth_offline_button"),
            ) {
                Text(strings.continueOffline)
            }

            if (showForgotDialog) {
                var resetId by remember { mutableStateOf(identifier) }
                AlertDialog(
                    onDismissRequest = { showForgotDialog = false },
                    title = { Text("Reset Password") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Enter your email or username. When connected to your Node.js server with SMTP configured, a one-time reset token is sent and old sessions are revoked.", style = MaterialTheme.typography.bodySmall)
                            OutlinedTextField(value = resetId, onValueChange = { resetId = it }, label = { Text(strings.emailOrPhone) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            methodInfo = "Reset request noted for ${resetId.trim()}. Connect a live backend with SMTP to send the reset email."
                            showForgotDialog = false
                        }, enabled = resetId.isNotBlank()) { Text("Request Reset") }
                    },
                    dismissButton = { TextButton(onClick = { showForgotDialog = false }) { Text(strings.cancel) } },
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Passport.js Auth Providers", style = MaterialTheme.typography.titleSmall)
            Text(
                "Providers stay disabled until their OAuth/OIDC credentials are configured in server/.env or the Owner Console.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            authUi.providers.forEach { p ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(p.protocol, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (p.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
                        ) {
                            Text(
                                text = p.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (p.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
