package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ActiveRbacSession
import com.example.data.model.RbacPolicy
import com.example.data.model.RbacUserAccount
import com.example.data.model.UserRole
import com.example.data.security.PasswordValidationResult
import com.example.data.security.RbacSecurityManager
import com.example.ui.theme.MonoNumberStyle
import kotlinx.coroutines.delay

enum class RbacAuthTab(val label: String) {
    LOGIN("Login"),
    REGISTER("Daftar Warga"),
    FORGOT_PASSWORD("Lupa Password")
}

@Composable
fun RbacLoginRegisterDialog(
    users: List<RbacUserAccount>,
    activeSession: ActiveRbacSession,
    isBusy: Boolean,
    mustAuthenticate: Boolean,
    onLogin: (email: String, password: String, onSuccess: () -> Unit) -> Unit,
    onRegister: (fullName: String, email: String, password: String, onSuccess: () -> Unit) -> Unit,
    onRequestResetToken: (email: String, onTokenIssued: (plainToken: String, targetEmail: String) -> Unit) -> Unit,
    onCompleteReset: (email: String, token: String, newPassword: String, onSuccess: () -> Unit) -> Unit,
    onContinueAsGoogleOwner: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!mustAuthenticate) {
        BackHandler(enabled = !isBusy, onBack = onDismiss)
    }

    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(RbacAuthTab.LOGIN) }

    var emailInput by remember { mutableStateOf(activeSession.email) }
    var passwordInput by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }

    var regFullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var showRegPassword by remember { mutableStateOf(false) }

    var resetEmail by remember { mutableStateOf(activeSession.email) }
    var issuedTokenPreview by remember { mutableStateOf<String?>(null) }
    var resetTokenInput by remember { mutableStateOf("") }
    var resetNewPassword by remember { mutableStateOf("") }
    var showResetPassword by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val matchedLoginAccount = remember(users, emailInput) {
        val clean = emailInput.trim().lowercase()
        if (clean.isBlank()) null else users.firstOrNull { it.email.equals(clean, ignoreCase = true) }
    }
    val remainingLockSec = remember(matchedLoginAccount, nowMillis) {
        matchedLoginAccount?.let { RbacSecurityManager.remainingLockSeconds(it, nowMillis) } ?: 0L
    }

    Dialog(
        onDismissRequest = { if (!mustAuthenticate && !isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Autentikasi & Akses RBAC RT 02",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Enkripsi PBKDF2/Argon2 • JWT HS256 • Anti Brute-Force",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!mustAuthenticate) {
                        IconButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup")
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RbacAuthTab.entries.forEach { tab ->
                            FilterChip(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rbac_auth_tab_${tab.name.lowercase()}")
                            )
                        }
                    }

                    when (selectedTab) {
                        RbacAuthTab.LOGIN -> {
                            if (remainingLockSec > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        Column {
                                            Text(
                                                text = "Akun Terkunci Sementara (10 Menit)",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                            val m = remainingLockSec / 60L
                                            val s = remainingLockSec % 60L
                                            Text(
                                                text = "Terdeteksi 5x gagal login berturut-turut. Sisa waktu kunci: ${m}m ${s}d.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            } else if (matchedLoginAccount != null && matchedLoginAccount.failedLoginAttempts > 0) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Peringatan keamanan: ${matchedLoginAccount.failedLoginAttempts}/5 percobaan login gagal. Akun akan dikunci 10 menit pada kegagalan ke-5.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it.take(120) },
                                label = { Text("Email Akun") },
                                placeholder = { Text("nama@email.com") },
                                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rbac_login_email_input")
                            )

                            OutlinedTextField(
                                value = passwordInput,
                                onValueChange = { passwordInput = it.take(100) },
                                label = { Text("Password") },
                                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(onClick = { showLoginPassword = !showLoginPassword }, modifier = Modifier.size(48.dp)) {
                                        Icon(
                                            imageVector = if (showLoginPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (showLoginPassword) "Sembunyikan password" else "Tampilkan password"
                                        )
                                    }
                                },
                                visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rbac_login_password_input")
                            )

                            Button(
                                onClick = {
                                    onLogin(emailInput, passwordInput) {
                                        passwordInput = ""
                                    }
                                },
                                enabled = !isBusy && remainingLockSec == 0L && emailInput.isNotBlank() && passwordInput.isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("rbac_login_submit_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Masuk dengan Akun RBAC")
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = {
                                    resetEmail = emailInput
                                    selectedTab = RbacAuthTab.FORGOT_PASSWORD
                                }) {
                                    Text("Lupa Password?")
                                }
                                TextButton(onClick = { selectedTab = RbacAuthTab.REGISTER }) {
                                    Text("Daftar Warga Baru")
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            OutlinedButton(
                                onClick = onContinueAsGoogleOwner,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("rbac_google_owner_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Masuk sebagai Pemilik Google (Admin)")
                            }

                            if (users.any { it.isPrimaryOwner && it.passwordHash.isBlank() }) {
                                Text(
                                    text = "Catatan: Akun pemilik utama dapat mengatur password lokal melalui menu Profil & Ubah Password.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        RbacAuthTab.REGISTER -> {
                            val validation = remember(regPassword) {
                                RbacSecurityManager.validatePasswordComplexity(regPassword)
                            }
                            val passwordsMatch = regPassword.isNotEmpty() && regPassword == regConfirmPassword

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Pendaftaran mandiri otomatis diberikan role Viewer / User Biasa (akses baca info RT, bayar iuran, ajukan surat & pengaduan). Admin dapat meningkatkan role bila diperlukan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            OutlinedTextField(
                                value = regFullName,
                                onValueChange = { regFullName = it.take(120) },
                                label = { Text("Nama Lengkap Warga *") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rbac_reg_name_input")
                            )

                            OutlinedTextField(
                                value = regEmail,
                                onValueChange = { regEmail = it.take(120) },
                                label = { Text("Email Aktif *") },
                                placeholder = { Text("warga@email.com") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rbac_reg_email_input")
                            )

                            OutlinedTextField(
                                value = regPassword,
                                onValueChange = { regPassword = it.take(100) },
                                label = { Text("Password Baru *") },
                                trailingIcon = {
                                    IconButton(onClick = { showRegPassword = !showRegPassword }, modifier = Modifier.size(48.dp)) {
                                        Icon(
                                            imageVector = if (showRegPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Tampilkan password"
                                        )
                                    }
                                },
                                visualTransformation = if (showRegPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rbac_reg_password_input")
                            )

                            PasswordComplexityChecklist(validation = validation)

                            OutlinedTextField(
                                value = regConfirmPassword,
                                onValueChange = { regConfirmPassword = it.take(100) },
                                label = { Text("Konfirmasi Password *") },
                                isError = regConfirmPassword.isNotEmpty() && !passwordsMatch,
                                supportingText = if (regConfirmPassword.isNotEmpty() && !passwordsMatch) {
                                    { Text("Konfirmasi password tidak cocok.") }
                                } else null,
                                visualTransformation = if (showRegPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rbac_reg_confirm_input")
                            )

                            Button(
                                onClick = {
                                    onRegister(regFullName, regEmail, regPassword) {
                                        emailInput = regEmail.trim().lowercase()
                                        passwordInput = ""
                                        regFullName = ""
                                        regPassword = ""
                                        regConfirmPassword = ""
                                        selectedTab = RbacAuthTab.LOGIN
                                    }
                                },
                                enabled = !isBusy &&
                                    regFullName.isNotBlank() &&
                                    regEmail.contains("@") &&
                                    validation.isValid &&
                                    passwordsMatch,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("rbac_reg_submit_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Daftar Akun Warga")
                            }
                        }

                        RbacAuthTab.FORGOT_PASSWORD -> {
                            val resetValidation = remember(resetNewPassword) {
                                RbacSecurityManager.validatePasswordComplexity(resetNewPassword)
                            }

                            Text(
                                text = "1. Minta Token Reset (Berlaku 15 Menit)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = resetEmail,
                                onValueChange = { resetEmail = it.take(120) },
                                label = { Text("Email Terdaftar") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rbac_reset_email_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    onRequestResetToken(resetEmail) { plainToken, target ->
                                        issuedTokenPreview = plainToken
                                        resetTokenInput = plainToken
                                        resetEmail = target
                                    }
                                },
                                enabled = !isBusy && resetEmail.contains("@"),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("rbac_request_reset_token_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Kirim Token Reset ke Email")
                            }

                            issuedTokenPreview?.let { token ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Token Reset Password Diterbitkan (15 Menit)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "Kode Token: $token",
                                            style = MonoNumberStyle,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "Disimpan di Firestore dalam bentuk hash SHA-256 dan kedaluwarsa otomatis setelah 15 menit.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val mailIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "message/rfc822"
                                                    putExtra(Intent.EXTRA_EMAIL, arrayOf(resetEmail))
                                                    putExtra(Intent.EXTRA_SUBJECT, "Reset Password Akun Warga RT 02 RW 08")
                                                    putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "Kode token reset password Anda adalah: $token\nToken ini berlaku selama 15 menit."
                                                    )
                                                }
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(mailIntent, "Kirim Token via Email"))
                                                }
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Buka Aplikasi Email")
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "2. Verifikasi Token & Atur Password Baru",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = resetTokenInput,
                                onValueChange = { resetTokenInput = it.uppercase().take(24) },
                                label = { Text("Kode Token Reset") },
                                placeholder = { Text("Contoh: ABCDE-12345") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rbac_reset_token_input")
                            )
                            OutlinedTextField(
                                value = resetNewPassword,
                                onValueChange = { resetNewPassword = it.take(100) },
                                label = { Text("Password Baru") },
                                trailingIcon = {
                                    IconButton(onClick = { showResetPassword = !showResetPassword }, modifier = Modifier.size(48.dp)) {
                                        Icon(
                                            imageVector = if (showResetPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Tampilkan password"
                                        )
                                    }
                                },
                                visualTransformation = if (showResetPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("rbac_reset_new_password_input")
                            )
                            PasswordComplexityChecklist(validation = resetValidation)

                            Button(
                                onClick = {
                                    onCompleteReset(resetEmail, resetTokenInput, resetNewPassword) {
                                        emailInput = resetEmail
                                        issuedTokenPreview = null
                                        resetTokenInput = ""
                                        resetNewPassword = ""
                                        selectedTab = RbacAuthTab.LOGIN
                                    }
                                },
                                enabled = !isBusy &&
                                    resetEmail.contains("@") &&
                                    resetTokenInput.isNotBlank() &&
                                    resetValidation.isValid,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("rbac_complete_reset_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Simpan Password Baru")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RbacProfilePasswordDialog(
    session: ActiveRbacSession,
    account: RbacUserAccount?,
    isBusy: Boolean,
    onChangePassword: (oldPassword: String, newPassword: String, onSuccess: () -> Unit) -> Unit,
    onSwitchAccount: () -> Unit,
    onLogoutJwt: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = !isBusy, onBack = onDismiss)

    val needsOldPassword = account?.passwordHash?.isNotBlank() == true
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPasswords by remember { mutableStateOf(false) }

    val validation = remember(newPassword) {
        RbacSecurityManager.validatePasswordComplexity(newPassword)
    }
    val passwordsMatch = newPassword.isNotEmpty() && newPassword == confirmPassword
    val rolePermissions = remember(session.role) {
        RbacPolicy.permissionsFor(session.role).toList()
    }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Profil Pengguna & Keamanan Akun",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${session.fullName} • ${session.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 540.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Role Aktif: ${session.role.badgeLabel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = "JWT HS256",
                                        style = MonoNumberStyle,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = session.role.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (session.jti.isNotBlank()) {
                                Text(
                                    text = "Session JTI: ${session.jti.take(14)}...",
                                    style = MonoNumberStyle,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Hak Akses Aktif (${rolePermissions.size} Permissions):",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rolePermissions.forEach { perm ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = perm.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = if (needsOldPassword) "Ubah Password Akun" else "Atur Password Lokal Akun",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    if (needsOldPassword) {
                        OutlinedTextField(
                            value = oldPassword,
                            onValueChange = { oldPassword = it.take(100) },
                            label = { Text("Password Lama *") },
                            visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showPasswords = !showPasswords }, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        imageVector = if (showPasswords) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Tampilkan password"
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rbac_old_password_input")
                        )
                    } else {
                        Text(
                            text = "Akun Google pemilik belum memiliki password lokal. Buat password agar Anda juga bisa masuk via form Email & Password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it.take(100) },
                        label = { Text("Password Baru *") },
                        visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rbac_new_password_input")
                    )

                    PasswordComplexityChecklist(validation = validation)

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it.take(100) },
                        label = { Text("Konfirmasi Password Baru *") },
                        isError = confirmPassword.isNotEmpty() && !passwordsMatch,
                        supportingText = if (confirmPassword.isNotEmpty() && !passwordsMatch) {
                            { Text("Konfirmasi password tidak cocok.") }
                        } else null,
                        visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rbac_confirm_new_password_input")
                    )

                    Button(
                        onClick = {
                            onChangePassword(oldPassword, newPassword) {
                                oldPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                            }
                        },
                        enabled = !isBusy &&
                            (!needsOldPassword || oldPassword.isNotEmpty()) &&
                            validation.isValid &&
                            passwordsMatch,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("rbac_save_new_password_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (needsOldPassword) "Verifikasi & Ubah Password" else "Simpan Password Lokal")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSwitchAccount,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rbac_switch_account_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.SwitchAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ganti Akun", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onLogoutJwt,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rbac_logout_jwt_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Logout Sesi", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PasswordComplexityChecklist(
    validation: PasswordValidationResult
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kompleksitas Password",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${validation.scoreCount}/4 syarat",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (validation.isValid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinearProgressIndicator(
                progress = { validation.scoreCount / 4f },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = if (validation.isValid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
            ComplexityRuleRow("Minimal 8 karakter", validation.hasMinLength)
            ComplexityRuleRow("Huruf besar (A-Z)", validation.hasUppercase)
            ComplexityRuleRow("Huruf kecil (a-z)", validation.hasLowercase)
            ComplexityRuleRow("Angka (0-9)", validation.hasDigit)
        }
    }
}

@Composable
private fun ComplexityRuleRow(label: String, satisfied: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (satisfied) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (satisfied) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (satisfied) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
