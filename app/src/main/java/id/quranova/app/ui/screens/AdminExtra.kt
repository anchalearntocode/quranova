package id.quranova.app.ui.screens

import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import id.quranova.app.data.Gender
import id.quranova.app.data.Group
import id.quranova.app.data.Live
import id.quranova.app.data.Repo
import id.quranova.app.data.RepoWrite
import id.quranova.app.data.Role
import id.quranova.app.data.Sample
import id.quranova.app.data.Sync
import id.quranova.app.data.User
import id.quranova.app.data.WhitelistImport
import id.quranova.app.data.WhitelistInsert
import kotlinx.coroutines.launch
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.FilterChips
import id.quranova.app.ui.components.PageHead
import id.quranova.app.ui.components.PrimaryButton
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.QConfirmDialog
import id.quranova.app.ui.components.QSearchField
import id.quranova.app.ui.components.SecondaryButton
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.theme.Geist
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.Q
import id.quranova.app.ui.theme.QuranTextStyles

@Composable
fun AdminAccountsScreen() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val accounts = Sample.usersForAdmin
    var tab by remember { mutableStateOf("Semua") }
    var query by remember { mutableStateOf("") }
    var addOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<User?>(null) }
    var editBusy by remember { mutableStateOf(false) }
    var editError by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<User?>(null) }
    var deleteBusy by remember { mutableStateOf(false) }

    val list = accounts.filter { user ->
        val matchTab = when (tab) {
            "Dosen" -> user.role == Role.DOSEN
            "Pementor" -> user.role == Role.PEMENTOR
            "PJ" -> user.role == Role.PJ
            "Admin" -> user.role == Role.ADMIN
            else -> true
        }
        val matchQuery = query.isBlank() ||
            user.name.contains(query, ignoreCase = true) ||
            user.nimNip.contains(query, ignoreCase = true)
        matchTab && matchQuery
    }

    PageHead("Manajemen akun", "${accounts.size} akun aktif · peran diatur Admin")
    Text(
        "Admin membuat akun Dosen, Pementor, dan PJ. Akun mahasiswa lahir otomatis dari whitelist NIM.",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    Spacer(Modifier.height(14.dp))
    QCard(padding = 0) {
        Column {
            Row(Modifier.fillMaxWidth()) {
                MiniStat("Dosen", "${accounts.count { it.role == Role.DOSEN }}", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
                MiniStat("Pementor", "${accounts.count { it.role == Role.PEMENTOR }}", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
                MiniStat("PJ", "${accounts.count { it.role == Role.PJ }}", Modifier.weight(1f))
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    QSearchField(query, { query = it }, placeholder = "Cari nama atau NIP/NIM")
    Spacer(Modifier.height(8.dp))
    FilterChips(listOf("Semua", "Dosen", "Pementor", "PJ", "Admin"), tab, { tab = it })
    Spacer(Modifier.height(6.dp))

    SectionHead("Daftar akun · ${list.size}")
    QCard(padding = 0) {
        Column {
            list.forEachIndexed { index, user ->
                if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                AccountRow(
                    user = user,
                    onEdit = {
                        editError = null
                        editTarget = user
                    },
                    onDelete = { deleteTarget = user },
                )
            }
            if (list.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Tidak ada akun yang cocok.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    PrimaryButton("Tambah akun", onClick = { addOpen = true })
    Spacer(Modifier.height(8.dp))
    Text(
        "Hak akses mengikuti peran: hanya Dosen yang mengesahkan nilai, hanya Pementor yang menilai mentoring dan hafalan.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (addOpen) {
        AddAccountDialog(
            existing = accounts.map { it.nimNip }.toSet(),
            busy = busy,
            onClose = { if (!busy) addOpen = false },
            onSave = { name, identity, email, password, phone, role, gender ->
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Admin untuk menambah akun", Toast.LENGTH_LONG).show()
                } else {
                    busy = true
                    scope.launch {
                        RepoWrite.adminCreateAccount(
                            email = email,
                            password = password,
                            fullName = name,
                            role = role.name,
                            nimNip = identity.ifBlank { null },
                            phone = phone.ifBlank { null },
                            gender = gender?.name,
                        ).onSuccess {
                            Sync.refresh(profile)
                            addOpen = false
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal membuat akun", Toast.LENGTH_LONG).show()
                        }
                        busy = false
                    }
                }
            },
        )
    }

    editTarget?.let { user ->
        EditAccountDialog(
            user = user,
            busy = editBusy,
            error = editError,
            onClose = { if (!editBusy) editTarget = null },
            onSave = { name, identity, phone, gender, role ->
                val profile = Live.profile
                if (profile == null) {
                    editError = "Masuk sebagai Admin untuk mengubah akun"
                } else {
                    editBusy = true
                    editError = null
                    scope.launch {
                        RepoWrite.adminUpdateAccount(
                            userId = user.id.toLongOrNull() ?: 0L,
                            fullName = name,
                            nimNip = identity.ifBlank { null },
                            phone = phone.ifBlank { null },
                            gender = gender?.name,
                            role = role.name,
                        ).onSuccess {
                            Sync.refresh(profile)
                            editTarget = null
                        }.onFailure {
                            editError = it.message ?: "Gagal menyimpan perubahan"
                        }
                        editBusy = false
                    }
                }
            },
        )
    }

    deleteTarget?.let { user ->
        QConfirmDialog(
            title = "Hapus akun",
            body = "Hapus akun ${user.name} (${user.role.label})? Akun login dan datanya ikut terhapus dan tidak bisa dibatalkan. Jika akun masih terhubung ke kelas atau data lain, penghapusan akan ditolak.",
            confirm = "Hapus",
            danger = true,
            onDismiss = { if (!deleteBusy) deleteTarget = null },
            onConfirm = {
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Admin untuk menghapus akun", Toast.LENGTH_LONG).show()
                } else if (!deleteBusy) {
                    deleteBusy = true
                    scope.launch {
                        RepoWrite.adminDeleteAccount(user.id.toLongOrNull() ?: 0L).onSuccess {
                            Sync.refresh(profile)
                            deleteTarget = null
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal menghapus akun", Toast.LENGTH_LONG).show()
                            deleteTarget = null
                        }
                        deleteBusy = false
                    }
                }
            },
        )
    }
}

@Composable
private fun AccountRow(
    user: User,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(user.name, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                "${user.nimNip.ifBlank { "tanpa NIP/NIM" }} · ${user.phone.ifBlank { "nomor belum diisi" }}",
                fontSize = 11.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        StatusPill(
            user.role.label,
            if (user.role == Role.DOSEN) Tone.DATA else Tone.NEUTRAL,
        )
        Box {
            Box(
                Modifier.size(48.dp).clickable { expanded = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "Aksi untuk ${user.name}",
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("Edit", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        expanded = false
                        onEdit()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Hapus", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = androidx.compose.material3.MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        expanded = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun EditAccountDialog(
    user: User,
    busy: Boolean,
    error: String?,
    onClose: () -> Unit,
    onSave: (name: String, identity: String, phone: String, gender: Gender?, role: Role) -> Unit,
) {
    var name by remember { mutableStateOf(user.name) }
    var identity by remember { mutableStateOf(user.nimNip) }
    var phone by remember { mutableStateOf(user.phone) }
    var roleLabel by remember { mutableStateOf(user.role.label) }
    var genderLabel by remember { mutableStateOf(user.gender?.label ?: Gender.IKHWAN.label) }
    val role = Role.entries.first { it.label == roleLabel }
    val needsGender = role == Role.PEMENTOR || role == Role.PJ
    val valid = name.isNotBlank() && (!needsGender || genderLabel.isNotBlank())

    Dialog(onDismissRequest = { if (!busy) onClose() }) {
        androidx.compose.material3.Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.surface, shape = androidx.compose.material3.MaterialTheme.shapes.large) {
            Column(
                Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
            ) {
                Text("Edit akun", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text("Email login tidak dapat diubah di sini.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                AccountField("Nama lengkap", name, { name = it }, "Nama sesuai data kampus", Geist)
                Spacer(Modifier.height(10.dp))
                AccountField("NIP / NIM (opsional)", identity, { identity = it }, "1926… atau 47124…", GeistMono)
                Spacer(Modifier.height(10.dp))
                AccountField("Nomor WhatsApp", phone, { phone = it }, "+62 812-…", Geist)
                Spacer(Modifier.height(12.dp))
                Text("Peran", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(
                    Role.entries.filter { it != Role.MAHASISWA }.map { it.label },
                    roleLabel,
                    { roleLabel = it },
                )
                if (needsGender) {
                    Spacer(Modifier.height(12.dp))
                    Text("Gender", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    FilterChips(Gender.entries.map { it.label }, genderLabel, { genderLabel = it })
                }
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    if (busy) "Menyimpan…" else "Simpan perubahan",
                    onClick = {
                        onSave(
                            name.trim(),
                            identity.trim(),
                            phone.trim(),
                            if (needsGender) Gender.entries.first { it.label == genderLabel } else null,
                            role,
                        )
                    },
                    enabled = valid && !busy,
                )
            }
        }
    }
}

@Composable
private fun AddAccountDialog(
    existing: Set<String>,
    busy: Boolean,
    onClose: () -> Unit,
    onSave: (name: String, identity: String, email: String, password: String, phone: String, role: Role, gender: Gender?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var identity by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var genderLabel by remember { mutableStateOf(Gender.IKHWAN.label) }
    var roleLabel by remember { mutableStateOf(Role.PEMENTOR.label) }
    val role = Role.entries.first { it.label == roleLabel }
    val needsGender = role == Role.PEMENTOR || role == Role.PJ
    val duplicate = identity.isNotBlank() && identity in existing
    val emailOk = email.contains("@") && email.contains(".")
    val valid = name.isNotBlank() && emailOk && password.length >= 6 && !duplicate &&
        (!needsGender || genderLabel.isNotBlank())

    Dialog(onDismissRequest = { if (!busy) onClose() }) {
        androidx.compose.material3.Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.surface, shape = androidx.compose.material3.MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text("Tambah akun", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text("Akun langsung bisa login memakai email & kata sandi ini.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                AccountField("Nama lengkap", name, { name = it }, "Nama sesuai data kampus", Geist)
                Spacer(Modifier.height(10.dp))
                AccountField("NIP / NIM (opsional)", identity, { identity = it }, "1926… atau 47124…", GeistMono)
                Spacer(Modifier.height(10.dp))
                AccountField("Email", email, { email = it.trim() }, "nama@pnup.ac.id", Geist)
                Spacer(Modifier.height(10.dp))
                AccountField("Kata sandi", password, { password = it }, "minimal 6 karakter", Geist)
                Spacer(Modifier.height(10.dp))
                AccountField("Nomor WhatsApp", phone, { phone = it }, "+62 812-…", Geist)
                Spacer(Modifier.height(12.dp))
                Text("Peran", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(
                    Role.entries.filter { it != Role.MAHASISWA }.map { it.label },
                    roleLabel,
                    { roleLabel = it },
                )
                if (needsGender) {
                    Spacer(Modifier.height(12.dp))
                    Text("Gender", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    FilterChips(Gender.entries.map { it.label }, genderLabel, { genderLabel = it })
                }
                if (duplicate) {
                    Spacer(Modifier.height(8.dp))
                    Text("NIP / NIM sudah dipakai akun lain.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
                if (email.isNotBlank() && !emailOk) {
                    Spacer(Modifier.height(8.dp))
                    Text("Format email tidak valid.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    if (busy) "Menyimpan…" else "Simpan akun",
                    onClick = {
                        onSave(
                            name.trim(),
                            identity.trim(),
                            email.trim(),
                            password,
                            phone.trim(),
                            role,
                            if (needsGender) Gender.entries.first { it.label == genderLabel } else null,
                        )
                    },
                    enabled = valid && !busy,
                )
            }
        }
    }
}

@Composable
private fun AccountField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    family: FontFamily,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 13.dp),
        ) {
            if (value.isEmpty()) Text(placeholder, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = family, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(androidx.compose.material3.MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun AdminKelasScreen() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val classes = Sample.classes
    var addOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<id.quranova.app.data.ClassInfo?>(null) }
    var deleteBusy by remember { mutableStateOf(false) }
    var groupQuery by remember { mutableStateOf("") }
    var groupSort by remember { mutableStateOf("Kelas") }
    var editGroupTarget by remember { mutableStateOf<Group?>(null) }
    var editGroupBusy by remember { mutableStateOf(false) }
    var editGroupError by remember { mutableStateOf<String?>(null) }
    var deleteGroupTarget by remember { mutableStateOf<Group?>(null) }
    var deleteGroupBusy by remember { mutableStateOf(false) }
    val dosenOptions = Sample.accounts.filter { it.role == Role.DOSEN }

    PageHead("Manajemen kelas", "${classes.size} kelas · ${Sample.classInfo.year}")
    Text(
        "Satu kelas berisi dua kelompok bimbingan (Ikhwan dan Akhwat). Pementor dan PJ ditetapkan di dalam kelas.",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    SectionHead("Kelas aktif")
    classes.forEach { info ->
        QCard(modifier = Modifier.padding(bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(info.short, fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(2.dp))
                    Text("${info.name} · ${info.department}", fontSize = 12.sp, lineHeight = 17.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(info.code, fontFamily = GeistMono, fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text("2 kelompok", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(2.dp))
                    Text("${Sample.whitelist.count { it.classId == info.id }} mhs", fontFamily = GeistMono, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    if (info.combined) {
                        Spacer(Modifier.height(4.dp))
                        StatusPill("Gabungan", Tone.DATA)
                    }
                }
                ClassActions(
                    className = info.short,
                    onDelete = { deleteTarget = info },
                )
            }
            Spacer(Modifier.height(10.dp))
            DividerLine()
            Spacer(Modifier.height(8.dp))
            Text("Dosen pengampu · ${info.dosen}", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    SectionHead("Kelompok bimbingan")
    val groupFiltered = Sample.mentorGroups.filter { g ->
        groupQuery.isBlank() ||
            g.name.contains(groupQuery, ignoreCase = true) ||
            g.mentor.contains(groupQuery, ignoreCase = true) ||
            g.pj.contains(groupQuery, ignoreCase = true) ||
            g.classCode.contains(groupQuery, ignoreCase = true)
    }
    val groupSorted = when (groupSort) {
        "Nama" -> groupFiltered.sortedBy { it.name.lowercase() }
        "Anggota" -> groupFiltered.sortedByDescending { it.members }
        else -> groupFiltered.sortedWith(compareBy({ it.classCode.lowercase() }, { it.name.lowercase() }))
    }
    QSearchField(groupQuery, { groupQuery = it }, placeholder = "Cari kelompok, pementor, PJ, atau kelas")
    Spacer(Modifier.height(8.dp))
    FilterChips(listOf("Kelas", "Nama", "Anggota"), groupSort, { groupSort = it })
    Spacer(Modifier.height(8.dp))
    QCard(padding = 0) {
        Column {
            groupSorted.forEachIndexed { index, group ->
                if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                GroupRow(
                    group = group,
                    onEdit = {
                        editGroupError = null
                        editGroupTarget = group
                    },
                    onDelete = { deleteGroupTarget = group },
                )
            }
            if (groupSorted.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        if (Sample.mentorGroups.isEmpty()) {
                            "Belum ada kelompok bimbingan."
                        } else {
                            "Tidak ada kelompok yang cocok."
                        },
                        fontSize = 13.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Kelompok gabungan menyatukan mahasiswi lintas kelas. PJ ditetapkan Dosen di menu Kelas & PJ.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(Modifier.height(6.dp))
    PrimaryButton("Tambah kelas", onClick = { addOpen = true })
    Spacer(Modifier.height(8.dp))
    Text(
        "Kelas baru langsung tersedia untuk pemilihan Dosen dan whitelist NIM.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (addOpen) {
        AddClassDialog(
            existing = classes.map { it.short }.toSet(),
            dosenOptions = dosenOptions,
            busy = busy,
            onClose = { if (!busy) addOpen = false },
            onAddDosen = { name, email, nip, onAdded ->
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Admin untuk menambah dosen", Toast.LENGTH_LONG).show()
                } else {
                    busy = true
                    scope.launch {
                        RepoWrite.findUserConflicts(email, nip).onSuccess { (emailTaken, nipTaken) ->
                            if (emailTaken) {
                                Toast.makeText(context, "Email sudah dipakai.", Toast.LENGTH_LONG).show()
                            } else if (nipTaken) {
                                Toast.makeText(context, "NIP sudah dipakai.", Toast.LENGTH_LONG).show()
                            } else {
                                RepoWrite.adminCreateDosen(name, email, nip).onSuccess {
                                    Sync.refresh(profile)
                                    onAdded(name.trim())
                                    Toast.makeText(context, "Dosen ditambahkan.", Toast.LENGTH_SHORT).show()
                                }.onFailure {
                                    Toast.makeText(context, it.message ?: "Gagal menambah dosen", Toast.LENGTH_LONG).show()
                                }
                            }
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal memeriksa email/NIP", Toast.LENGTH_LONG).show()
                        }
                        busy = false
                    }
                }
            },
            onSave = { short, name, department, dosenId, combined, rows ->
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Admin untuk menambah kelas", Toast.LENGTH_LONG).show()
                    return@AddClassDialog
                }
                busy = true
                scope.launch {
                    var pendingClassId: Long? = null
                    val outcome = runCatching {
                        val classId = RepoWrite.adminCreateClass(
                            code = short,
                            name = name,
                            department = department,
                            year = Sample.classInfo.year,
                            dosenId = dosenId,
                            combined = combined,
                        ).getOrThrow()
                        pendingClassId = classId

                        val groups = Repo.groups()
                        val classGroups = groups.filter { it.classId == classId }
                        val ikhwan = classGroups.firstOrNull { it.gender == "IKHWAN" }
                        val akhwat = classGroups.firstOrNull { it.gender == "AKHWAT" }
                        if (ikhwan == null || akhwat == null) {
                            error("Kelompok Ikhwan/Akhwat tidak terbentuk untuk kelas $short.")
                        }
                        val genderToGroup = mapOf(
                            Gender.IKHWAN to ikhwan.id,
                            Gender.AKHWAT to akhwat.id,
                        )

                        RepoWrite.adminInsertWhitelistRows(
                            rows.map { r ->
                                WhitelistInsert(
                                    nim = r.nim,
                                    name = r.name,
                                    classId = classId,
                                    groupId = genderToGroup[r.gender],
                                    gender = r.gender.name,
                                    addedByUserId = profile.id,
                                )
                            },
                        ).getOrThrow()
                    }

                    outcome.onSuccess { inserted ->
                        Sync.refresh(profile)
                        addOpen = false
                        val ikhwanCount = rows.count { it.gender == Gender.IKHWAN }
                        val akhwatCount = rows.count { it.gender == Gender.AKHWAT }
                        Toast.makeText(
                            context,
                            "Kelas dibuat. ${rows.size} mahasiswa masuk whitelist: $ikhwanCount Ikhwan, $akhwatCount Akhwat.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }.onFailure { e ->
                        val msg = e.message ?: "Gagal membuat kelas"
                        val pending = pendingClassId
                        if (pending != null) {
                            Toast.makeText(
                                context,
                                "Kelas $short dibuat, tetapi whitelist belum lengkap. $msg Sisanya bisa ditambah lewat tab Whitelist.",
                                Toast.LENGTH_LONG,
                            ).show()
                        } else {
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                    busy = false
                }
            },
        )
    }

    deleteTarget?.let { info ->
        val whitelistCount = Sample.whitelist.count { it.classId == info.id }
        val registeredCount = Sample.whitelist.count { it.classId == info.id && it.registered }
        QConfirmDialog(
            title = "Hapus kelas ${info.short}",
            body = "Menghapus kelas ${info.short} (${info.code}) ikut menghapus ${whitelistCount} baris whitelist NIM" +
                (if (registeredCount > 0) " (${registeredCount} sudah terdaftar)" else "") +
                " beserta kelompok, jadwal, tugas, kuis, dan nilai kelas ini. Tindakan ini tidak bisa dibatalkan.",
            confirm = "Hapus kelas",
            danger = true,
            onDismiss = { if (!deleteBusy) deleteTarget = null },
            onConfirm = {
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Admin untuk menghapus kelas", Toast.LENGTH_LONG).show()
                } else if (!deleteBusy) {
                    deleteBusy = true
                    scope.launch {
                        RepoWrite.adminDeleteClass(info.id, info.code).onSuccess {
                            Sync.refresh(profile)
                            Toast.makeText(context, "Kelas ${info.short} dihapus.", Toast.LENGTH_LONG).show()
                            deleteTarget = null
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal menghapus kelas", Toast.LENGTH_LONG).show()
                            deleteTarget = null
                        }
                        deleteBusy = false
                    }
                }
            },
        )
    }

    editGroupTarget?.let { group ->
        EditGroupDialog(
            group = group,
            busy = editGroupBusy,
            error = editGroupError,
            onClose = { if (!editGroupBusy) editGroupTarget = null },
            onSave = { name, target, combined ->
                val profile = Live.profile
                if (profile == null) {
                    editGroupError = "Masuk sebagai Admin untuk mengubah kelompok"
                } else {
                    editGroupBusy = true
                    editGroupError = null
                    scope.launch {
                        RepoWrite.adminUpdateGroup(
                            groupId = group.id.toLongOrNull() ?: 0L,
                            groupName = name,
                            targetMeetings = target,
                            combined = combined,
                        ).onSuccess {
                            Sync.refresh(profile)
                            editGroupTarget = null
                        }.onFailure {
                            editGroupError = it.message ?: "Gagal menyimpan kelompok"
                        }
                        editGroupBusy = false
                    }
                }
            },
        )
    }

    deleteGroupTarget?.let { group ->
        QConfirmDialog(
            title = "Hapus kelompok ${group.name}",
            body = "Menghapus kelompok ${group.name} (${group.classCode}) pada kelasnya. " +
                "Data jadwal, materi, tugas, kuis, catatan hafalan, dan nilai kelompok ini ikut terhapus. " +
                "Mahasiswa pada whitelist kelompok ini dilepas dan perlu ditugaskan ulang. Tindakan ini tidak bisa dibatalkan.",
            confirm = "Hapus kelompok",
            danger = true,
            onDismiss = { if (!deleteGroupBusy) deleteGroupTarget = null },
            onConfirm = {
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Admin untuk menghapus kelompok", Toast.LENGTH_LONG).show()
                } else if (!deleteGroupBusy) {
                    deleteGroupBusy = true
                    scope.launch {
                        RepoWrite.adminDeleteGroup(group.id.toLongOrNull() ?: 0L).onSuccess {
                            Sync.refresh(profile)
                            Toast.makeText(context, "Kelompok ${group.name} dihapus.", Toast.LENGTH_LONG).show()
                            deleteGroupTarget = null
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal menghapus kelompok", Toast.LENGTH_LONG).show()
                            deleteGroupTarget = null
                        }
                        deleteGroupBusy = false
                    }
                }
            },
        )
    }
}

@Composable
private fun GroupRow(
    group: Group,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(group.name, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                "${group.members} mahasiswa · ${group.mentor}" + if (group.classCode.isNotBlank()) " · ${group.classCode}" else "",
                fontSize = 11.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text("PJ ${group.pj}", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        StatusPill(
            if (group.combined) "Gabungan" else "Reguler",
            if (group.combined) Tone.DATA else Tone.NEUTRAL,
        )
        Box {
            Box(
                Modifier.size(48.dp).clickable { expanded = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "Aksi untuk kelompok ${group.name}",
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("Edit", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        expanded = false
                        onEdit()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Hapus", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = androidx.compose.material3.MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        expanded = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun EditGroupDialog(
    group: Group,
    busy: Boolean,
    error: String?,
    onClose: () -> Unit,
    onSave: (name: String, target: Int, combined: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf(group.name) }
    var target by remember { mutableStateOf(group.target.toString()) }
    var combined by remember { mutableStateOf(group.combined) }
    val targetInt = target.trim().toIntOrNull()
    val valid = name.isNotBlank() && targetInt != null && targetInt > 0

    Dialog(onDismissRequest = { if (!busy) onClose() }) {
        androidx.compose.material3.Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.surface, shape = androidx.compose.material3.MaterialTheme.shapes.large) {
            Column(
                Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
            ) {
                Text("Edit kelompok", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Gender kelompok (${group.gender.label}) tetap; perubahan gender dilakukan lewat whitelist.",
                    fontSize = 12.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                AccountField("Nama kelompok", name, { name = it }, "Contoh: Ikhwan A-3E", Geist)
                Spacer(Modifier.height(10.dp))
                AccountField("Target pertemuan", target, { target = it.filter { c -> c.isDigit() } }, "16", GeistMono)
                Spacer(Modifier.height(12.dp))
                Text("Status kelompok", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(
                    options = listOf("Reguler", "Gabungan"),
                    selected = if (combined) "Gabungan" else "Reguler",
                    onSelect = { combined = it == "Gabungan" },
                )
                if (target.isNotBlank() && (targetInt == null || targetInt <= 0)) {
                    Spacer(Modifier.height(8.dp))
                    Text("Target pertemuan harus angka lebih dari 0.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    if (busy) "Menyimpan…" else "Simpan perubahan",
                    onClick = {
                        if (targetInt != null) onSave(name.trim(), targetInt, combined)
                    },
                    enabled = valid && !busy,
                )
            }
        }
    }
}

@Composable
private fun ClassActions(className: String, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier.size(48.dp).clickable { expanded = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.MoreVert,
                contentDescription = "Aksi untuk kelas $className",
                tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Hapus kelas", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = androidx.compose.material3.MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                onClick = {
                    expanded = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun AddClassDialog(
    existing: Set<String>,
    dosenOptions: List<User>,
    busy: Boolean,
    onClose: () -> Unit,
    onAddDosen: (name: String, email: String, nip: String, onAdded: (String) -> Unit) -> Unit,
    onSave: (short: String, name: String, department: String, dosenId: Long, combined: Boolean, rows: List<WhitelistImport.Row.Valid>) -> Unit,
) {
    var short by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var combined by remember { mutableStateOf(false) }
    var dosenLabel by remember { mutableStateOf(dosenOptions.firstOrNull()?.name ?: "") }
    val selectedDosen = dosenOptions.firstOrNull { it.name == dosenLabel }
    val duplicate = short in existing
    // Aplikasi ini hanya untuk mata kuliah mentoring, jadi nama kelas dibuat otomatis
    // dari kode kelas (mis. "A-3E" → "Agama Islam · A-3E") tanpa kolom mata kuliah.
    val className = if (short.isBlank()) "" else "Agama Islam · ${short.trim()}"

    var addDosenOpen by remember { mutableStateOf(false) }
    var parsed by remember { mutableStateOf<WhitelistImport.Result?>(null) }
    var fileError by remember { mutableStateOf<String?>(null) }
    var existingNims by remember { mutableStateOf<Set<String>>(emptySet()) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            fileError = null
            parsed = null
            existingNims = emptySet()
            val result = runCatching {
                val displayName = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
                } ?: "whitelist.csv"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Berkas tidak bisa dibaca")
                WhitelistImport.parse(displayName, bytes)
            }
            result.onSuccess { parsed = it }.onFailure { fileError = it.message ?: "Gagal membaca berkas" }
        }
    }

    LaunchedEffect(parsed) {
        val nims = parsed?.valid?.map { it.nim }.orEmpty()
        if (nims.isEmpty()) {
            existingNims = emptySet()
        } else {
            RepoWrite.findExistingNims(nims).onSuccess { existingNims = it }
                .onFailure { existingNims = emptySet() }
        }
    }

    val validRows = parsed?.valid.orEmpty()
    val rowsToInsert = validRows.filter { it.nim !in existingNims }
    val invalidRows = parsed?.invalid.orEmpty()
    val dupNims = validRows.filter { it.nim in existingNims }
    val ikhwanCount = rowsToInsert.count { it.gender == Gender.IKHWAN }
    val akhwatCount = rowsToInsert.count { it.gender == Gender.AKHWAT }
    val duplicateNimInFile = invalidRows.any { it.reason.contains("ganda di dalam file") }

    val classFieldsOk = short.isNotBlank() && department.isNotBlank() &&
        !duplicate && selectedDosen != null
    val whitelistOk = rowsToInsert.isNotEmpty()
    val valid = classFieldsOk && whitelistOk && !busy

    Dialog(onDismissRequest = { if (!busy) onClose() }) {
        androidx.compose.material3.Surface(
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            shape = androidx.compose.material3.MaterialTheme.shapes.large,
        ) {
            Column(
                Modifier
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
            ) {
                Text("Tambah kelas", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(12.dp))
                AccountField("Kode kelas", short, { short = it }, "Contoh: A-3E", GeistMono)
                Spacer(Modifier.height(10.dp))
                AccountField("Jurusan", department, { department = it }, "Jurusan A", Geist)
                Spacer(Modifier.height(12.dp))
                Text("Dosen pengampu", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                if (dosenOptions.isEmpty()) {
                    Text("Belum ada akun Dosen. Buat dulu di Manajemen akun.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            dosenOptions.forEach { d ->
                                DosenChip(d.name, selected = d.name == dosenLabel, onClick = { dosenLabel = d.name })
                            }
                            DosenChip("+ Tambah", selected = false, onClick = { addDosenOpen = true }, primary = true)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Tipe kelompok", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(
                    options = listOf("Reguler", "Gabungan lintas kelas"),
                    selected = if (combined) "Gabungan lintas kelas" else "Reguler",
                    onSelect = { label -> combined = label == "Gabungan lintas kelas" },
                )

                if (duplicate) {
                    Spacer(Modifier.height(8.dp))
                    Text("Kode kelas sudah dipakai.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }

                Spacer(Modifier.height(18.dp))
                DividerLine()
                Spacer(Modifier.height(14.dp))
                Text("Whitelist mahasiswa", fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Kolom file: nama, nim, gender. Nama kolom bebas urutan; pemisah koma atau titik koma. Baris judul boleh ada. NIM dibaca sebagai teks (nol di depan dipertahankan).",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SecondaryButton(
                        if (parsed == null) "Pilih file" else "Ganti file",
                        onClick = { picker.launch(arrayOf("text/csv", "text/comma-separated-values", "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) },
                        modifier = Modifier.width(150.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        parsed?.fileName ?: "CSV atau .xlsx",
                        fontSize = 12.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (fileError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(fileError.orEmpty(), fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }

                if (parsed != null) {
                    Spacer(Modifier.height(10.dp))
                    QCard(padding = 12) {
                        Column {
                            Text(
                                "Baris valid: ${validRows.size} · masalah: ${invalidRows.size} · dilewati (NIM sudah ada): ${dupNims.size}",
                                fontSize = 12.sp,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Masuk: $ikhwanCount Ikhwan · $akhwatCount Akhwat",
                                fontSize = 12.sp,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (validRows.isEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Tidak ada baris valid.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                            }
                            if (invalidRows.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("Baris bermasalah (tidak ikut disimpan):", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                invalidRows.take(6).forEach { row ->
                                    Text(row.reason, fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error, lineHeight = 15.sp)
                                }
                                if (invalidRows.size > 6) {
                                    Text("…dan ${invalidRows.size - 6} lainnya.", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (dupNims.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("NIM sudah ada di database (dilewati):", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text(dupNims.take(10).joinToString(", ") { it.nim }, fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error, lineHeight = 15.sp)
                                if (dupNims.size > 10) {
                                    Text("…dan ${dupNims.size - 10} lainnya.", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (rowsToInsert.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("Contoh baris masuk:", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                rowsToInsert.take(3).forEach { r ->
                                    Text("${r.nim} · ${r.name} · ${r.gender.label}", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, lineHeight = 15.sp)
                                }
                            }
                        }
                    }
                }
                if (parsed == null && fileError == null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Contoh format kolom: nama,nim,gender  →  Andi Saputra,TES0001,L",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Templat CSV: nama;nim;gender",
                        fontFamily = GeistMono,
                        fontSize = 11.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    )
                }
                if (!whitelistOk && parsed != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("Minimal 1 baris valid dibutuhkan untuk menyimpan kelas.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }

                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    if (busy) "Menyimpan…" else "Simpan kelas",
                    onClick = {
                        selectedDosen?.let { d ->
                            onSave(short.trim(), className, department.trim(), d.id.toLong(), combined, rowsToInsert)
                        }
                    },
                    enabled = valid,
                )
            }
        }
    }

    if (addDosenOpen) {
        AddDosenDialog(
            busy = busy,
            onClose = { if (!busy) addDosenOpen = false },
            onSave = { name, email, nip ->
                addDosenOpen = false
                onAddDosen(name, email, nip) { addedName -> dosenLabel = addedName }
            },
        )
    }
}

@Composable
private fun DosenChip(label: String, selected: Boolean, onClick: () -> Unit, primary: Boolean = false) {
    val cs = androidx.compose.material3.MaterialTheme.colorScheme
    Box(
        Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                when {
                    primary -> cs.primary
                    selected -> cs.primaryContainer
                    else -> cs.surface
                },
            )
            .border(
                1.dp,
                when {
                    primary -> cs.primary
                    selected -> cs.primary
                    else -> cs.outlineVariant
                },
                RoundedCornerShape(999.dp),
            )
            .clickable(enabled = true) { onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = when {
                primary -> cs.onPrimary
                selected -> cs.onPrimaryContainer
                else -> cs.onSurface
            },
            maxLines = 1,
        )
    }
}

@Composable
private fun AddDosenDialog(
    busy: Boolean,
    onClose: () -> Unit,
    onSave: (name: String, email: String, nip: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var nip by remember { mutableStateOf("") }
    val emailOk = email.contains("@") && email.contains(".")
    val valid = name.isNotBlank() && emailOk && !busy

    Dialog(onDismissRequest = { if (!busy) onClose() }) {
        androidx.compose.material3.Surface(
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            shape = androidx.compose.material3.MaterialTheme.shapes.large,
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("Tambah dosen", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Dosen baru belum bisa login sampai akunnya dibuat di dashboard dan dikaitkan. Aplikasi tidak menyimpan kata sandi.",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                AccountField("Nama lengkap", name, { name = it }, "Nama sesuai data kampus", Geist)
                Spacer(Modifier.height(10.dp))
                AccountField("Email", email, { email = it.trim() }, "nama@kampus.ac.id", Geist)
                Spacer(Modifier.height(10.dp))
                AccountField("NIP (opsional)", nip, { nip = it.trim() }, "1926…", GeistMono)
                if (email.isNotBlank() && !emailOk) {
                    Spacer(Modifier.height(8.dp))
                    Text("Format email tidak valid.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    if (busy) "Menyimpan…" else "Simpan dosen",
                    onClick = { onSave(name.trim(), email.trim(), nip.trim()) },
                    enabled = valid,
                )
            }
        }
    }
}

@Composable
fun AdminSurahScreen() {
    PageHead("Surah wajib", "25 surah · urutan 90–114 · ditetapkan Admin")
    Text(
        "Daftar ini dipakai seluruh kelas. Pementor menandai lulus atau perlu perbaikan per surah saat setoran.",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    SectionHead("Kurikulum hafalan")
    QCard(padding = 0) {
        Column {
            Sample.surahs.forEachIndexed { index, surah ->
                if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        surah.number.toString().padStart(2, '0'),
                        fontFamily = GeistMono,
                        fontSize = 11.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(28.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(surah.latin, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text("${surah.ayah} ayat", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(surah.arabic, style = QuranTextStyles.arabicSurahCompact, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Urutan surah tidak dapat diubah Pementor. Perubahan kurikulum berlaku untuk seluruh kelas pada semester berjalan.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
