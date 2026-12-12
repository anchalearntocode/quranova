package id.quranova.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.Video
import com.composables.icons.lucide.X
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import id.quranova.app.ui.components.TintedIconBox
import id.quranova.app.ui.theme.HeroChipBg
import id.quranova.app.ui.theme.HeroOnDarkPrimary
import id.quranova.app.ui.theme.HeroOnDarkSecondary
import id.quranova.app.ui.theme.QBrush
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.quranova.app.data.Assignment
import id.quranova.app.data.Live
import id.quranova.app.data.Material
import id.quranova.app.data.MemorizationStatus
import id.quranova.app.data.Quiz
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
import id.quranova.app.ui.components.ProgressRing
import id.quranova.app.ui.components.ProgressTrack
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.QSearchField
import id.quranova.app.ui.components.SecondaryButton
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.SurahRow
import id.quranova.app.ui.components.SurahRowData
import id.quranova.app.ui.components.TextAction
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.components.UnderlineTabs
import id.quranova.app.ui.components.fmt1
import id.quranova.app.ui.components.fmtScore
import id.quranova.app.ui.theme.Geist
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.LocalExtendedColors
import id.quranova.app.ui.theme.Q
import id.quranova.app.ui.theme.QuranTextStyles
import id.quranova.app.ui.theme.SemanticColorPair
import kotlinx.coroutines.launch

@Composable
fun MahasiswaBelajarScreen(initialTab: String = "Tugas") {
    val p = Sample.myProgress()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var tab by remember { mutableStateOf(initialTab) }
    var openMaterial by remember { mutableStateOf<Material?>(null) }
    var openAssignment by remember { mutableStateOf<Assignment?>(null) }
    var openQuiz by remember { mutableStateOf<Quiz?>(null) }
    val submitted = remember { mutableStateMapOf<String, Int>() }
    val quizScores = remember { mutableStateMapOf<String, Double>() }

    PageHead(
        "Materi & tugas",
        "${p.tugasDone} dari ${Sample.assignments.size} tugas terkumpul",
    )
    UnderlineTabs(listOf("Tugas", "Materi", "Kuis"), tab, { tab = it })
    Spacer(Modifier.height(14.dp))

    when (tab) {
        "Materi" -> {
            if (Sample.materials.isEmpty()) {
                EmptyFrame("Belum ada materi dari Pementor")
            } else {
                Text(
                    "${Sample.materials.size} materi · pertemuan ${Sample.materials.minOf { it.meeting }}–${Sample.materials.maxOf { it.meeting }}",
                    fontSize = 12.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                QCard(padding = 0) {
                    Column {
                        Sample.materials.forEachIndexed { index, material ->
                            if (index > 0) DividerLine()
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { openMaterial = material }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    material.meeting.toString().padStart(2, '0'),
                                    fontFamily = GeistMono,
                                    fontSize = 12.sp,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(30.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(material.title, fontSize = 14.sp, lineHeight = 19.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                                    Spacer(Modifier.height(2.dp))
                                    Text("${material.date} · ${material.file}", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    material.file.substringAfterLast('.').uppercase().take(4).ifBlank { "FILE" },
                                    fontFamily = GeistMono,
                                    fontSize = 10.sp,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        "Tugas" -> {
            if (Sample.assignments.isEmpty()) {
                EmptyFrame("Belum ada tugas dari Pementor")
                Spacer(Modifier.height(10.dp))
            }
            Sample.assignments.forEach { assignment ->
                val localVersion = submitted[assignment.id]
                val done = assignment.submitted || localVersion != null
                QCard(
                    modifier = Modifier.padding(bottom = 10.dp),
                    onClick = { openAssignment = assignment },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Pertemuan ${assignment.meeting}",
                            fontSize = 11.sp,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        when {
                            assignment.score != null -> StatusPill("Dinilai ${fmtScore(assignment.score)}", Tone.POSITIVE)
                            done -> StatusPill("Terkumpul", Tone.POSITIVE)
                            else -> StatusPill(assignment.dueNote, Tone.WARNING)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(assignment.title, fontSize = 16.sp, lineHeight = 21.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text("Tenggat ${assignment.due}", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    if (assignment.feedback != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Catatan Pementor: ${assignment.feedback}",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else if (done && (localVersion ?: assignment.version) > 0) {
                        Spacer(Modifier.height(8.dp))
                        Text("Terkirim · versi ${localVersion ?: assignment.version}", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        else -> {
            if (Sample.quizzes.isEmpty()) {
                EmptyFrame("Belum ada kuis dari Pementor")
                Spacer(Modifier.height(10.dp))
            }
            Sample.quizzes.forEach { quiz ->
                val score = quizScores[quiz.id] ?: quiz.score
                QCard(modifier = Modifier.padding(bottom = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${quiz.questions.size} soal · ${quiz.durationMin} menit",
                            fontSize = 11.sp,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        if (score != null) StatusPill("Selesai", Tone.POSITIVE) else StatusPill("Belum", Tone.NEUTRAL)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(quiz.title, fontSize = 16.sp, lineHeight = 21.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text("Jendela ${quiz.window} · satu kali pengerjaan", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    if (score != null) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(fmtScore(score), fontFamily = GeistMono, fontSize = 24.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                            Text("  dari 100", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
                        }
                    } else {
                        SecondaryButton("Kerjakan kuis", onClick = { openQuiz = quiz })
                    }
                }
            }
        }
    }

    openMaterial?.let { material ->
        MaterialDialog(material, onClose = { openMaterial = null })
    }
    openAssignment?.let { assignment ->
        AssignmentDialog(
            assignment = assignment,
            localVersion = submitted[assignment.id],
            onClose = { openAssignment = null },
            onSubmit = { version, text, fileUrl ->
                val profile = Live.profile
                val aid = assignment.id.toLongOrNull()
                if (profile == null || aid == null) {
                    Toast.makeText(context, "Sesi tidak valid, tarik ke bawah untuk menyegarkan data.", Toast.LENGTH_LONG).show()
                } else {
                    scope.launch {
                        RepoWrite.submitAssignment(aid, profile.id, text, fileUrl).onSuccess {
                            Live.assignments = Live.assignments.map {
                                if (it.id == assignment.id) it.copy(submitted = true, version = version, summary = text, fileUrl = fileUrl ?: it.fileUrl)
                                else it
                            }
                            submitted[assignment.id] = version
                            openAssignment = null
                            Toast.makeText(context, "Tugas berhasil terkumpul", Toast.LENGTH_SHORT).show()
                            Sync.refresh(profile)
                        }.onFailure {
                            Toast.makeText(
                                context,
                                it.message ?: "Gagal mengirim tugas",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                }
            },
        )
    }
    openQuiz?.let { quiz ->
        QuizDialog(
            quiz = quiz,
            onClose = { openQuiz = null },
            onFinish = { score, correct, answers ->
                val profile = Live.profile
                val qid = quiz.id.toLongOrNull()
                if (profile != null && qid != null && quiz.questions.isNotEmpty()) {
                    scope.launch {
                        RepoWrite.submitQuizAttempt(
                            quizId = qid,
                            studentId = profile.id,
                            answers = answers,
                            correctCount = correct,
                            totalQuestions = quiz.questions.size,
                            score = score,
                        ).onSuccess {
                            quizScores[quiz.id] = score
                            Live.quizzes = Live.quizzes.map {
                                if (it.id == quiz.id) it.copy(done = true, score = score) else it
                            }
                            openQuiz = null
                            Toast.makeText(context, "Nilai kuis (${fmtScore(score)}) tersimpan", Toast.LENGTH_SHORT).show()
                            Sync.refresh(profile)
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal menyimpan hasil kuis", Toast.LENGTH_LONG).show()
                        }
                    }
                } else {
                    openQuiz = null
                }
            },
        )
    }
}

@Composable
fun MahasiswaHafalanScreen() {
    val p = Sample.myProgress()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf("Semua") }
    var query by remember { mutableStateOf("") }
    var surahToSetor by remember { mutableStateOf<Surah?>(null) }
    var surahDetail by remember { mutableStateOf<Surah?>(null) }
    var uploading by remember { mutableStateOf(false) }
    val remaining = 25 - p.surahPassed
    val passedNumbers = Sample.memorizations
        .filter { it.status == MemorizationStatus.LULUS }
        .map { it.surah }
        .toSet()
    val pendingReviews = Sample.memorizations.filter { it.status == MemorizationStatus.MENUNGGU_REVIEW }
    val pendingNumbers = pendingReviews.map { it.surah }.toSet()
    val next = Sample.surahs.sortedBy { it.number }
        .firstOrNull { it.number !in passedNumbers && it.number !in pendingNumbers }
    val surahByNumber = Sample.surahs.associateBy { it.number }
    val memByNumber = Sample.memorizations.associateBy { it.surah }

    // Mahasiswa bebas menyetor surah mana pun tanpa izin Dosen/Pementor.
    // Hanya surah yang sudah lulus atau sedang menunggu review yang tidak bisa disetor ulang.
    fun pilihSurah(number: Int) {
        val status = memByNumber[number]?.status
        val surah = surahByNumber[number] ?: return
        when (status) {
            MemorizationStatus.LULUS -> surahDetail = surah
            MemorizationStatus.MENUNGGU_REVIEW -> surahDetail = surah
            else -> surahToSetor = surah
        }
    }

    PageHead("Hafalan wajib", "${p.surahPassed} dari 25 surah lulus")

    QCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${p.surahPassed}", fontFamily = GeistMono, fontSize = 36.sp, lineHeight = 40.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    Text("  / 25 surah", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "$remaining surah tersisa · target A ${Sample.weightMinSurah} surah",
                    fontSize = 12.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            ProgressRing(
                ratio = p.surahPassed / 25f,
                label = "${fmtScore(p.hafalanPct)}%",
                sublabel = "lulus",
                size = 72,
            )
        }
        Spacer(Modifier.height(12.dp))
        ProgressTrack(ratio = p.surahPassed / 25f, markerRatio = 0.8f)
    }

    Spacer(Modifier.height(12.dp))
    if (pendingReviews.isNotEmpty()) {
        QCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Menunggu review", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        pendingReviews.joinToString(", ") { "Surah ${it.surah}" },
                        fontSize = 16.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    )
                }
                StatusPill("${pendingReviews.size} setoran", Tone.DATA)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Kamu tetap bisa menyetor surah lain sambil menunggu penilaian Pementor.",
                fontSize = 11.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
    }
    when {
        next != null -> QCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Setoran berikutnya", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("${next.latin} · ${next.ayah} ayat", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                }
                Text(next.arabic, style = QuranTextStyles.arabicSurahTitle, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                if (uploading) "Mengunggah…" else "Setor surah ini",
                onClick = { if (!uploading) surahToSetor = next },
                enabled = !uploading,
            )
        }
        else -> QCard {
            Text("Seluruh 25 surah wajib telah lulus.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
        }
    }

    Spacer(Modifier.height(16.dp))
    QSearchField(query, { query = it }, placeholder = "Cari surah atau nomor")
    Spacer(Modifier.height(8.dp))
    FilterChips(listOf("Semua", "Lulus", "Menunggu review", "Perlu perbaikan", "Belum setor"), tab, { tab = it })
    Spacer(Modifier.height(4.dp))

    val rows = Sample.memorizations.mapNotNull { mem ->
        val surah = Sample.surahs.firstOrNull { it.number == mem.surah } ?: return@mapNotNull null
        SurahRowData(
            number = surah.number,
            latin = surah.latin,
            arabic = surah.arabic,
            ayah = surah.ayah,
            passed = mem.passed,
            score = mem.score,
            status = mem.status,
            note = mem.note,
        )
    }.filter {
        when (tab) {
            "Lulus" -> it.status == MemorizationStatus.LULUS
            "Menunggu review" -> it.status == MemorizationStatus.MENUNGGU_REVIEW
            "Perlu perbaikan" -> it.status == MemorizationStatus.PERLU_PERBAIKAN
            "Belum setor" -> it.status == MemorizationStatus.BELUM_SETOR
            else -> true
        }
    }.filter { row ->
        query.isBlank() ||
            row.latin.contains(query.trim(), ignoreCase = true) ||
            row.number.toString() == query.trim()
    }

    QCard(padding = 0) {
        Column {
            rows.forEachIndexed { index, row ->
                if (index > 0) {
                    Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                }
                Box(Modifier.padding(horizontal = 16.dp)) {
                    SurahRow(row) { pilihSurah(row.number) }
                }
            }
            if (rows.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Tidak ada surah yang cocok.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    surahDetail?.let { target ->
        SurahDetailDialog(
            surah = target,
            memorization = memByNumber[target.number],
            onClose = { surahDetail = null },
        )
    }

    surahToSetor?.let { target ->
        SetoranDialog(
            surah = target,
            memorization = memByNumber[target.number],
            busy = uploading,
            onClose = { if (!uploading) surahToSetor = null },
            onSubmit = { bytes, fileName, mime ->
                val profile = Live.profile
                val groupId = Sample.myGroupId
                if (profile == null || groupId == null) {
                    Toast.makeText(context, "Masuk sebagai mahasiswa untuk menyetor", Toast.LENGTH_LONG).show()
                } else if (!uploading) {
                    uploading = true
                    scope.launch {
                        RepoWrite.uploadHafalanVideo(
                            studentId = profile.id,
                            groupId = groupId,
                            surahCatalogId = target.id,
                            bytes = bytes,
                            fileName = fileName,
                            mime = mime,
                        ).onSuccess {
                            Sync.refresh(profile)
                            surahToSetor = null
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal mengunggah video", Toast.LENGTH_LONG).show()
                        }
                        uploading = false
                    }
                }
            },
        )
    }
}

/** Bottom sheet standar untuk seluruh sheet Mahasiswa (hafalan, materi, tugas). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QBottomSheet(
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = cs.surface,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = cs.outlineVariant) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            content()
        }
    }
}

/** Header seragam untuk sheet materi & tugas. */
@Composable
private fun BelajarSheetHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    kicker: String,
    title: String,
    badge: (@Composable () -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cs.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(cs.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = kicker,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSecondaryContainer,
                        maxLines = 1,
                    )
                }
            }
        }
        if (badge != null) {
            Spacer(Modifier.width(8.dp))
            badge()
        }
    }
}

@Composable
private fun SurahDetailDialog(
    surah: id.quranova.app.data.Surah,
    memorization: id.quranova.app.data.Memorization?,
    onClose: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val status = memorization?.status ?: MemorizationStatus.BELUM_SETOR
    val statusPair = memorizationStatusPair(status)

    QBottomSheet(onClose = onClose) {
        HafalanSheetHeader(
            surah = surah,
            subtitle = "${surah.ayah} ayat · ${status.label}",
            badge = statusPair,
        )

        if (!memorization?.note.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            HafalanNoteBlock(memorization = memorization, status = status)
        }

        if (memorization?.score != null) {
            Spacer(Modifier.height(14.dp))
            QCard(padding = 14) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Nilai setoran", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(fmtScore(memorization.score), fontFamily = GeistMono, fontSize = 20.sp, color = cs.onSurface)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SecondaryButton("Tutup", onClick = onClose)
    }
}

/** Header seragam untuk seluruh sheet hafalan (detail & setoran). */
@Composable
private fun HafalanSheetHeader(
    surah: id.quranova.app.data.Surah,
    subtitle: String,
    badge: SemanticColorPair,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(QBrush.hero),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = surah.number.toString(),
                fontFamily = GeistMono,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = HeroOnDarkPrimary,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = surah.latin,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(badge.container)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = badge.onContainer,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = surah.arabic,
            style = QuranTextStyles.arabicSurahTitle,
            color = cs.onSurface,
        )
    }
}

/** Catatan Pementor seragam: revisi pakai container merah, catatan lain netral. */
@Composable
private fun HafalanNoteBlock(
    memorization: id.quranova.app.data.Memorization?,
    status: MemorizationStatus,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val isRevision = status == MemorizationStatus.PERLU_PERBAIKAN
    val noteBg = if (isRevision) ext.hafalanRevisi.container else cs.surfaceVariant
    val noteFg = if (isRevision) ext.hafalanRevisi.onContainer else cs.onSurface
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(noteBg)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (isRevision) "Catatan perbaikan Pementor" else "Catatan Pementor",
                style = MaterialTheme.typography.labelMedium,
                color = noteFg,
                modifier = Modifier.weight(1f),
            )
            if (memorization?.score != null) {
                Text(
                    "Nilai ${fmtScore(memorization.score)}",
                    fontFamily = GeistMono,
                    fontSize = 11.sp,
                    color = noteFg,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            memorization?.note.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = noteFg,
        )
    }
}

@Composable
private fun memorizationStatusPair(status: MemorizationStatus): SemanticColorPair {
    val ext = LocalExtendedColors.current
    return when (status) {
        MemorizationStatus.LULUS -> ext.hafalanLulus
        MemorizationStatus.MENUNGGU_REVIEW -> ext.hafalanReview
        MemorizationStatus.PERLU_PERBAIKAN -> ext.hafalanRevisi
        MemorizationStatus.BELUM_SETOR -> ext.hafalanBelum
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetoranDialog(
    surah: id.quranova.app.data.Surah,
    memorization: id.quranova.app.data.Memorization? = null,
    busy: Boolean,
    onClose: () -> Unit,
    onSubmit: (ByteArray, String, String) -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pickedName by remember { mutableStateOf<String?>(null) }
    var pickedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pickedMime by remember { mutableStateOf("video/mp4") }
    var error by remember { mutableStateOf<String?>(null) }

    fun readUri(uri: Uri) {
        runCatching {
            val resolver = context.contentResolver
            var name = "setoran-${surah.number}.mp4"
            val mime = resolver.getType(uri) ?: "video/mp4"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) name = c.getString(idx) ?: name
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            if (bytes.isEmpty()) {
                error = "Berkas kosong atau tidak dapat dibaca"
            } else {
                pickedName = name
                pickedBytes = bytes
                pickedMime = mime
                error = null
            }
        }.onFailure { error = it.friendlyMessage("Gagal membaca berkas video. Silakan pilih berkas lain.") }
    }

    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) readUri(uri)
    }
    val recordVideo = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && uri != null) {
            readUri(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onClose() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = cs.surface,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = cs.outlineVariant) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            val status = memorization?.status ?: MemorizationStatus.BELUM_SETOR
            HafalanSheetHeader(
                surah = surah,
                subtitle = "${surah.ayah} ayat · ${if (status == MemorizationStatus.BELUM_SETOR) "Setoran video" else status.label}",
                badge = memorizationStatusPair(status),
            )

            if (!memorization?.note.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                HafalanNoteBlock(memorization = memorization, status = status)
            }

            Spacer(Modifier.height(18.dp))

            if (pickedBytes != null) {
                val sizeLabel = if (pickedBytes!!.size < 1024 * 1024) {
                    "${(pickedBytes!!.size / 1024).coerceAtLeast(1)} KB"
                } else {
                    "${fmt1(pickedBytes!!.size / (1024.0 * 1024.0))} MB"
                }
                QCard(padding = 14) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TintedIconBox(Lucide.Video)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                pickedName ?: "video.mp4",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "$sizeLabel · siap dikirim",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        TextAction("Ganti", onClick = { pickedBytes = null; pickedName = null })
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    if (busy) "Mengunggah…" else "Kirim setoran",
                    onClick = { pickedBytes?.let { onSubmit(it, pickedName ?: "video.mp4", pickedMime) } },
                    enabled = !busy,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Kartu Rekam Video (Navy-Slate Hero)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(QBrush.hero)
                            .clickable {
                                val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
                                    putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 1)
                                }
                                if (intent.resolveActivity(context.packageManager) != null) {
                                    recordVideo.launch(intent)
                                } else {
                                    Toast.makeText(context, "Kamera tidak tersedia, unggah dari galeri", Toast.LENGTH_LONG).show()
                                }
                            }
                            .padding(vertical = 18.dp, horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(HeroChipBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Lucide.Video,
                                contentDescription = null,
                                tint = HeroOnDarkPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Rekam video",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = HeroOnDarkPrimary,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Kamera langsung",
                            style = MaterialTheme.typography.labelSmall,
                            color = HeroOnDarkSecondary,
                            maxLines = 1,
                        )
                    }

                    // Kartu Unggah Video (Outlined Surface)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cs.surfaceVariant.copy(alpha = 0.5f))
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp))
                            .clickable { pickVideo.launch(arrayOf("video/*")) }
                            .padding(vertical = 18.dp, horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Lucide.Upload,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Unggah video",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurface,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Dari galeri",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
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
        }
    }
}

@Composable
private fun MaterialDialog(material: Material, onClose: () -> Unit) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val fileType = material.file.substringAfterLast('.').uppercase().take(4).ifBlank { "FILE" }

    QBottomSheet(onClose = onClose) {
        BelajarSheetHeader(
            icon = Lucide.BookOpen,
            kicker = "Pertemuan ${material.meeting} · ${material.date}",
            title = material.title,
            badge = {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(cs.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = fileType,
                        fontFamily = GeistMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onSurfaceVariant,
                    )
                }
            },
        )

        Spacer(Modifier.height(16.dp))
        Text(
            material.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurface,
        )

        Spacer(Modifier.height(16.dp))
        QCard(padding = 14) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TintedIconBox(Lucide.BookOpen)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        material.file,
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Berkas materi · diunggah Pementor",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        if (material.url != null) {
            Spacer(Modifier.height(14.dp))
            PrimaryButton("Buka berkas", onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(material.url))) }
                    .onFailure { Toast.makeText(context, "Tidak ada aplikasi pembuka", Toast.LENGTH_SHORT).show() }
            })
        }

        Spacer(Modifier.height(18.dp))
        SecondaryButton("Tutup", onClick = onClose)
    }
}

@Composable
private fun AssignmentDialog(
    assignment: Assignment,
    localVersion: Int?,
    onClose: () -> Unit,
    onSubmit: (Int, String, String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf(assignment.summary.orEmpty()) }
    var pickedName by remember { mutableStateOf<String?>(null) }
    var pickedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pickedMime by remember { mutableStateOf("application/octet-stream") }
    var uploading by remember { mutableStateOf(false) }
    var fileError by remember { mutableStateOf<String?>(null) }
    val already = assignment.submitted || localVersion != null
    val canResubmit = already && assignment.score == null

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val resolver = context.contentResolver
                var name = "tugas-${assignment.id}"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) name = c.getString(idx) ?: name
                }
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                if (bytes.isEmpty()) {
                    fileError = "Berkas kosong atau tidak dapat dibaca"
                } else {
                    pickedName = name
                    pickedBytes = bytes
                    pickedMime = resolver.getType(uri) ?: "application/octet-stream"
                    fileError = null
                }
            }.onFailure { fileError = it.friendlyMessage("Gagal membaca berkas. Silakan pilih berkas lain.") }
        }
    }

    fun submit(version: Int) {
        val profile = Live.profile
        val aid = assignment.id.toLongOrNull()
        val bytes = pickedBytes
        if (profile == null || aid == null) {
            onSubmit(version, text.trim(), null)
            return
        }
        if (bytes == null) {
            onSubmit(version, text.trim(), null)
            return
        }
        uploading = true
        scope.launch {
            RepoWrite.uploadAssignmentFile(
                assignmentId = aid,
                studentId = profile.id,
                bytes = bytes,
                fileName = pickedName ?: "tugas",
                mime = pickedMime,
            ).onSuccess { url ->
                onSubmit(version, text.trim(), url)
            }.onFailure {
                fileError = it.message ?: "Gagal mengunggah berkas"
            }
            uploading = false
        }
    }
    QBottomSheet(onClose = onClose) {
        val cs = MaterialTheme.colorScheme
        BelajarSheetHeader(
            icon = Lucide.NotebookPen,
            kicker = "Pertemuan ${assignment.meeting} · tenggat ${assignment.due}",
            title = assignment.title,
            badge = when {
                assignment.score != null -> {
                    { StatusPill("Dinilai ${fmtScore(assignment.score)}", Tone.POSITIVE) }
                }
                already -> {
                    { StatusPill("Terkumpul", Tone.NEUTRAL) }
                }
                else -> null
            },
        )
        Spacer(Modifier.height(16.dp))
        Text(
            assignment.instructions,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurface,
        )
        if (assignment.links.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("Tautan tugas", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            assignment.links.forEachIndexed { index, link ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                QCard(padding = 14) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tautan ${index + 1}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                link,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextAction("Buka", onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                            }.onFailure {
                                Toast.makeText(context, "Tidak ada aplikasi pembuka", Toast.LENGTH_SHORT).show()
                            }
                        })
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (already) {
            QCard(padding = 14) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TintedIconBox(Lucide.NotebookPen)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Versi terakhir tersimpan",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (assignment.score != null) "Sudah dinilai Pementor" else "Menunggu penilaian Pementor",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
            if (assignment.feedback != null) {
                Spacer(Modifier.height(12.dp))
                QCard(padding = 14) {
                    Text("Catatan Pementor", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(assignment.feedback, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                }
            }
            if (assignment.fileUrl != null) {
                Spacer(Modifier.height(12.dp))
                QCard(padding = 14) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Berkas terkumpul", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                assignment.fileUrl.substringAfterLast('/'),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextAction("Buka", onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(assignment.fileUrl)))
                            }.onFailure {
                                Toast.makeText(context, "Tidak ada aplikasi pembuka", Toast.LENGTH_SHORT).show()
                            }
                        })
                    }
                }
            }
            if (assignment.version > 0 || localVersion != null) {
                Spacer(Modifier.height(16.dp))
                Text("Riwayat versi", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                QCard(padding = 14) {
                    val current = localVersion ?: assignment.version
                    VersionRow(
                        "v$current",
                        if (assignment.score != null) "Terkumpul · dinilai ${fmtScore(assignment.score)}" else "Terkumpul · menunggu penilaian",
                        isCurrent = true,
                    )
                    if (current > 1) {
                        Spacer(Modifier.height(8.dp))
                        DividerLine()
                        Spacer(Modifier.height(8.dp))
                        VersionRow("v${current - 1}", "Versi sebelumnya · sudah diganti", isCurrent = false)
                    }
                }
            }
        }
        if (!already || canResubmit) {
            Spacer(Modifier.height(16.dp))
            Text(
                if (canResubmit) "Kirim ulang rangkuman" else "Rangkuman",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            AssignmentEditor(text) { text = it }
            Spacer(Modifier.height(6.dp))
            Text(
                "${text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size} kata",
                fontFamily = GeistMono,
                fontSize = 11.sp,
                color = cs.onSurfaceVariant,
            )

            Spacer(Modifier.height(14.dp))
            Text("Lampiran berkas (opsional)", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .border(1.dp, cs.outline, RoundedCornerShape(6.dp))
                    .clickable(enabled = !uploading) {
                        fileError = null
                        picker.launch(
                            arrayOf(
                                "application/pdf",
                                "application/msword",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "application/vnd.ms-powerpoint",
                                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                            ),
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    pickedName ?: "Pilih berkas Word, PDF, atau PPT",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (pickedName != null) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (pickedName != null) {
                    TextAction("Hapus", onClick = { pickedBytes = null; pickedName = null })
                } else {
                    Text("Pilih", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                }
            }
            if (fileError != null) {
                Spacer(Modifier.height(6.dp))
                Text(fileError!!, style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
        }
        Spacer(Modifier.height(18.dp))
        when {
            canResubmit -> {
                PrimaryButton(
                    if (uploading) "Mengunggah…" else "Kirim ulang",
                    onClick = { if (!uploading) submit((localVersion ?: assignment.version) + 1) },
                    enabled = !uploading && (text.trim().isNotEmpty() || pickedBytes != null),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Resubmit diperbolehkan sebelum tenggat ${assignment.due}. Versi lama diarsipkan sebagai riwayat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
            already -> SecondaryButton("Tutup", onClick = onClose)
            else -> {
                PrimaryButton(
                    if (uploading) "Mengunggah…" else "Kumpulkan",
                    onClick = { if (!uploading) submit((localVersion ?: 0) + 1) },
                    enabled = !uploading && (text.trim().isNotEmpty() || pickedBytes != null),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Terkumpul sebelum ${assignment.due}. Resubmit diperbolehkan selama belum dinilai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AssignmentEditor(text: String, onChange: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp)
            .background(cs.surface, MaterialTheme.shapes.medium)
            .border(1.dp, cs.outline, MaterialTheme.shapes.medium)
            .padding(14.dp),
    ) {
        if (text.isEmpty()) {
            Text("Tulis rangkuman 300–500 kata, atau tempel tautan berkas.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        }
        BasicTextField(
            value = text,
            onValueChange = onChange,
            textStyle = TextStyle(fontFamily = Geist, fontSize = 14.sp, lineHeight = 21.sp, color = cs.onSurface),
            cursorBrush = SolidColor(cs.primary),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun VersionRow(version: String, note: String, isCurrent: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(version, fontFamily = GeistMono, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(36.dp))
        Text(note, fontSize = 12.sp, color = if (isCurrent) androidx.compose.material3.MaterialTheme.colorScheme.onSurface else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        StatusPill(if (isCurrent) "Aktif" else "Arsip", if (isCurrent) Tone.POSITIVE else Tone.NEUTRAL)
    }
}

@Composable
private fun QuizDialog(
    quiz: Quiz,
    onClose: () -> Unit,
    onFinish: (Double, Int, List<Int>) -> Unit,
) {
    if (quiz.questions.isEmpty()) {
        Sheet(onClose = onClose) {
            Text("Kuis latihan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(quiz.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(10.dp))
            Text(
                "Soal untuk kuis ini belum tersedia. Hubungi Pementor untuk menambahkan soal ke Bank Soal lalu publikasikan ulang kuis.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            SecondaryButton("Tutup", onClick = onClose)
        }
        return
    }

    var index by remember { mutableStateOf(0) }
    var answers by remember { mutableStateOf(List(quiz.questions.size) { -1 }) }
    var finished by remember { mutableStateOf(false) }

    val correct = answers.filterIndexed { i, a -> a == quiz.questions[i].correct }.size
    val score = correct * 100.0 / quiz.questions.size

    Sheet(onClose = onClose) {
        if (finished) {
            Text("Kuis selesai", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(fmtScore(score), fontFamily = GeistMono, fontSize = 40.sp, lineHeight = 44.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Text("  dari 100", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text("Benar $correct dari ${quiz.questions.size} soal", fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(
                "Nilai otomatis tersimpan ke List Pementoring. Kesempatan pengerjaan sudah habis.",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Simpan & tutup", onClick = { onFinish(score, correct, answers) })
        } else {
            val q = quiz.questions[index]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${index + 1} dari ${quiz.questions.size}", fontFamily = GeistMono, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("${quiz.durationMin} menit", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Text(q.text, fontSize = 20.sp, lineHeight = 28.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(18.dp))
            q.options.forEachIndexed { optionIndex, option ->
                val cs = MaterialTheme.colorScheme
                val selected = answers[index] == optionIndex
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .background(if (selected) cs.primaryContainer else cs.surface, MaterialTheme.shapes.medium)
                        .border(if (selected) 1.5.dp else 1.dp, if (selected) cs.primary else cs.outlineVariant, MaterialTheme.shapes.medium)
                        .clickable {
                            answers = answers.toMutableList().also { it[index] = optionIndex }
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        ('A' + optionIndex).toString(),
                        fontFamily = GeistMono,
                        fontSize = 12.sp,
                        color = if (selected) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.width(24.dp),
                    )
                    Text(
                        option,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            PrimaryButton(
                if (index == quiz.questions.lastIndex) "Selesai" else "Lanjut",
                onClick = {
                    if (index == quiz.questions.lastIndex) finished = true else index += 1
                },
                enabled = answers[index] >= 0,
            )
        }
    }
}

@Composable
private fun Sheet(onClose: () -> Unit, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = cs.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("QURANOVA", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Lucide.X, contentDescription = "Tutup", tint = cs.primary, modifier = Modifier.size(22.dp))
                    }
                }
                content()
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
