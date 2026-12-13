package id.quranova.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Lucide
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.quranova.app.data.Assignment
import id.quranova.app.data.Live
import id.quranova.app.data.Material
import id.quranova.app.data.Memorization
import id.quranova.app.data.MemorizationStatus
import id.quranova.app.data.PendingSetoran
import id.quranova.app.data.Progress
import id.quranova.app.data.Repo
import id.quranova.app.data.RepoWrite
import id.quranova.app.data.Sample
import id.quranova.app.data.Surah
import id.quranova.app.data.Sync
import id.quranova.app.data.friendlyMessage
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.EmptyFrame
import id.quranova.app.ui.components.FilterChips
import id.quranova.app.ui.components.PageHead
import id.quranova.app.ui.components.PrimaryButton
import id.quranova.app.ui.components.ProgressTrack
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.QConfirmDialog
import id.quranova.app.ui.components.SecondaryButton
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.SurahRow
import id.quranova.app.ui.components.SurahRowData
import id.quranova.app.ui.components.TextAction
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.components.fmtScore
import id.quranova.app.ui.theme.Geist
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.LocalExtendedColors
import id.quranova.app.ui.theme.Q
import id.quranova.app.ui.theme.QuranTextStyles
import kotlinx.coroutines.launch

private fun defaultMemorizations(passed: Int): List<Memorization> = Sample.surahs.mapIndexed { index, surah ->
    when {
        index < passed -> Memorization(surah.number, MemorizationStatus.LULUS, (87 + index % 3).toDouble())
        index == passed -> Memorization(
            surah.number,
            MemorizationStatus.PERLU_PERBAIKAN,
            74.0,
            "Perlu diulang pada ayat pertengahan.",
        )
        else -> Memorization(surah.number, MemorizationStatus.BELUM_SETOR)
    }
}

@Composable
fun MentorHafalanScreen(groupName: String) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val list = Sample.progress
    if (list.isEmpty()) {
        PageHead("Setoran hafalan", groupName)
        Spacer(Modifier.height(10.dp))
        Text("Belum ada mahasiswa terdaftar di kelompok ini.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    var selectedId by remember(list) { mutableStateOf(list.first().student.id) }
    val records = remember { mutableStateMapOf<String, List<Memorization>>() }
    val summaryNotes = remember { mutableStateMapOf<String, String>() }
    var saved by remember { mutableStateOf(false) }
    var openNote by remember { mutableStateOf(false) }
    var openSurah by remember { mutableStateOf<Pair<Progress, Surah>?>(null) }
    var filter by remember { mutableStateOf("Semua") }
    var reviewSetoran by remember { mutableStateOf<PendingSetoran?>(null) }
    var reviewBusy by remember { mutableStateOf(false) }

    val selected = list.firstOrNull { it.student.id == selectedId } ?: list.first()
    fun memorizationsFor(p: Progress): List<Memorization> {
        val sid = p.student.id.toLongOrNull()
        return Sample.memorizationsByStudent[sid]
            ?: defaultMemorizations(p.surahPassed)
    }
    val memorizations = records[selectedId] ?: memorizationsFor(selected)
    val passedCount = memorizations.count { it.passed }

    PageHead("Setoran hafalan", "$groupName · diverifikasi langsung saat bimbingan")
    Text(
        "${selected.student.name} · $passedCount dari 25 surah lulus",
        fontSize = 13.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    Spacer(Modifier.height(12.dp))

    val pendingSetoran = Sample.pendingSetoran
    if (pendingSetoran.isNotEmpty()) {
        SectionHead("Menunggu review video")
        pendingSetoran.forEach { item ->
            QCard(modifier = Modifier.padding(bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.studentName, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Surah ${item.surahNumber} · ${item.surahLatin} · ${item.ayah} ayat",
                            fontSize = 12.sp,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(item.submittedAt, fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill("Video", Tone.DATA)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val videoPath = item.videoPath
                    if (videoPath != null) {
                        TextAction("Putar video", onClick = {
                            scope.launch {
                                runCatching {
                                    val url = Repo.hafalanVideoUrl(videoPath)
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }.onFailure {
                                    Toast.makeText(context, "Tidak ada aplikasi pemutar", Toast.LENGTH_SHORT).show()
                                }
                            }
                        })
                    }
                    Spacer(Modifier.weight(1f))
                    TextAction("Nilai setoran", onClick = { reviewSetoran = item })
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }

    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        list.forEach { p ->
            val active = p.student.id == selectedId
            Box(
                Modifier
                    .height(40.dp)
                    .background(if (active) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                    .border(1.dp, if (active) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                    .clickable { selectedId = p.student.id; saved = false }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    p.student.name.substringBefore(' '),
                    fontSize = 13.sp,
                    color = if (active) androidx.compose.material3.MaterialTheme.colorScheme.onPrimary else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    QCard {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$passedCount", fontFamily = GeistMono, fontSize = 24.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
            Text("  dari 25 lulus", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
            Spacer(Modifier.weight(1f))
            Text("${fmtScore(passedCount * 100.0 / 25)}%", fontFamily = GeistMono, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(10.dp))
        ProgressTrack(ratio = passedCount / 25f)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Catatan evaluasi", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(
                if (summaryNotes[selectedId].isNullOrBlank()) "Tambah" else "Ubah",
                fontSize = 12.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { openNote = true },
            )
        }
        val note = summaryNotes[selectedId]
        if (!note.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(note, fontSize = 12.sp, lineHeight = 17.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
        }
    }

    Spacer(Modifier.height(14.dp))
    Text("Ketuk surah untuk memberi status, skor, dan catatan.", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
    FilterChips(
        options = listOf("Semua", "Lulus", "Perlu perbaikan", "Belum setor"),
        selected = filter,
        onSelect = { filter = it },
    )
    Spacer(Modifier.height(4.dp))

    val rows = Sample.surahs.mapIndexed { index, surah ->
        val record = memorizations.firstOrNull { it.surah == surah.number }
            ?: Memorization(surah.number, MemorizationStatus.BELUM_SETOR)
        SurahRowData(
            number = surah.number,
            latin = surah.latin,
            arabic = surah.arabic,
            ayah = surah.ayah,
            passed = record.passed,
            score = record.score,
            status = record.status,
            note = record.note,
        ) to index
    }.filter { (row, _) ->
        when (filter) {
            "Lulus" -> row.status == MemorizationStatus.LULUS
            "Perlu perbaikan" -> row.status == MemorizationStatus.PERLU_PERBAIKAN
            "Belum setor" -> row.status == MemorizationStatus.BELUM_SETOR
            else -> true
        }
    }

    QCard(padding = 0) {
        Column {
            rows.forEachIndexed { index, (row, _) ->
                if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                Box(Modifier.padding(horizontal = 16.dp)) {
                    SurahRow(row) {
                        val surah = Sample.surahs.first { it.number == row.number }
                        openSurah = selected to surah
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    PrimaryButton(if (saved) "Setoran tersimpan" else "Simpan setoran", onClick = { saved = true })
    Spacer(Modifier.height(8.dp))
    if (saved) {
        StatusPill("Tersimpan · $passedCount lulus", Tone.POSITIVE)
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Status lulus dan skor masuk otomatis ke List Pementoring serta rekap nilai. Capaian hafalan = surah lulus ÷ 25 × 100.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    )

    reviewSetoran?.let { item ->
        SetoranReviewDialog(
            item = item,
            onClose = { if (!reviewBusy) reviewSetoran = null },
            onSubmit = { approve, score, notes ->
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Pementor untuk menilai", Toast.LENGTH_LONG).show()
                } else if (!reviewBusy) {
                    reviewBusy = true
                    scope.launch {
                        RepoWrite.reviewSetoran(item.id, approve, score, notes, profile.id)
                            .onSuccess {
                                if (approve && item.videoPath != null) {
                                    RepoWrite.deleteHafalanVideo(item.videoPath)
                                }
                                Sync.refresh(profile)
                                reviewSetoran = null
                            }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal menyimpan penilaian", Toast.LENGTH_LONG).show()
                            }
                        reviewBusy = false
                    }
                }
            },
        )
    }
    if (openNote) {
        NoteDialog(
            initial = summaryNotes[selectedId].orEmpty(),
            onClose = { openNote = false },
            onSave = { summaryNotes[selectedId] = it; openNote = false },
        )
    }
    openSurah?.let { (student, surah) ->
        val initial = (records[student.student.id] ?: memorizationsFor(student))
            .firstOrNull { it.surah == surah.number }
            ?: Memorization(surah.number, MemorizationStatus.BELUM_SETOR)
        SurahSheet(
            studentName = student.student.name,
            surah = surah,
            initial = initial,
            onClose = { openSurah = null },
            onSave = { updated ->
                val current = records[student.student.id] ?: memorizationsFor(student)
                records[student.student.id] = current.map { if (it.surah == updated.surah) updated else it }
                saved = false
                openSurah = null

                val profile = Live.profile
                val gid = Live.groups.firstOrNull { it.name == groupName }?.id?.toLongOrNull()
                val sid = student.student.id.toLongOrNull()
                val catalogId = Sample.surahs.firstOrNull { it.number == updated.surah }?.id ?: 0
                if (profile != null && gid != null && sid != null && catalogId > 0) {
                    scope.launch {
                        RepoWrite.saveMemorization(
                            studentId = sid,
                            groupId = gid,
                            surahId = catalogId,
                            status = updated.status.name,
                            score = updated.score,
                            notes = updated.note,
                            mentorId = profile.id,
                        ).onSuccess {
                            Sync.refresh(profile)
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal menyimpan setoran", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun SurahSheet(
    studentName: String,
    surah: Surah,
    initial: Memorization,
    onClose: () -> Unit,
    onSave: (Memorization) -> Unit,
) {
    var status by remember { mutableStateOf(initial.status) }
    var scoreText by remember { mutableStateOf(initial.score?.let { fmtScore(it) } ?: "") }
    var note by remember { mutableStateOf(initial.note.orEmpty()) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Setoran hafalan", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    }
                }
                Text(studentName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${surah.latin} · ${surah.ayah} ayat", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text("Surah ke-${surah.number} · kurikulum wajib", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(surah.arabic, style = QuranTextStyles.arabicSurahTitle, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.height(18.dp))

                Text("Status setoran", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MemorizationStatus.entries.forEach { option ->
                        val active = status == option
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(if (active) androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant else androidx.compose.material3.MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                                .border(1.dp, if (active) androidx.compose.material3.MaterialTheme.colorScheme.primary else androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                                .clickable { status = option }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(option.label, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            if (active) StatusPill("Dipilih", Tone.DATA)
                        }
                    }
                }

                SectionHead("Skor setoran")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .width(96.dp)
                            .height(48.dp)
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                            .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        BasicTextField(
                            value = scoreText,
                            onValueChange = { input -> scoreText = input.filter { it.isDigit() }.take(3) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = GeistMono, fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(androidx.compose.material3.MaterialTheme.colorScheme.primary),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("0–100 · kosongkan jika belum dinilai", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }

                SectionHead("Catatan per surah")
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                        .background(androidx.compose.material3.MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                        .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                ) {
                    if (note.isEmpty()) {
                        Text("Contoh: idgham bighunnah pada ayat 3 perlu diulang.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BasicTextField(
                        value = note,
                        onValueChange = { note = it },
                        textStyle = TextStyle(fontFamily = Geist, fontSize = 13.sp, lineHeight = 19.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(androidx.compose.material3.MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(18.dp))
                PrimaryButton(
                    "Simpan surah",
                    onClick = {
                        onSave(
                            Memorization(
                                surah.number,
                                status,
                                scoreText.toDoubleOrNull()?.coerceIn(0.0, 100.0),
                                note.trim().ifBlank { null },
                            ),
                        )
                    },
                    enabled = status == MemorizationStatus.BELUM_SETOR || scoreText.isBlank() || scoreText.toDoubleOrNull() != null,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun MentorForumScreen(groupName: String, onOpenTasks: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var openUpload by remember { mutableStateOf(false) }

    var pickedName by remember { mutableStateOf<String?>(null) }
    var pickedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pickedMime by remember { mutableStateOf("application/octet-stream") }
    var busy by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }

    var editTarget by remember { mutableStateOf<Material?>(null) }
    var editPickedName by remember { mutableStateOf<String?>(null) }
    var editPickedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var editPickedMime by remember { mutableStateOf("application/octet-stream") }
    var editBusy by remember { mutableStateOf(false) }
    var editError by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<Material?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val name = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
                } ?: "materi-${System.currentTimeMillis()}"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Berkas tidak bisa dibaca")
                pickedName = name
                pickedBytes = bytes
                pickedMime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            }.onFailure { uploadError = it.friendlyMessage("Gagal membaca berkas. Silakan pilih berkas lain.") }
        }
    }
    val editPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val name = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
                } ?: "materi-${System.currentTimeMillis()}"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Berkas tidak bisa dibaca")
                editPickedName = name
                editPickedBytes = bytes
                editPickedMime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            }.onFailure { editError = it.message }
        }
    }

    val groupId = remember(groupName) {
        Live.groups.firstOrNull { it.name == groupName }?.id?.toLongOrNull()
    }
    val groupStudents = remember(groupName) { Sample.students.filter { it.group == groupName } }

    PageHead("Forum", "$groupName · ${Sample.materials.size} materi")

    SectionHead(
        "Materi kelas",
        action = "Unggah",
        onAction = {
            uploadError = null
            pickedName = null
            pickedBytes = null
            openUpload = true
        },
    )
    if (Sample.materials.isEmpty()) {
        EmptyFrame("Belum ada materi. Unggah berkas untuk dibagikan ke kelompok ini.")
    } else {
        Sample.materials.lastOrNull()?.let { latest ->
            Text(
                "Terakhir: ${latest.title} · ${latest.date}",
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Sample.materials.takeLast(6).reversed().forEach { material ->
                MaterialCard(
                    material = material,
                    enabled = !busy,
                    onOpen = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(material.url)))
                        }
                    },
                    onEdit = { editTarget = material },
                    onDelete = { deleteTarget = material },
                )
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text("Materi dibagikan ke forum kelas setelah diunggah Pementor.", fontSize = 11.sp, lineHeight = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)

    Spacer(Modifier.height(18.dp))
    SectionHead("Tugas & kuis kelompok", action = "Kelola", onAction = onOpenTasks)
    if (Sample.assignments.isEmpty() && Sample.quizzes.isEmpty()) {
        EmptyFrame("Belum ada tugas atau kuis. Buat lewat menu Tugas & kuis.")
    } else {
        QCard(padding = 0) {
            Column {
                val taskRows = Sample.assignments.take(3).map {
                    Triple("Tugas", it.title, "${it.done}/${groupStudents.size} dinilai · ${it.due}")
                }
                val quizRows = Sample.quizzes.take(3).map {
                    val graded = Sample.taskGrades.count { g -> g.kind == "QUIZ" && g.taskId == it.id.toLongOrNull() }
                    Triple("Kuis", it.title, "$graded/${groupStudents.size} dinilai · ${it.due}")
                }
                (taskRows + quizRows).forEachIndexed { index, row ->
                    if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(row.second, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text("${row.first} · ${row.third}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Nilai tugas & kuis diisi Pementor dan langsung tampil di layar mahasiswa serta rekap nilai Dosen.",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (openUpload) {
        UploadDialog(
            fileName = pickedName,
            busy = busy,
            error = uploadError,
            onPick = {
                uploadError = null
                picker.launch(
                    arrayOf(
                        "application/pdf",
                        "image/*",
                        "text/plain",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/vnd.ms-powerpoint",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                        "application/vnd.ms-excel",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    ),
                )
            },
            onClose = { if (!busy) openUpload = false },
            onSave = { title, summary, meeting ->
                val bytes = pickedBytes
                val profile = Live.profile
                if (profile == null || groupId == null) {
                    uploadError = "Masuk dengan akun Pementor untuk mengunggah ke server."
                } else if (bytes == null) {
                    uploadError = "Pilih berkas terlebih dahulu."
                } else {
                    busy = true
                    scope.launch {
                        val res = RepoWrite.uploadMaterial(
                            groupId = groupId,
                            mentorId = profile.id,
                            meeting = meeting,
                            title = title,
                            content = summary,
                            bytes = bytes,
                            fileName = pickedName ?: "materi",
                            mime = pickedMime,
                        )
                        busy = false
                        res.onSuccess {
                            openUpload = false
                            pickedName = null
                            pickedBytes = null
                            Sync.refresh(profile)
                        }.onFailure { uploadError = it.message ?: "Gagal mengunggah materi" }
                    }
                }
            },
        )
    }

    editTarget?.let { material ->
        EditMaterialDialog(
            fileName = editPickedName ?: material.file,
            busy = editBusy,
            error = editError,
            onPick = {
                editError = null
                editPicker.launch(
                    arrayOf(
                        "application/pdf",
                        "image/*",
                        "text/plain",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/vnd.ms-powerpoint",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                        "application/vnd.ms-excel",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    ),
                )
            },
            onClose = { if (!editBusy) editTarget = null },
            onSave = { title ->
                val bytes = editPickedBytes
                val profile = Live.profile
                if (profile == null || groupId == null || material.id <= 0L) {
                    editError = "Masuk dengan akun Pementor untuk mengedit materi."
                } else if (bytes == null) {
                    editError = "Pilih berkas pengganti terlebih dahulu."
                } else {
                    editBusy = true
                    scope.launch {
                        val res = RepoWrite.updateMaterial(
                            materialId = material.id,
                            groupId = groupId,
                            title = title,
                            bytes = bytes,
                            fileName = editPickedName ?: material.file,
                            mime = editPickedMime,
                        )
                        editBusy = false
                        res.onSuccess {
                            editTarget = null
                            editPickedName = null
                            editPickedBytes = null
                            Sync.refresh(profile)
                        }.onFailure { editError = it.message ?: "Gagal mengedit materi" }
                    }
                }
            },
        )
    }

    deleteTarget?.let { material ->
        QConfirmDialog(
            title = "Hapus materi?",
            body = "\"${material.title}\" akan dihapus dari forum kelas beserta berkasnya. Tindakan ini tidak bisa dibatalkan.",
            confirm = "Hapus",
            onConfirm = {
                val profile = Live.profile
                if (profile == null || material.id <= 0L) {
                    Toast.makeText(context, "Masuk dengan akun Pementor untuk menghapus materi", Toast.LENGTH_LONG).show()
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.deleteMaterial(material.id)
                            .onSuccess { Sync.refresh(profile) }
                            .onFailure {
                                Toast.makeText(
                                    context,
                                    if (it.message == "MATERI_DIPAKAI_TUGAS") "Materi dipakai tugas, tidak bisa dihapus" else it.message ?: "Gagal menghapus materi",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        busy = false
                    }
                }
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
            danger = true,
        )
    }
}

private fun fileTypeLabel(file: String): String =
    file.substringAfterLast('.').uppercase().take(4).ifBlank { "FILE" }

private fun fileTone(file: String): Tone = when (file.substringAfterLast('.').lowercase()) {
    "pdf" -> Tone.NEGATIVE
    "doc", "docx" -> Tone.DATA
    "xls", "xlsx" -> Tone.POSITIVE
    "ppt", "pptx" -> Tone.WARNING
    "jpg", "jpeg", "png", "webp" -> Tone.NEUTRAL
    else -> Tone.NEUTRAL
}

private fun fileTypeIcon(file: String): ImageVector = when (file.substringAfterLast('.').lowercase()) {
    "jpg", "jpeg", "png", "webp" -> Icons.Rounded.Edit
    else -> Icons.Rounded.Close
}

@Composable
private fun MaterialCard(
    material: Material,
    enabled: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tone = fileTone(material.file)
    QCard(modifier = Modifier.fillMaxWidth(), padding = 0) {
        Column {
            AccentBar(tone)
            Row(
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (material.url != null) Modifier.clickable(enabled = enabled) { onOpen() } else Modifier,
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cs.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        fileTypeIcon(material.file),
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        material.title,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill("Pertemuan ${material.meeting}", Tone.DATA)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            material.date,
                            fontSize = 11.sp,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                StatusPill(fileTypeLabel(material.file), tone)
            }
            DividerLine()
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiniButton("Edit", Icons.Rounded.Edit, enabled = enabled, onClick = onEdit)
                Spacer(Modifier.width(8.dp))
                MiniButton(
                    "Hapus",
                    Icons.Rounded.Delete,
                    enabled = enabled,
                    onClick = onDelete,
                    color = cs.error,
                    background = MaterialTheme.colorScheme.surface,
                )
            }
        }
    }
}

@Composable
private fun AccentBar(tone: Tone) {
    val ext = LocalExtendedColors.current
    val cs = MaterialTheme.colorScheme
    val color = when (tone) {
        Tone.POSITIVE -> ext.statusVerified.container
        Tone.NEGATIVE -> ext.statusRejected.container
        Tone.WARNING -> ext.statusPending.container
        Tone.DATA -> cs.primary
        Tone.NEUTRAL -> cs.surfaceVariant
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .background(color),
    )
}

@Composable
private fun MiniButton(
    text: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.primary,
    background: Color = MaterialTheme.colorScheme.surface,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, fontSize = 12.sp, color = color)
    }
}

@Composable
fun InfoLine(text: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(cs.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(cs.primary),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = cs.onSurfaceVariant,
        )
    }
}

@Composable
fun TopicTag(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

fun dueIsoFrom(text: String): String {
    val trimmed = text.trim()
    return if (Regex("\\d{4}-\\d{2}-\\d{2}").matches(trimmed)) {
        "${trimmed}T23:59:00+08:00"
    } else {
        java.time.OffsetDateTime.now().plusDays(7).withHour(23).withMinute(59).withSecond(0).toString()
    }
}

/** Pilih tanggal tenggat lewat kalender (tidak diketik manual). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueDateField(
    label: String,
    date: LocalDate?,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    val locale = Locale.forLanguageTag("id-ID")
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", locale) }
    Column(modifier) {
        Text(label, fontSize = 12.sp, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, cs.outline, RoundedCornerShape(8.dp))
                .clickable { open = true }
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.CalendarClock, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                date?.format(fmt) ?: "Pilih tanggal",
                fontSize = 14.sp,
                color = if (date != null) cs.onSurface else cs.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text("Pilih", fontSize = 12.sp, color = cs.primary)
        }
    }
    if (open) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        onPick(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    open = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Batal") } },
        ) {
            DatePicker(state = pickerState, showModeToggle = false)
        }
    }
}

/** Tenggat disimpan sebagai akhir hari (23.59) waktu perangkat. */
fun dueIsoFrom(date: LocalDate): String =
    date.atTime(23, 59).atZone(ZoneId.systemDefault()).toOffsetDateTime().toString()

@Composable
fun ActiveTaskCard(task: Assignment, totalStudents: Int, onEdit: () -> Unit = {}) {
    val cs = MaterialTheme.colorScheme
    val complete = totalStudents > 0 && task.done >= totalStudents
    QCard(modifier = Modifier.padding(bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tugas", fontSize = 11.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
            StatusPill(if (complete) "Lengkap" else "Aktif", if (complete) Tone.POSITIVE else Tone.DATA)
        }
        Spacer(Modifier.height(8.dp))
        Text(task.title, fontSize = 16.sp, lineHeight = 21.sp, color = cs.onSurface)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill("Tenggat ${task.due}", Tone.NEUTRAL)
            if (task.links.isNotEmpty()) StatusPill("${task.links.size} tautan", Tone.NEUTRAL)
        }
        if (task.instructions.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(task.instructions, fontSize = 12.sp, lineHeight = 17.sp, color = cs.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
        ProgressTrack(
            ratio = if (totalStudents == 0) 0f else task.done.toFloat() / totalStudents,
            left = "Sudah dinilai",
            right = "${task.done} dari $totalStudents",
        )
        Spacer(Modifier.height(8.dp))
        TextAction("Ubah tugas", onClick = onEdit)
    }
}

@Composable
fun CreateTaskDialog(
    initial: Assignment? = null,
    onClose: () -> Unit,
    onSave: (title: String, description: String, links: List<String>, due: LocalDate) -> Unit,
) {
    val locale = Locale.forLanguageTag("id-ID")
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", locale) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var instructions by remember { mutableStateOf(initial?.instructions.orEmpty()) }
    var links by remember { mutableStateOf(initial?.links.orEmpty().ifEmpty { listOf("") }) }
    var due by remember {
        mutableStateOf(initial?.due?.let { d -> runCatching { LocalDate.parse(d, fmt) }.getOrNull() })
    }

    fun urlValid(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.isBlank() || trimmed.startsWith("http://") || trimmed.startsWith("https://")
    }

    val allLinksValid = links.all { urlValid(it) }
    val filledLinks = links.map { it.trim() }.filter { it.isNotEmpty() }

    Dialog(onDismissRequest = onClose) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column(
                Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(if (initial == null) "Buat tugas" else "Ubah tugas", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text("Mahasiswa membuka tautan tugas dari aplikasi; nilai diisi Pementor.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                QFieldInline("Judul tugas", title) { title = it }
                Spacer(Modifier.height(10.dp))
                QFieldInline("Deskripsi", instructions) { instructions = it }
                Spacer(Modifier.height(12.dp))
                DueDateField(label = "Tenggat", date = due, onPick = { due = it })
                Spacer(Modifier.height(14.dp))
                Text("Tautan tugas", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                links.forEachIndexed { index, link ->
                    if (index > 0) Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            QFieldInline("Tautan ${index + 1}", link) { newValue ->
                                links = links.toMutableList().also { it[index] = newValue }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                links = links.toMutableList().also { it.removeAt(index) }.ifEmpty { listOf("") }
                            },
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus tautan", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                TextAction("+ Tambah tautan", onClick = { links = links + "" })
                if (!allLinksValid) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tautan harus diawali http:// atau https://",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    if (initial == null) "Terbitkan tugas" else "Simpan perubahan",
                    onClick = { due?.let { onSave(title.trim(), instructions.trim(), filledLinks, it) } },
                    enabled = title.isNotBlank() && due != null && allLinksValid,
                )
                Spacer(Modifier.height(8.dp))
                TextAction("Tutup", onClick = onClose)
            }
        }
    }
}

@Composable
private fun NoteDialog(initial: String, onClose: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onClose) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text("Catatan evaluasi", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text("Tajwid dan kelancaran, terlihat saat setoran.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                        .background(androidx.compose.material3.MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                        .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                ) {
                    if (text.isEmpty()) Text("Contoh: makhraj huruf qaf perlu diperbaiki.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        textStyle = TextStyle(fontFamily = Geist, fontSize = 13.sp, lineHeight = 19.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(androidx.compose.material3.MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton("Simpan catatan", onClick = { onSave(text.trim()) }, enabled = text.isNotBlank())
            }
        }
    }
}

/** Isi nilai satu tugas/kuis untuk seorang mahasiswa. */
@Composable
fun TaskGradeDialog(
    title: String,
    studentName: String,
    taskTitle: String,
    initialScore: Double?,
    initialFeedback: String?,
    busy: Boolean,
    onClose: () -> Unit,
    onSave: (Double, String?) -> Unit,
) {
    var score by remember {
        mutableStateOf(initialScore?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "")
    }
    var feedback by remember { mutableStateOf(initialFeedback.orEmpty()) }
    val value = score.toDoubleOrNull()
    Dialog(onDismissRequest = onClose) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text(studentName, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text("$title · $taskTitle", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text("Nilai (0-100)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = score,
                        onValueChange = { input -> score = input.filter { it.isDigit() }.take(3) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = GeistMono, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    )
                }
                Spacer(Modifier.height(10.dp))
                QFieldInline("Catatan untuk mahasiswa (opsional)", feedback) { feedback = it }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    if (busy) "Menyimpan..." else "Simpan nilai",
                    onClick = {
                        if (value != null) onSave(value.coerceIn(0.0, 100.0), feedback.trim().ifBlank { null })
                    },
                    enabled = !busy && value != null && value <= 100,
                )
                Spacer(Modifier.height(8.dp))
                TextAction("Tutup", onClick = onClose)
            }
        }
    }
}

@Composable
private fun UploadDialog(
    fileName: String?,
    busy: Boolean,
    error: String?,
    onPick: () -> Unit,
    onClose: () -> Unit,
    onSave: (title: String, summary: String, meeting: Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var meetingText by remember { mutableStateOf("8") }
    Dialog(onDismissRequest = onClose) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text("Unggah materi", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text("Berkas diunggah ke penyimpanan lalu tampil di forum kelompok.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                        .clickable(enabled = !busy) { onPick() }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        fileName ?: "Pilih berkas (PDF, gambar, dokumen)",
                        fontSize = 13.sp,
                        color = if (fileName != null) androidx.compose.material3.MaterialTheme.colorScheme.onSurface else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text("Pilih", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
                QFieldInline("Judul materi", title) { title = it }
                Spacer(Modifier.height(10.dp))
                QFieldInline("Ringkasan", summary) { summary = it }
                Spacer(Modifier.height(10.dp))
                QFieldInline("Pertemuan", meetingText) { meetingText = it.filter { c -> c.isDigit() }.take(2) }
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(error, fontSize = 12.sp, lineHeight = 17.sp, color = id.quranova.app.ui.theme.LocalExtendedColors.current.statusRejected.onContainer)
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    if (busy) "Mengunggah…" else "Unggah",
                    onClick = {
                        onSave(
                            title.trim(),
                            summary.trim(),
                            (meetingText.toIntOrNull() ?: 8).coerceIn(1, 16),
                        )
                    },
                    enabled = !busy && title.isNotBlank() && fileName != null,
                )
            }
        }
    }
}

@Composable
private fun SetoranReviewDialog(
    item: PendingSetoran,
    onClose: () -> Unit,
    onSubmit: (Boolean, Double, String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scoreText by remember { mutableStateOf("85") }
    var note by remember { mutableStateOf("") }
    val value = scoreText.toDoubleOrNull()

    Dialog(onDismissRequest = onClose) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text(item.studentName, fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Surah ${item.surahNumber} · ${item.surahLatin} · ${item.ayah} ayat",
                    fontSize = 12.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val vp = item.videoPath
                if (vp != null) {
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton("Putar video setoran", onClick = {
                        scope.launch {
                            runCatching {
                                val url = Repo.hafalanVideoUrl(vp)
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }.onFailure {
                                Toast.makeText(context, "Tidak ada aplikasi pemutar", Toast.LENGTH_SHORT).show()
                            }
                        }
                    })
                }
                Spacer(Modifier.height(12.dp))
                Text("Nilai hafalan (0–100)", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = scoreText,
                        onValueChange = { input -> scoreText = input.filter { it.isDigit() }.take(3) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = GeistMono, fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(androidx.compose.material3.MaterialTheme.colorScheme.primary),
                    )
                }
                Spacer(Modifier.height(10.dp))
                QFieldInline("Catatan (opsional)", note) { note = it }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    "Setujui & luluskan",
                    onClick = {
                        if (value != null) onSubmit(true, value.coerceIn(0.0, 100.0), note.trim().ifBlank { null })
                    },
                    enabled = value != null && value <= 100,
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Minta perbaikan", onClick = {
                    if (value != null) {
                        onSubmit(
                            false,
                            value.coerceIn(0.0, 100.0),
                            note.trim().ifBlank { "Perbaiki bacaan lalu setor ulang." },
                        )
                    }
                })
                Spacer(Modifier.height(8.dp))
                TextAction("Tutup", onClick = onClose)
            }
        }
    }
}

@Composable
private fun EditMaterialDialog(
    fileName: String?,
    busy: Boolean,
    error: String?,
    onPick: () -> Unit,
    onClose: () -> Unit,
    onSave: (title: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onClose) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text("Edit materi", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text("Berkas baru menggantikan berkas lama di forum kelompok.", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                        .clickable(enabled = !busy) { onPick() }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        fileName ?: "Pilih berkas pengganti (PDF, gambar, dokumen)",
                        fontSize = 13.sp,
                        color = if (fileName != null) androidx.compose.material3.MaterialTheme.colorScheme.onSurface else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text("Pilih", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
                QFieldInline("Judul materi", title) { title = it }
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(error, fontSize = 12.sp, lineHeight = 17.sp, color = id.quranova.app.ui.theme.LocalExtendedColors.current.statusRejected.onContainer)
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    if (busy) "Menyimpan…" else "Simpan",
                    onClick = { onSave(title.trim()) },
                    enabled = !busy && title.isNotBlank(),
                )
                Spacer(Modifier.height(8.dp))
                TextAction("Tutup", onClick = onClose)
            }
        }
    }
}

@Composable
fun QFieldInline(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit,
) {
    val focus = remember { FocusRequester() }
    Column(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(46.dp)
                .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { focus.requestFocus() }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = Geist, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(androidx.compose.material3.MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
    }
}

