package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiStrings
import com.example.data.local.LinkedDeviceEntity
import com.example.data.local.PasskeyEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.CoralDanger
import java.util.UUID

@Composable
fun LinkedDevicesScreen(
    strings: UiStrings,
    devices: List<LinkedDeviceEntity>,
    passkeys: List<PasskeyEntity>,
    recoveryCodes: List<String>,
    onBack: () -> Unit,
    onAddDevice: (name: String, platform: String) -> Unit,
    onRevokeDevice: (LinkedDeviceEntity) -> Unit,
    onAddPasskey: (label: String, type: String) -> Unit,
    onRevokePasskey: (PasskeyEntity) -> Unit,
    onGenerateRecoveryCodes: () -> Unit,
) {
    var showPairDialog by remember { mutableStateOf(false) }
    var showPasskeyDialog by remember { mutableStateOf(false) }
    val pairingToken = remember(showPairDialog) { "digitalchat://pair/${UUID.randomUUID().toString().take(10)}" }

    SubScreenScaffold("${strings.linkedDevices} & Passkeys", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Multi-Device Sessions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Link Web, Desktop, or Tablet sessions using QR pairing. Revoking a device invalidates its refresh tokens on the Node.js server.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { showPairDialog = true }, modifier = Modifier.fillMaxWidth().testTag("link_device_btn")) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Link a Device (QR)")
                        }
                    }
                }
            }

            if (devices.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Devices,
                        title = "No secondary devices linked",
                        subtitle = "This phone is your primary local session.",
                    )
                }
            } else {
                items(devices, key = { it.id }) { dev ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(
                                when (dev.platform) {
                                    "Desktop" -> Icons.Rounded.Computer
                                    "Android Tablet" -> Icons.Rounded.TabletAndroid
                                    else -> Icons.Rounded.Language
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.deviceName, style = MaterialTheme.typography.titleSmall)
                                Text("${dev.platform} · ${dev.locationLabel} · ${formatTimeShort(dev.lastActiveAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!dev.isCurrent) {
                                IconButton(onClick = { onRevokeDevice(dev) }) {
                                    Icon(Icons.Rounded.Logout, contentDescription = "Revoke device", tint = CoralDanger)
                                }
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Passkeys (${passkeys.size})", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showPasskeyDialog = true }) { Text("+ Register Passkey") }
                }
            }
            if (passkeys.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text("No passkeys registered yet. Add a biometric or hardware key label for passwordless WebAuthn readiness.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
                    }
                }
            } else {
                items(passkeys, key = { it.id }) { pk ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pk.label, style = MaterialTheme.typography.titleSmall)
                                Text("${pk.authenticatorType} · ID: ${pk.fingerprintHash}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onRevokePasskey(pk) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete passkey", tint = CoralDanger)
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("2FA Recovery Codes", style = MaterialTheme.typography.titleMedium)
                        Text("Cryptographically generated one-time recovery codes using SecureRandom.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(onClick = onGenerateRecoveryCodes, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Security, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Generate 8 Recovery Codes")
                        }
                        if (recoveryCodes.isNotEmpty()) {
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    recoveryCodes.chunked(2).joinToString("\n") { it.joinToString("     ") },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPairDialog) {
        var devName by remember { mutableStateOf("Chrome Web Session") }
        var platform by remember { mutableStateOf("Web") }
        AlertDialog(
            onDismissRequest = { showPairDialog = false },
            title = { Text("Link New Device") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DeterministicQrCode(payload = pairingToken, size = 148.dp)
                    OutlinedTextField(value = devName, onValueChange = { devName = it }, label = { Text("Device Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Web", "Desktop", "Android Tablet").forEach { p ->
                            FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onAddDevice(devName.trim(), platform); showPairDialog = false }, enabled = devName.isNotBlank()) { Text("Link Device") }
            },
            dismissButton = { TextButton(onClick = { showPairDialog = false }) { Text(strings.cancel) } },
        )
    }

    if (showPasskeyDialog) {
        var label by remember { mutableStateOf("My Android Fingerprint") }
        var type by remember { mutableStateOf("Platform Biometric") }
        AlertDialog(
            onDismissRequest = { showPasskeyDialog = false },
            title = { Text("Register Passkey") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Passkey Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Platform Biometric", "Hardware Key").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onAddPasskey(label.trim(), type); showPasskeyDialog = false }, enabled = label.isNotBlank()) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showPasskeyDialog = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun HelpSupportScreen(
    strings: UiStrings,
    onBack: () -> Unit,
    onSubmitBugReport: (subject: String, details: String) -> Unit,
) {
    var bugSubject by remember { mutableStateOf("") }
    var bugDetails by remember { mutableStateOf("") }
    var expandedFaq by remember { mutableStateOf<Int?>(0) }

    val faqs = remember {
        listOf(
            "How does Offline Local Mode work?" to "Messages, contacts, polls, events, and business catalogs are stored locally in Room v3. When you configure your self-hosted Node.js + PostgreSQL server under Settings → Server Connection, requests sync with idempotency keys.",
            "Is Firebase or Google Play Services required?" to "No. Digital Chat uses Node.js + Express + Passport.js + PostgreSQL + Socket.IO + coturn WebRTC + optional UnifiedPush without Firebase, Firestore, Supabase, or FCM.",
            "Are messages End-to-End Encrypted?" to "Transport uses HTTPS/TLS when deployed behind your reverse proxy, and E2EE key bundles are scaffolded in PostgreSQL. True E2EE requires integrating and auditing a standard library such as libsignal before production claims.",
            "Can admins read restricted private chats?" to "Admin Console routes are RBAC-isolated for platform moderation, user suspension, reports triage, Passport provider configuration, and audit logs. Restricted chats disable forwarding, export, and AI helpers.",
        )
    }

    SubScreenScaffold("Help, Policies & Support", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { Text("Frequently Asked Questions", style = MaterialTheme.typography.titleMedium) }
            items(faqs.size) { idx ->
                val (q, a) = faqs[idx]
                Surface(
                    onClick = { expandedFaq = if (expandedFaq == idx) null else idx },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(q, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(if (expandedFaq == idx) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = "Toggle answer")
                        }
                        if (expandedFaq == idx) {
                            Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Report a Problem / Contact Support", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(value = bugSubject, onValueChange = { bugSubject = it }, label = { Text("Issue Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = bugDetails, onValueChange = { bugDetails = it }, label = { Text("Describe the issue (no secrets/passwords)") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                onSubmitBugReport(bugSubject.trim(), bugDetails.trim())
                                bugSubject = ""; bugDetails = ""
                            },
                            enabled = bugSubject.isNotBlank() && bugDetails.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Queue Support Report") }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Privacy Policy & Terms Summary", style = MaterialTheme.typography.titleSmall)
                        Text("• Data stays on your device or your own self-hosted PostgreSQL instance.", style = MaterialTheme.typography.bodySmall)
                        Text("• Zero broad storage permissions: Android Photo Picker is used for media.", style = MaterialTheme.typography.bodySmall)
                        Text("• AI helpers are strictly opt-in and disabled in restricted chats.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
