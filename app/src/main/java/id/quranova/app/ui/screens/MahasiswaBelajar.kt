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
import com.composables.icons.lucide.ListChecks
import com.composables.icons.lucide.Inbox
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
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
    val context = LocalContext.current
    var tab by remember { mutableStateOf(initialTab) }
    var openMaterial by remember { mutableStateOf<Material?>(null) }
    var openTask by remember { mutableStateOf<Assignment?>(null) }
    var openQuiz by remember { mutableStateOf<Quiz?>(null) }

    fun openLink(url: String) {
        runCatching {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
        }.onFailure { Toast.makeText(context, "Tautan tidak valid atau tidak ada aplikasi pembuka", Toast.LENGTH_LONG).show() }
    }

    PageHead(
        "Materi & tugas",
        "${p.tugasDone} dari ${Sample.assignments.size} tugas dinilai · ${p.quizDone} dari ${Sample.quizzes.size} kuis dinilai",
    )
    UnderlineTabs(listOf("Tugas", "Materi", "Kuis"), tab, { tab = it })
    Spacer(Modifier.height(14.dp))

    when (tab) {
        "Materi" -> {
            if (Sample.materials.isEmpty()) {
                EmptyFrame("Belum ada materi dari Pementor")
            } else {
                if (Sample.materials.any { it.title.isBlank() }) {
                    Text(
                        "Sebagian data materi tidak lengkap (judul kosong).",
                        fontSize = 12.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                }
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
                                    Text(
                                        material.title.ifBlank { "(Judul materi kosong)" },
                                        fontSize = 14.sp,
                                        lineHeight = 19.sp,
                                        fontStyle = if (material.title.isBlank()) FontStyle.Italic else FontStyle.Normal,
                                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                                    )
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
                QCard(modifier = Modifier.padding(bottom = 10.dp)) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { openTask = assignment },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Tugas",
                                fontSize = 11.sp,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (assignment.score != null) {
                                StatusPill("Dinilai ${fmtScore(assignment.score)}", Tone.POSITIVE)
                            } else {
                                StatusPill("Belum dinilai", Tone.NEUTRAL)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            assignment.title.ifBlank { "(Judul tugas kosong)" },
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            fontStyle = if (assignment.title.isBlank()) FontStyle.Italic else FontStyle.Normal,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Tenggat ${assignment.due}", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        TextAction("Lihat detail", onClick = { openTask = assignment })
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
                QCard(modifier = Modifier.padding(bottom = 10.dp)) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { openQuiz = quiz },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Kuis · Google Form",
                                fontSize = 11.sp,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (quiz.score != null) {
                                StatusPill("Nilai ${fmtScore(quiz.score)}", Tone.POSITIVE)
                            } else {
                                StatusPill("Belum dinilai", Tone.NEUTRAL)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            quiz.title.ifBlank { "(Judul kuis kosong)" },
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            fontStyle = if (quiz.title.isBlank()) FontStyle.Italic else FontStyle.Normal,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Tenggat ${quiz.due}", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        TextAction("Lihat detail", onClick = { openQuiz = quiz })
                    }
                }
            }
        }
    }

    openMaterial?.let { material ->
        MaterialDialog(material, onClose = { openMaterial = null })
    }
    openTask?.let { assignment ->
        TugasDetailSheet(assignment, onClose = { openTask = null }, onOpenLink = ::openLink)
    }
    openQuiz?.let { quiz ->
        KuisDetailSheet(quiz, onClose = { openQuiz = null }, onOpenLink = ::openLink)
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
    fallbackTitle: String = "Detail",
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
                text = title.ifBlank { fallbackTitle },
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = if (title.isBlank()) FontWeight.SemiBold else FontWeight.Bold,
                    fontStyle = if (title.isBlank()) FontStyle.Italic else FontStyle.Normal,
                ),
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
        if (material.summary.isBlank()) {
            EmptyInfo("Ringkasan materi belum diisi oleh Pementor.")
        } else {
            Text(
                material.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurface,
            )
        }

        Spacer(Modifier.height(16.dp))
        QCard(padding = 14) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TintedIconBox(Lucide.BookOpen)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        material.file.ifBlank { "(Berkas materi kosong)" },
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                        fontStyle = if (material.file.isBlank()) FontStyle.Italic else FontStyle.Normal,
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
private fun TugasDetailSheet(
    assignment: Assignment,
    onClose: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var openSubmit by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(assignment.submissionNote.orEmpty()) }
    var fileName by remember { mutableStateOf<String?>(null) }
    var fileBytes by remember { mutableStateOf<ByteArray?>(null) }
    var fileMime by remember { mutableStateOf("application/octet-stream") }
    var error by remember { mutableStateOf<String?>(null) }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val resolver = context.contentResolver
                var name = "berkas-tugas"
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && c.moveToFirst()) name = c.getString(idx) ?: name
                }
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                if (bytes.isEmpty()) {
                    error = "Berkas kosong atau tidak dapat dibaca"
                } else {
                    fileBytes = bytes
                    fileName = name
                    fileMime = resolver.getType(uri) ?: "application/octet-stream"
                    error = null
                }
            }.onFailure { error = it.friendlyMessage("Gagal membaca berkas. Silakan pilih berkas lain.") }
        }
    }

    QBottomSheet(onClose = { if (!sending) onClose() }) {
        BelajarSheetHeader(
            icon = Lucide.NotebookPen,
            kicker = if (assignment.meeting > 0) "Pertemuan ${assignment.meeting}" else "Tugas",
            title = assignment.title,
            badge = {
                if (assignment.score != null) {
                    StatusPill("Dinilai ${fmtScore(assignment.score)}", Tone.POSITIVE)
                } else {
                    StatusPill("Belum dinilai", Tone.NEUTRAL)
                }
            },
            fallbackTitle = "Tugas",
        )

        Spacer(Modifier.height(16.dp))
        QCard(padding = 14) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tenggat", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(assignment.due.ifBlank { "—" }, fontFamily = GeistMono, fontSize = 14.sp, color = cs.onSurface)
            }
        }

        if (assignment.instructions.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text("Instruksi", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(
                assignment.instructions,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurface,
            )
        } else {
            Spacer(Modifier.height(14.dp))
            EmptyInfo("Instruksi belum diisi oleh Pementor.")
        }

        if (!assignment.feedback.isNullOrBlank()) {
            Spacer(Modifier.height(16.dp))
            QCard(padding = 14) {
                Text("Catatan Pementor", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(assignment.feedback, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
            }
        }

        if (assignment.links.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                if (assignment.links.size > 1) "Buka tautan utama" else "Buka tautan tugas",
                onClick = { onOpenLink(assignment.links.first()) },
            )
            assignment.links.drop(1).forEachIndexed { i, link ->
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Tautan ${i + 2}", onClick = { onOpenLink(link) })
            }
        } else {
            Spacer(Modifier.height(14.dp))
            EmptyInfo("Tautan tugas belum dilampirkan oleh Pementor.")
        }

        Spacer(Modifier.height(18.dp))
        Text("Kumpulkan tugas", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        if (assignment.submitted && !openSubmit) {
            Text(
                assignment.submissionNote?.takeIf { it.isNotBlank() } ?: "Terkirim tanpa komentar",
                style = MaterialTheme.typography.bodyMedium,
                color = if (assignment.submissionNote.isNullOrBlank()) cs.onSurfaceVariant else cs.onSurface,
            )
            val submittedWhen = assignment.submittedAt?.takeIf { it.isNotBlank() }
            val oldFile = !assignment.submissionFileUrl.isNullOrBlank()
            if (submittedWhen != null || oldFile) {
                Spacer(Modifier.height(4.dp))
                Text(
                    listOfNotNull(
                        submittedWhen?.let { "Dikirim $it" },
                        if (oldFile) "Ada berkas lampiran" else null,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!assignment.submissionFileUrl.isNullOrBlank()) {
                    TextAction("Buka berkas", onClick = { onOpenLink(assignment.submissionFileUrl) })
                    Spacer(Modifier.width(12.dp))
                }
                TextAction("Ubah", onClick = { openSubmit = true })
            }
        } else if (openSubmit) {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                enabled = !sending,
                placeholder = { Text("Komentar untuk Pementor (opsional)") },
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Upload, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    fileName ?: assignment.submissionFileUrl?.substringAfterLast('/') ?: "Tanpa berkas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (fileName != null || !assignment.submissionFileUrl.isNullOrBlank()) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextAction(if (fileName == null) "Pilih berkas" else "Ganti", onClick = { if (!sending) pickFile.launch(arrayOf("*/*")) })
            }
            error?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                if (sending) "Mengirim…" else "Kirim ke Pementor",
                enabled = !sending && (note.isNotBlank() || fileBytes != null || !assignment.submissionFileUrl.isNullOrBlank()),
                onClick = {
                    val profile = Live.profile
                    val assignmentId = assignment.id.toLongOrNull()
                    if (profile == null || assignmentId == null) {
                        error = "Data tugas tidak lengkap."
                    } else if (note.isBlank() && fileBytes == null && assignment.submissionFileUrl.isNullOrBlank()) {
                        error = "Isi komentar atau pilih berkas."
                    } else {
                        sending = true
                        error = null
                        scope.launch {
                            runCatching {
                                var url = assignment.submissionFileUrl
                                val bytes = fileBytes
                                if (bytes != null) {
                                    url = RepoWrite.uploadSubmissionFile(
                                        studentId = profile.id,
                                        assignmentId = assignmentId,
                                        bytes = bytes,
                                        fileName = fileName ?: "berkas-tugas",
                                        mime = fileMime,
                                    ).getOrThrow()
                                }
                                RepoWrite.saveSubmission(assignmentId, note, url).getOrThrow()
                                url
                            }.onSuccess { savedUrl ->
                                Live.assignments = Live.assignments.map {
                                    if (it.id == assignment.id) it.withSubmission(note.trim().ifBlank { null }, savedUrl ?: it.submissionFileUrl, null) else it
                                }
                                sending = false
                                openSubmit = false
                                fileBytes = null
                                fileName = null
                                onClose()
                                Live.profile?.let { p -> scope.launch { Sync.refresh(p) } }
                                Toast.makeText(context, "Tugas terkirim ke Pementor", Toast.LENGTH_SHORT).show()
                            }.onFailure { e ->
                                sending = false
                                error = e.friendlyMessage("Gagal mengirim tugas. Silakan coba lagi.")
                            }
                        }
                    }
                },
            )
            if (assignment.submitted) {
                Spacer(Modifier.height(4.dp))
                TextAction("Batal", onClick = { if (!sending) { openSubmit = false; error = null } }, color = cs.onSurfaceVariant)
            }
        } else {
            PrimaryButton("Kirim komentar / berkas", onClick = { openSubmit = true })
        }

        Spacer(Modifier.height(18.dp))
        SecondaryButton("Tutup", onClick = { if (!sending) onClose() })
    }
}

@Composable
private fun KuisDetailSheet(
    quiz: Quiz,
    onClose: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    QBottomSheet(onClose = onClose) {
        BelajarSheetHeader(
            icon = Lucide.ListChecks,
            kicker = "Kuis · Google Form",
            title = quiz.title,
            badge = {
                if (quiz.score != null) {
                    StatusPill("Nilai ${fmtScore(quiz.score)}", Tone.POSITIVE)
                } else {
                    StatusPill("Belum dinilai", Tone.NEUTRAL)
                }
            },
            fallbackTitle = "Kuis",
        )

        Spacer(Modifier.height(16.dp))
        QCard(padding = 14) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tenggat", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(quiz.due.ifBlank { "—" }, fontFamily = GeistMono, fontSize = 14.sp, color = cs.onSurface)
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Kerjakan kuis ini lewat Google Form, lalu Pementor akan mengisi nilaimu.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )

        if (quiz.link.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            PrimaryButton("Buka Google Form", onClick = { onOpenLink(quiz.link) })
        } else {
            Spacer(Modifier.height(14.dp))
            EmptyInfo("Tautan kuis belum dilampirkan oleh Pementor.")
        }

        Spacer(Modifier.height(18.dp))
        SecondaryButton("Tutup", onClick = onClose)
    }
}

@Composable
private fun EmptyInfo(text: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(cs.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Inbox, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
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
