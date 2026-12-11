package id.quranova.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.UserCheck
import id.quranova.app.ui.components.TintedIconBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.widget.Toast
import id.quranova.app.data.Group
import id.quranova.app.data.Live
import id.quranova.app.data.RepoWrite
import id.quranova.app.data.Sample
import id.quranova.app.data.Sync
import id.quranova.app.data.User
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.FilterChips
import id.quranova.app.ui.components.PageHead
import id.quranova.app.ui.components.PrimaryButton
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.QField
import id.quranova.app.ui.components.SecondaryButton
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.Q
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

@Composable
fun DosenKelasScreen(classShort: String) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Kelompok") }
    val pjByGroup = remember { mutableStateMapOf<String, String>().apply { Sample.groups.forEach { put(it.id, it.pj) } } }
    var pjPickerGroup by remember { mutableStateOf<Group?>(null) }
    var mentorPickerGroup by remember { mutableStateOf<Group?>(null) }
    var busy by remember { mutableStateOf(false) }
    var verifyAllBusy by remember { mutableStateOf(false) }
    var verifyAllDone by remember { mutableStateOf(0) }

    val allClasses = classShort == "Semua kelas"
    val scopedGroups = if (allClasses) Sample.groups
        else Sample.groups.filter { it.classCode.equals(classShort, ignoreCase = true) }
    val scopedWhitelist = if (allClasses) Sample.whitelist
        else Sample.whitelist.filter { it.classCode.equals(classShort, ignoreCase = true) }
    val scopedStudents = if (allClasses) Sample.students
        else Sample.students.filter { it.classCode.equals(classShort, ignoreCase = true) }
    val pending = scopedWhitelist.filter { !it.verified }

    PageHead(
        "Kelas & PJ",
        if (allClasses) "Semua kelas · ${scopedGroups.size} kelompok · verifikasi NIM"
        else "$classShort · ${scopedGroups.size} kelompok · verifikasi NIM",
    )
    Text(
        "Dosen menetapkan PJ tiap kelompok dan memverifikasi NIM yang mendaftar. Nilai tetap disahkan di menu Rekap nilai.",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )
    val cs = androidx.compose.material3.MaterialTheme.colorScheme

    if (pending.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        QCard(onClick = { tab = "Verifikasi NIM" }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TintedIconBox(Lucide.UserCheck)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${pending.size} NIM menunggu verifikasi",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Ketuk untuk verifikasi whitelist",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Lucide.ChevronRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    FilterChips(listOf("Kelompok", "Verifikasi NIM"), tab, { tab = it })
    Spacer(Modifier.height(6.dp))

    if (tab == "Kelompok") {
        scopedGroups.forEach { group ->
            val pj = pjByGroup[group.id] ?: group.pj
            val members = scopedStudents.filter { it.group == group.name }
            QCard(modifier = Modifier.padding(bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(group.name, fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text("${members.size} mahasiswa · ${group.mentor}", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(group.classCode.ifBlank { classShort }, Tone.NEUTRAL)
                }
                Spacer(Modifier.height(12.dp))
                DividerLine()
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PJ Kelas", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(pj, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        "Ubah",
                        fontSize = 12.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(vertical = 6.dp)
                            .clickable { pjPickerGroup = group },
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Pementor", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (group.mentor == "-") "Belum ditetapkan" else group.mentor,
                            fontSize = 14.sp,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        "Ubah",
                        fontSize = 12.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(vertical = 6.dp)
                            .clickable { mentorPickerGroup = group },
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Kontak Pementor", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(group.mentorPhone.ifBlank { "—" }, fontFamily = GeistMono, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Text(
            "Satu PJ per kelompok. PJ membantu Pementor mengoordinasi jadwal bimbingan dan kehadiran.",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        val doneCount = scopedWhitelist.count { it.verified }
        val verifiedCount = scopedWhitelist.count { it.verified }
        QCard(padding = 0) {
            Row(Modifier.fillMaxWidth()) {
                MiniStat("Terdaftar", "${scopedWhitelist.count { it.registered }}", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
                MiniStat("Menunggu", "${scopedWhitelist.size - verifiedCount}", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
                MiniStat("Diverifikasi", "$doneCount", Modifier.weight(1f))
            }
        }
        SectionHead("Menunggu verifikasi")
        if (pending.isEmpty()) {
            QCard { Text("Tidak ada NIM yang menunggu verifikasi.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            QCard(padding = 0) {
                Column {
                    pending.forEachIndexed { index, entry ->
                        if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                        val isDone = entry.verified
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.name, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${entry.nim} · ${entry.classCode} · ${entry.gender.label}",
                                    fontFamily = GeistMono,
                                    fontSize = 10.sp,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (isDone) {
                                StatusPill("Terverifikasi", Tone.POSITIVE)
                            } else {
                                Text(
                                    "Verifikasi",
                                    fontSize = 12.sp,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .clickable {
                                            val profile = Live.profile
                                            if (profile == null) {
                                                Toast.makeText(context, "Masuk sebagai Dosen untuk memverifikasi", Toast.LENGTH_LONG).show()
                                            } else if (!busy) {
                                                busy = true
                                                scope.launch {
                                                    RepoWrite.dosenVerifyWhitelist(entry.nim)
                                                        .onSuccess { Sync.refresh(profile) }
                                                        .onFailure {
                                                            Toast.makeText(context, it.message ?: "Gagal memverifikasi", Toast.LENGTH_LONG).show()
                                                        }
                                                    busy = false
                                                }
                                            }
                                        },
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (pending.isNotEmpty()) {
            PrimaryButton(
                text = if (verifyAllBusy) "Memverifikasi $verifyAllDone/${pending.size}…" else "Verifikasi semua (${pending.size})",
                enabled = !verifyAllBusy && !busy && Live.profile != null,
                onClick = {
                    val profile = Live.profile
                    if (profile == null) {
                        Toast.makeText(context, "Masuk sebagai Dosen untuk memverifikasi", Toast.LENGTH_LONG).show()
                    } else if (!verifyAllBusy && !busy) {
                        verifyAllBusy = true
                        verifyAllDone = 0
                        scope.launch {
                            val nims = pending.map { it.nim }
                            val results = nims.map { nim ->
                                async {
                                    verifyAllDone++
                                    RepoWrite.dosenVerifyWhitelist(nim)
                                }
                            }.awaitAll()
                            val failed = results.count { it.isFailure }
                            val lastError = results.lastOrNull { it.isFailure }?.exceptionOrNull()?.message
                            Sync.refresh(profile)
                            verifyAllBusy = false
                            Toast.makeText(
                                context,
                                if (failed == 0) {
                                    "${nims.size} NIM berhasil diverifikasi."
                                } else {
                                    "${nims.size - failed} NIM diverifikasi, $failed gagal. ${lastError ?: ""}"
                                },
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Verifikasi mencocokkan NIM dengan daftar resmi kelas. Setelah terverifikasi, akun mahasiswa aktif otomatis.",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    mentorPickerGroup?.let { group ->
        val groupId = group.id.toLongOrNull()
        val options = Sample.accounts.filter {
            it.role == id.quranova.app.data.Role.PEMENTOR && (it.gender == null || it.gender == group.gender)
        }
        AlertDialog(
            onDismissRequest = { if (!busy) mentorPickerGroup = null },
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Pilih Pementor ${group.name}", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface) },
            text = {
                Column {
                    if (options.isEmpty()) {
                        Text("Belum ada akun Pementor dengan gender yang sesuai.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    options.forEach { mentor ->
                        val active = group.mentor == mentor.name
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                                .background(if (active) androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant else androidx.compose.material3.MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                                .clickable {
                                    val profile = Live.profile
                                    val uid = mentor.id.toLongOrNull()
                                    if (profile == null || groupId == null || uid == null) {
                                        Toast.makeText(context, "Tidak bisa menetapkan Pementor saat ini", Toast.LENGTH_LONG).show()
                                    } else if (!busy) {
                                        busy = true
                                        scope.launch {
                                            RepoWrite.dosenSetMentor(groupId, uid)
                                                .onSuccess {
                                                    Sync.refresh(profile)
                                                    mentorPickerGroup = null
                                                    Toast.makeText(context, "${mentor.name} ditetapkan sebagai Pementor ${group.name}", Toast.LENGTH_LONG).show()
                                                }
                                                .onFailure {
                                                    Toast.makeText(context, it.message ?: "Gagal menetapkan Pementor", Toast.LENGTH_LONG).show()
                                                }
                                            busy = false
                                        }
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(mentor.name, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            if (active) StatusPill("Aktif", Tone.DATA)
                        }
                    }
                    if (group.mentor != "-") {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val profile = Live.profile
                                    if (profile == null || groupId == null) {
                                        Toast.makeText(context, "Tidak bisa melepas Pementor saat ini", Toast.LENGTH_LONG).show()
                                    } else if (!busy) {
                                        busy = true
                                        scope.launch {
                                            RepoWrite.dosenSetMentor(groupId, null)
                                                .onSuccess {
                                                    Sync.refresh(profile)
                                                    mentorPickerGroup = null
                                                }
                                                .onFailure {
                                                    Toast.makeText(context, it.message ?: "Gagal melepas Pementor", Toast.LENGTH_LONG).show()
                                                }
                                            busy = false
                                        }
                                    }
                                }
                                .padding(vertical = 8.dp),
                        ) {
                            Text("Lepas Pementor", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mentorPickerGroup = null }) {
                    Text("Tutup", fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
                }
            },
        )
    }

    pjPickerGroup?.let { group ->
        val groupId = group.id.toLongOrNull()
        val options = Sample.students.filter { it.group == group.name && it.registered }
        AlertDialog(
            onDismissRequest = { if (!busy) pjPickerGroup = null },
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Pilih PJ ${group.name}", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface) },
            text = {
                Column {
                    if (options.isEmpty()) {
                        Text("Belum ada mahasiswa terdaftar di kelompok ini.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    options.forEach { student ->
                        val active = (pjByGroup[group.id] ?: group.pj) == student.name
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                                .background(if (active) androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant else androidx.compose.material3.MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                                .clickable {
                                    val profile = Live.profile
                                    val uid = student.id.toLongOrNull()
                                    if (profile == null || groupId == null || uid == null) {
                                        Toast.makeText(context, "Tidak bisa menunjuk PJ saat ini", Toast.LENGTH_LONG).show()
                                    } else if (!busy) {
                                        busy = true
                                        scope.launch {
                                            RepoWrite.dosenSetPj(groupId, uid)
                                                .onSuccess {
                                                    pjByGroup[group.id] = student.name
                                                    Sync.refresh(profile)
                                                    pjPickerGroup = null
                                                }
                                                .onFailure {
                                                    Toast.makeText(context, it.message ?: "Gagal menunjuk PJ", Toast.LENGTH_LONG).show()
                                                }
                                            busy = false
                                        }
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(student.name, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            if (active) StatusPill("PJ", Tone.DATA)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pjPickerGroup = null }) {
                    Text("Tutup", fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
                }
            },
        )
    }
}

@Composable
fun MentorProfileDialog(user: User, group: Group, onClose: () -> Unit) {
    var phone by remember { mutableStateOf(group.mentorPhone) }
    var saved by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onClose) {
        androidx.compose.material3.Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.surface, shape = androidx.compose.material3.MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text(user.name, fontSize = 18.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text("${user.nimNip} · Pementor ${group.name}", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                QField(
                    label = "Nomor WhatsApp",
                    value = phone,
                    onValueChange = { phone = it; saved = false },
                    placeholder = "+62 812-…",
                    helper = "PJ memakai nomor ini untuk koordinasi jadwal bimbingan.",
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    if (saved) "Nomor tersimpan" else "Simpan nomor",
                    onClick = { saved = true },
                    enabled = phone.isNotBlank() && !saved,
                )
                if (saved) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill("Tersimpan", Tone.POSITIVE)
                }
                Spacer(Modifier.height(10.dp))
                SecondaryButton("Tutup", onClick = onClose)
            }
        }
    }
}
