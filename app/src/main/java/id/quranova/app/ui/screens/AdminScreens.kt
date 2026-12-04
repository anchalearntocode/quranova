package id.quranova.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.widget.Toast
import id.quranova.app.data.Gender
import id.quranova.app.data.Live
import id.quranova.app.data.RepoWrite
import id.quranova.app.data.Role
import id.quranova.app.data.Sample
import id.quranova.app.data.Sync
import id.quranova.app.data.Weights
import id.quranova.app.data.WhitelistEntry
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
import kotlinx.coroutines.launch

@Composable
fun AdminOverviewScreen(
    onOpenWhitelist: () -> Unit,
    onOpenBobot: () -> Unit,
    onOpenAkun: () -> Unit,
    onOpenKelas: () -> Unit,
    onOpenSurah: () -> Unit,
) {
    val whitelist = Sample.whitelist
    val pending = whitelist.count { !it.registered }
    val mentorCount = Sample.accounts.count { it.role == Role.PEMENTOR }
    val dosenCount = Sample.accounts.count { it.role == Role.DOSEN }
    val managerCount = Sample.usersForAdmin.size
    val surahCount = Sample.surahs.size.takeIf { it > 0 } ?: 25
    val weights = Sample.weights ?: Weights()
    val approvedCount = Sample.approvedGrades.size

    PageHead("Ringkasan sistem", "KWU Mentoring · semester ${Sample.classInfo.year.ifBlank { "2026/2027" }}")
    Text(
        "$pending NIM whitelist belum registrasi · $approvedCount nilai akhir sudah disahkan Dosen.",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    Spacer(Modifier.height(14.dp))
    QCard(padding = 0) {
        Column {
            Row(Modifier.fillMaxWidth()) {
                MiniStat("Kelas aktif", "${Sample.classes.size}", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
                MiniStat("Mahasiswa", "${whitelist.count { it.registered }}", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
                MiniStat("Pementor", "$mentorCount", Modifier.weight(1f))
            }
            DividerLine()
            Row(Modifier.fillMaxWidth()) {
                MiniStat("Surah wajib", "$surahCount", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
                MiniStat("Belum registrasi", "$pending", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
                MiniStat("Bobot aktif", "v${Sample.weightVersion}", Modifier.weight(1f))
            }
        }
    }

    SectionHead("Periode berjalan")
    QCard {
        AdminRow("Total kelas", "${Sample.classes.size} kelas · ${Sample.groups.size} kelompok")
        AdminRow("Dosen pengampu", "$dosenCount dosen aktif")
        AdminRow("Pertemuan tercatat", "${Sample.classInfo.meetingNow} dari ${Sample.classInfo.meetingsTotal}")
        AdminRow("Basis data", "Supabase Live (otomatis)")
    }

    SectionHead("Master data")
    QCard(padding = 0) {
        Column {
            MasterRow("Whitelist NIM", "${whitelist.size} NIM · $pending belum", onClick = onOpenWhitelist)
            Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
            MasterRow("Manajemen akun", "$managerCount akun · Dosen, Pementor, PJ", onClick = onOpenAkun)
            Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
            MasterRow("Manajemen kelas", "${Sample.classes.size} kelas · ${Sample.groups.size} kelompok", onClick = onOpenKelas)
            Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
            MasterRow("Bobot penilaian", "v${Sample.weightVersion} · total ${weights.total}%", onClick = onOpenBobot)
            Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
            MasterRow("Surah wajib", "$surahCount surah · urutan 90–114", onClick = onOpenSurah)
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Perubahan bobot membuat versi baru. Nilai yang sudah disahkan tetap memakai versi saat pengesahan.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun AdminRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun BackupRow(label: String, size: String, isLatest: Boolean, onRestore: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontFamily = GeistMono, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(size, fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when {
            isLatest -> StatusPill("Terkini", Tone.POSITIVE)
            onRestore != null -> Text(
                "Pulihkan",
                fontSize = 12.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(vertical = 6.dp, horizontal = 4.dp)
                    .clickable { onRestore() },
            )
            else -> StatusPill("Arsip", Tone.NEUTRAL)
        }
    }
}

@Composable
private fun MasterRow(label: String, meta: String, onClick: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(meta, fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private const val WHITELIST_PREVIEW = 10

@Composable
fun AdminWhitelistScreen() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Semua") }
    var query by remember { mutableStateOf("") }
    var showAll by remember { mutableStateOf(false) }
    var addOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<WhitelistEntry?>(null) }
    var editBusy by remember { mutableStateOf(false) }
    var editError by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<WhitelistEntry?>(null) }
    var deleteBusy by remember { mutableStateOf(false) }

    val all = Sample.whitelist
    val pending = all.count { !it.registered }
    val list = all.filter { entry ->
        val matchTab = when (tab) {
            "Belum" -> !entry.registered
            "Terdaftar" -> entry.registered
            "PJ" -> entry.isPj
            else -> true
        }
        val matchQuery = query.isBlank() ||
            entry.name.contains(query, ignoreCase = true) ||
            entry.nim.contains(query)
        matchTab && matchQuery
    }
    val shown = if (showAll) list else list.take(WHITELIST_PREVIEW)

    PageHead("Whitelist NIM", "${Sample.classInfo.short} · ${all.size} NIM · $pending belum registrasi")
    Text(
        "Gender pada whitelist menentukan kelompok Ikhwan atau Akhwat saat registrasi.",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    Spacer(Modifier.height(14.dp))
    QCard(padding = 0) {
        Row(Modifier.fillMaxWidth()) {
            MiniStat("Terdaftar", "${all.count { it.registered }}", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
            MiniStat("Belum", "$pending", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
            MiniStat("PJ", "${all.count { it.isPj }}", Modifier.weight(1f))
        }
    }

    Spacer(Modifier.height(14.dp))
    QSearchField(query, { query = it; showAll = false }, placeholder = "Cari nama atau NIM")
    Spacer(Modifier.height(8.dp))
    FilterChips(listOf("Semua", "Belum", "Terdaftar", "PJ"), tab, { tab = it; showAll = false })
    Spacer(Modifier.height(6.dp))

    QCard(padding = 0) {
        Column {
            shown.forEachIndexed { index, entry ->
                if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                WhitelistRow(
                    entry = entry,
                    onEdit = {
                        editError = null
                        editTarget = entry
                    },
                    onDelete = {
                        if (entry.registered || entry.isPj) {
                            Toast.makeText(context, "Mahasiswa ini sudah terdaftar, tidak bisa dihapus dari sini", Toast.LENGTH_LONG).show()
                        } else {
                            deleteTarget = entry
                        }
                    },
                )
            }
            if (shown.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Tidak ada NIM yang cocok.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (list.size > WHITELIST_PREVIEW) {
        Spacer(Modifier.height(8.dp))
        Text(
            if (showAll) "Tampilkan lebih sedikit" else "Tampilkan semua (${list.size})",
            fontSize = 13.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { showAll = !showAll }.padding(vertical = 6.dp),
        )
    }
    Spacer(Modifier.height(14.dp))
    PrimaryButton("Tambah NIM", onClick = { addOpen = true })
    Spacer(Modifier.height(8.dp))
    Text(
        "NIM harus 8 digit dan belum terdaftar. PJ ditetapkan Dosen di menu Kelas & PJ.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (addOpen) {
        AddNimDialog(
            existing = all.map { it.nim }.toSet(),
            busy = busy,
            onClose = { if (!busy) addOpen = false },
            onSave = { nim, name, gender, classCode, groupName ->
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Admin untuk menambah NIM", Toast.LENGTH_LONG).show()
                } else {
                    busy = true
                    scope.launch {
                        RepoWrite.adminAddWhitelist(
                            nim = nim,
                            name = name,
                            classCode = classCode,
                            gender = gender.name,
                            groupName = groupName,
                        ).onSuccess {
                            Sync.refresh(profile)
                            addOpen = false
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal menambah NIM", Toast.LENGTH_LONG).show()
                        }
                        busy = false
                    }
                }
            },
        )
    }

    editTarget?.let { entry ->
        EditNimDialog(
            entry = entry,
            existing = all.map { it.nim }.toSet(),
            busy = editBusy,
            error = editError,
            onClose = { if (!editBusy) editTarget = null },
            onSave = { newNim, newName, newGender ->
                val profile = Live.profile
                if (profile == null) {
                    editError = "Masuk sebagai Admin untuk mengubah NIM"
                } else {
                    editBusy = true
                    editError = null
                    scope.launch {
                        val canChange = !entry.registered && !entry.isPj
                        try {
                            var groupId: Long? = null
                            if (canChange && newGender != entry.gender) {
                                val cid = entry.classId
                                    ?: error("Kelas baris ini tidak diketahui, perubahan dibatalkan.")
                                groupId = RepoWrite.groupIdForGender(cid, newGender.name).getOrThrow()
                                    ?: error("Kelompok ${newGender.label} untuk kelas ini tidak ditemukan. Perubahan dibatalkan.")
                            }
                            if (canChange && newNim.trim() != entry.nim) {
                                val clash = RepoWrite.findExistingNims(listOf(newNim.trim())).getOrThrow()
                                if (clash.isNotEmpty()) error("NIM ${newNim.trim()} sudah dipakai baris lain.")
                            }
                            RepoWrite.adminUpdateWhitelist(
                                oldNim = entry.nim,
                                newNim = newNim,
                                name = newName,
                                gender = newGender.name,
                                newGroupId = groupId,
                                canChangeIdentity = canChange,
                            ).getOrThrow()
                            Sync.refresh(profile)
                            editTarget = null
                        } catch (e: Exception) {
                            editError = e.message ?: "Gagal menyimpan perubahan"
                        } finally {
                            editBusy = false
                        }
                    }
                }
            },
        )
    }

    deleteTarget?.let { entry ->
        QConfirmDialog(
            title = "Hapus NIM",
            body = "Hapus ${entry.name} (${entry.nim}) dari whitelist? Tindakan ini tidak bisa dibatalkan.",
            confirm = "Hapus",
            danger = true,
            onDismiss = { if (!deleteBusy) deleteTarget = null },
            onConfirm = {
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Admin untuk menghapus NIM", Toast.LENGTH_LONG).show()
                } else if (!deleteBusy) {
                    deleteBusy = true
                    scope.launch {
                        RepoWrite.adminDeleteWhitelist(entry.nim).onSuccess {
                            Sync.refresh(profile)
                            deleteTarget = null
                        }.onFailure { e ->
                            val msg = e.message.orEmpty()
                            val friendly = if (msg.contains("23503") || msg.contains("foreign key", ignoreCase = true)) {
                                "NIM ini masih dipakai data lain, tidak bisa dihapus."
                            } else {
                                msg.ifBlank { "Gagal menghapus NIM" }
                            }
                            Toast.makeText(context, friendly, Toast.LENGTH_LONG).show()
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
private fun WhitelistRow(
    entry: WhitelistEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.name, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (entry.isPj) {
                    Spacer(Modifier.width(6.dp))
                    StatusPill("PJ", Tone.DATA)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "${entry.nim} · ${entry.classCode} · ${entry.groupName ?: entry.gender.label}",
                fontFamily = GeistMono,
                fontSize = 10.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        StatusPill(if (entry.registered) "Terdaftar" else "Belum", if (entry.registered) Tone.POSITIVE else Tone.NEUTRAL)
        Box {
            Box(
                Modifier
                    .size(48.dp)
                    .clickable { expanded = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "Aksi untuk ${entry.name}",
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
private fun EditNimDialog(
    entry: WhitelistEntry,
    existing: Set<String>,
    busy: Boolean,
    error: String?,
    onClose: () -> Unit,
    onSave: (nim: String, name: String, gender: Gender) -> Unit,
) {
    val identityLocked = entry.registered || entry.isPj
    var name by remember { mutableStateOf(entry.name) }
    var nim by remember { mutableStateOf(entry.nim) }
    var gender by remember { mutableStateOf(entry.gender) }
    val duplicate = !identityLocked && nim != entry.nim && nim in existing
    val valid = name.isNotBlank() && (identityLocked || nim.isNotBlank()) && !duplicate

    Dialog(onDismissRequest = { if (!busy) onClose() }) {
        androidx.compose.material3.Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.surface, shape = androidx.compose.material3.MaterialTheme.shapes.large) {
            Column(
                Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
            ) {
                Text("Edit whitelist NIM", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(12.dp))
                Field("Nama lengkap", name, { name = it }, "Nama sesuai SIAKAD", Geist)
                Spacer(Modifier.height(10.dp))
                if (identityLocked) {
                    Column(Modifier.fillMaxWidth()) {
                        Text("NIM", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 13.dp),
                        ) {
                            Text(nim, fontFamily = GeistMono, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    Field("NIM", nim, { nim = it }, "NIM", GeistMono)
                }
                if (identityLocked) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (entry.isPj) "Baris PJ: hanya nama yang bisa diubah." else "Mahasiswa ini sudah terdaftar: NIM dan gender terkunci.",
                        fontSize = 11.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("Kelompok gender", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                if (identityLocked) {
                    Box(
                        Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(gender.label, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    FilterChips(Gender.entries.map { it.label }, gender.label, { label ->
                        gender = Gender.entries.first { it.label == label }
                    })
                }
                if (duplicate) {
                    Spacer(Modifier.height(8.dp))
                    Text("NIM sudah ada di whitelist.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    if (busy) "Menyimpan…" else "Simpan",
                    onClick = { onSave(nim, name.trim(), gender) },
                    enabled = valid && !busy,
                )
            }
        }
    }
}

@Composable
private fun AddNimDialog(
    existing: Set<String>,
    busy: Boolean,
    onClose: () -> Unit,
    onSave: (nim: String, name: String, gender: Gender, classCode: String, groupName: String?) -> Unit,
) {
    var nim by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(Gender.IKHWAN) }
    var classCode by remember { mutableStateOf(Sample.classes.firstOrNull()?.code ?: "") }
    var groupName by remember { mutableStateOf<String?>(null) }
    val duplicate = nim in existing
    val valid = nim.length == 8 && nim.all { it.isDigit() } && name.isNotBlank() && !duplicate && classCode.isNotBlank()

    Dialog(onDismissRequest = { if (!busy) onClose() }) {
        androidx.compose.material3.Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.surface, shape = androidx.compose.material3.MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text("Tambah NIM whitelist", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(12.dp))
                Field("NIM", nim, { nim = it.filter { c -> c.isDigit() }.take(8) }, "47124xxx", GeistMono)
                Spacer(Modifier.height(10.dp))
                Field("Nama lengkap", name, { name = it }, "Nama sesuai SIAKAD", Geist)
                Spacer(Modifier.height(12.dp))
                Text("Kelas", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(
                    Sample.classes.map { it.short },
                    Sample.classes.firstOrNull { it.code == classCode }?.short ?: "",
                    { label ->
                        Sample.classes.firstOrNull { it.short == label }?.let {
                            classCode = it.code
                            groupName = null
                        }
                    },
                )
                Spacer(Modifier.height(12.dp))
                Text("Kelompok gender", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(Gender.entries.map { it.label }, gender.label, { label ->
                    gender = Gender.entries.first { it.label == label }
                    groupName = null
                })
                Spacer(Modifier.height(12.dp))
                Text("Kelompok mentoring (opsional)", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                val groupChoices = Sample.groups
                    .filter { g -> g.gender == gender && g.classCode == classCode }
                FilterChips(
                    options = listOf("Ikuti gender") + groupChoices.map { it.name },
                    selected = groupName ?: "Ikuti gender",
                    onSelect = { label -> groupName = if (label == "Ikuti gender") null else label },
                )
                if (duplicate) {
                    Spacer(Modifier.height(8.dp))
                    Text("NIM sudah ada di whitelist.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    if (busy) "Menyimpan…" else "Tambah",
                    onClick = { onSave(nim, name.trim(), gender, classCode, groupName) },
                    enabled = valid && !busy,
                )
            }
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    family: androidx.compose.ui.text.font.FontFamily,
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
