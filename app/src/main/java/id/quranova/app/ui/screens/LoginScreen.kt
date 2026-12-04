package id.quranova.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.quranova.app.R
import id.quranova.app.data.AuthRepository
import id.quranova.app.data.Profile
import id.quranova.app.ui.components.PrimaryButton
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.theme.LocalExtendedColors
import id.quranova.app.ui.theme.QTheme
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(onSignedIn: (Profile) -> Unit) {
    var register by remember { mutableStateOf(false) }
    var nim by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // Registrasi mahasiswa hanya perlu NIM + nama + kata sandi. Email login dibuat
    // otomatis dari NIM agar mahasiswa tidak perlu mengarang alamat email.
    var manualEmail by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val autoEmail = if (nim.isNotBlank()) "$nim@student.quranova.app" else ""
    val effectiveEmail = if (register && !manualEmail) autoEmail else email

    fun submit() {
        error = null
        if (effectiveEmail.isBlank() || password.isBlank()) {
            error = if (register && !manualEmail) "NIM dan kata sandi wajib diisi." else "Email dan kata sandi wajib diisi."
            return
        }
        if (register && (nim.isBlank() || name.isBlank())) {
            error = "NIM dan nama lengkap wajib diisi."
            return
        }
        if (register && manualEmail && (!email.contains("@") || !email.contains("."))) {
            error = "Format email tidak valid."
            return
        }
        busy = true
        scope.launch {
            val result = if (register) {
                AuthRepository.signUpStudent(nim, name, effectiveEmail, password)
            } else {
                AuthRepository.signIn(email, password)
            }
            busy = false
            result.onSuccess(onSignedIn).onFailure { error = it.message?.take(180) ?: "Gagal terhubung ke server." }
        }
    }

    QTheme {
        val cs = MaterialTheme.colorScheme
        val ext = LocalExtendedColors.current
        Surface(Modifier.fillMaxSize(), color = cs.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Brand Header dengan Logo Baru QURANOVA
                Surface(
                    modifier = Modifier.size(132.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_quranova_full),
                        contentDescription = "Logo QURANOVA",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (register) "Daftar Akun Mahasiswa" else "Selamat Datang",
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Sistem Mentoring Al-Qur'an Kampus",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))

                // Segmented Mode Switcher (Masuk / Daftar)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(cs.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AuthModeTab("Masuk", !register, Modifier.weight(1f)) { register = false; error = null }
                    AuthModeTab("Daftar", register, Modifier.weight(1f)) { register = true; error = null }
                }
                Spacer(Modifier.height(16.dp))

                QCard(padding = 20) {
                    if (register) {
                        AuthField(
                            label = "NIM",
                            value = nim,
                            onChange = { nim = it },
                            placeholder = "Contoh: 47124001",
                            keyboard = KeyboardType.Number,
                            leadingIcon = Icons.Rounded.Person,
                        )
                        Spacer(Modifier.height(12.dp))
                        AuthField(
                            label = "Nama lengkap",
                            value = name,
                            onChange = { name = it },
                            placeholder = "Sesuai data akademik",
                            leadingIcon = Icons.Rounded.Person,
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    if (register && !manualEmail) {
                        // Email dibuat otomatis dari NIM; tampilkan pratinjau sebagai info.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(cs.surfaceVariant)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Column {
                                Text(
                                    "Email login dibuat otomatis",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    autoEmail.ifBlank { "Isi NIM untuk melihat email" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (autoEmail.isBlank()) cs.onSurfaceVariant else cs.onSurface,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = { manualEmail = true; email = "" },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pakai email sendiri", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                        }
                        Spacer(Modifier.height(4.dp))
                    } else {
                        AuthField(
                            label = "Email",
                            value = email,
                            onChange = { email = it.trim() },
                            placeholder = "nama@kampus.ac.id",
                            keyboard = KeyboardType.Email,
                            leadingIcon = Icons.Rounded.Email,
                        )
                        if (register) {
                            Spacer(Modifier.height(4.dp))
                            TextButton(
                                onClick = { manualEmail = false; email = "" },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                            ) {
                                Text("Kembali ke email otomatis dari NIM", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    AuthField(
                        label = "Kata sandi",
                        value = password,
                        onChange = { password = it },
                        placeholder = "Minimal 6 karakter",
                        keyboard = KeyboardType.Password,
                        leadingIcon = Icons.Rounded.Lock,
                        password = true,
                        passwordVisible = passwordVisible,
                        onTogglePassword = { passwordVisible = !passwordVisible },
                    )

                    if (error != null) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .background(ext.statusRejected.container)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = error!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.statusRejected.onContainer,
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    PrimaryButton(
                        text = when {
                            busy -> "Memproses..."
                            register -> "Daftar sebagai mahasiswa"
                            else -> "Masuk"
                        },
                        onClick = { if (!busy) submit() },
                        enabled = !busy,
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (register) {
                        "Pendaftaran memakai NIM yang sudah di-whitelist dosen. Akun baru berperan mahasiswa; peran lain diatur admin."
                    } else {
                        "Gunakan email dan kata sandi akun QURANOVA Anda."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun AuthModeTab(text: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(MaterialTheme.shapes.small)
            .background(if (active) cs.surface else Color.Transparent)
            .then(
                if (active) Modifier.border(1.dp, cs.outlineVariant, MaterialTheme.shapes.small)
                else Modifier,
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (active) cs.primary else cs.onSurfaceVariant,
        )
    }
}

@Composable
private fun AuthField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    keyboard: KeyboardType = KeyboardType.Text,
    leadingIcon: ImageVector? = null,
    password: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = cs.onSurfaceVariant.copy(alpha = 0.65f)) },
        leadingIcon = if (leadingIcon != null) {
            {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else null,
        trailingIcon = if (password && onTogglePassword != null) {
            {
                TextButton(onClick = onTogglePassword) {
                    Text(
                        text = if (passwordVisible) "Tutup" else "Lihat",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                    )
                }
            }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (password && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = cs.surface,
            unfocusedContainerColor = cs.surface,
            focusedBorderColor = cs.primary,
            unfocusedBorderColor = cs.outline,
            focusedLabelColor = cs.primary,
            unfocusedLabelColor = cs.onSurfaceVariant,
            cursorColor = cs.primary,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
