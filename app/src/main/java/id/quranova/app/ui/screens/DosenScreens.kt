package id.quranova.app.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.X
import id.quranova.app.ui.components.QHeroCard
import id.quranova.app.ui.components.TintedIconBox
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.quranova.app.data.Gender
import id.quranova.app.data.Live
import id.quranova.app.data.Assignment
import id.quranova.app.data.Progress
import id.quranova.app.data.TaskGrade
import id.quranova.app.data.Quiz
import id.quranova.app.data.RepoWrite
import id.quranova.app.data.Sample
import id.quranova.app.data.Sync
import id.quranova.app.data.Weights
import id.quranova.app.data.letterFor
import id.quranova.app.ui.components.DistributionBars
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.EmptyFrame
import id.quranova.app.ui.components.FilterChips
import id.quranova.app.ui.components.PageHead
import id.quranova.app.ui.components.PrimaryButton
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.QBottomSheet
import id.quranova.app.ui.components.QConfirmDialog
import id.quranova.app.ui.components.QField
import id.quranova.app.ui.components.QSearchField
import id.quranova.app.ui.components.ScoreBarRow
import id.quranova.app.ui.components.SecondaryButton
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.SheetHeader
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.TextAction
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.components.fmt1
import id.quranova.app.ui.components.fmtScore
import id.quranova.app.ui.theme.Geist
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.Q
import kotlinx.coroutines.launch

@Composable
fun DosenOverviewScreen(
    classShort: String,
    onOpenNilai: () -> Unit,
    onOpenKelas: () -> Unit,
) {
    val w = Sample.weights ?: Weights()
    val allClasses = classShort == "Semua kelas"
    fun classOfGroup(name: String): String =
        Sample.groups.firstOrNull { it.name == name }?.classCode.orEmpty()
    fun classOf(p: Progress): String = p.student.classCode.ifBlank { classOfGroup(p.student.group) }
    val groups = if (allClasses) Sample.groups else Sample.groups.filter { it.classCode.equals(classShort, ignoreCase = true) }
    val groupNames = groups.map { it.name }.toSet()
    val list = if (allClasses) Sample.progress else Sample.progress.filter {
        classOf(it).equals(classShort, ignoreCase = true) || (classOf(it).isBlank() && it.student.group in groupNames)
    }
    val scores = list.map { it.recommended(w) }
    val avg = if (scores.isEmpty()) 0.0 else scores.average()
    val avgHadir = if (list.isEmpty()) 0.0 else list.map { it.attendancePct }.average()
    val avgHafalan = if (list.isEmpty()) 0.0 else list.map { it.hafalanPct }.average()
    val below60 = scores.count { it < 60 }
    val belumSyarat = list.count { it.surahPassed < Sample.weightMinSurah }
    val locked = list.count { it.blockedFromA(w) }
    val letters = listOf("A", "A-", "B+", "B", "B-", "C+", "C", "D", "E")
        .map { l -> l to list.count { it.letter(w) == l } }
        .filter { it.second > 0 }

    val cs = androidx.compose.material3.MaterialTheme.colorScheme
    Spacer(Modifier.height(6.dp))
    QHeroCard(
        eyebrow = "Ringkasan kelas",
        title = classShort,
        subtitle = "${list.size} mahasiswa · ${Sample.classes.size} kelas diampu" +
            if (locked > 0) " · $locked nilai A tertahan" else "",
        pill = "Bobot v${Sample.weightVersion}",
        stats = listOf(
            "Rata-rata" to fmt1(avg),
            "Hadir" to "${fmtScore(avgHadir)}%",
            "Hafalan" to "${fmtScore(avgHafalan)}%",
        ),
        actionLabel = "Tinjau rekap nilai",
        onAction = onOpenNilai,
    )
    val hafalanNote = if (belumSyarat == list.size) {
        "belum ada yang memenuhi syarat hafalan nilai A (${Sample.weightMinSurah} surah)"
    } else {
        "$belumSyarat belum memenuhi syarat hafalan nilai A (${Sample.weightMinSurah} surah)"
    }
    Text(
        "$below60 mahasiswa di bawah 60; $hafalanNote." +
            if (locked > 0) " $locked nilai A tertahan syarat hafalan/mentoring." else "",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    SectionHead("Sebaran nilai rekomendasi")
    QCard {
        if (letters.isEmpty()) {
            EmptyFrame("Belum ada nilai terekap")
        } else {
            DistributionBars(letters, labelWidth = 32)
        }
    }

    SectionHead("Kelompok", action = "Kelas & PJ", onAction = onOpenKelas)
    groups.forEach { group ->
        val members = list.filter { it.student.group == group.name }
        val groupAvg = if (members.isEmpty()) 0.0 else members.map { it.recommended(w) }.average()
        QCard(modifier = Modifier.padding(bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TintedIconBox(Lucide.Users)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(group.name, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    Spacer(Modifier.height(2.dp))
                    Text("${group.mentor} · PJ ${group.pj}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(fmt1(groupAvg), fontFamily = GeistMono, fontSize = 15.sp, color = cs.onSurface)
                    Text("${members.size} mhs", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
            }
        }
    }

    SectionHead("Aktivitas Pementor")
    QCard(padding = 0) {
        val pendingHafalan = Sample.pendingSetoran.size
        val pendingTugas = Sample.taskGrades.size
        if (groups.isEmpty() && pendingHafalan == 0 && pendingTugas == 0) {
            Box(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Belum ada aktivitas kelompok tercatat.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            Column {
                groups.forEachIndexed { index, group ->
                    if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                    val hasMentor = group.mentor.isNotBlank() && group.mentor != "-"
                    MentorActivity(
                        name = if (hasMentor) group.mentor else "Pementor belum ditetapkan",
                        activity = "${group.members} mahasiswa terdaftar · PJ ${group.pj}",
                        group = group.name,
                        tone = if (hasMentor) Tone.POSITIVE else Tone.WARNING,
                        pill = if (hasMentor) "Aktif" else "Menunggu",
                    )
                }
                if (pendingHafalan > 0) {
                    if (groups.isNotEmpty()) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                    MentorActivity(
                        name = "Setoran hafalan",
                        activity = "$pendingHafalan setoran video menunggu verifikasi Pementor",
                        group = "Semua kelompok",
                        tone = Tone.WARNING,
                        pill = "$pendingHafalan menunggu",
                    )
                }
                if (pendingTugas > 0) {
                    if (groups.isNotEmpty() || pendingHafalan > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                    MentorActivity(
                        name = "Tugas & kuis",
                        activity = "$pendingTugas nilai tugas/kuis sudah diisi Pementor",
                        group = "Semua kelompok",
                        tone = Tone.NEUTRAL,
                        pill = "$pendingTugas nilai",
                    )
                }
            }
        }
    }
}

@Composable
private fun MentorActivity(name: String, activity: String, group: String, tone: Tone, pill: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text("$group · $activity", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StatusPill(pill, tone)
    }
}

@Composable
fun DosenNilaiScreen(classShort: String) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val w = Sample.weights ?: Weights()
    val assignedClasses = Sample.classes.map { it.short }.distinct()
    val classOptions = when {
        assignedClasses.size > 1 -> listOf("Semua kelas") + assignedClasses
        assignedClasses.size == 1 -> assignedClasses
        else -> listOf(classShort)
    }
    var selectedClass by remember(classOptions) { mutableStateOf(classOptions.first()) }
    var tab by remember { mutableStateOf("Semua") }
    var query by remember { mutableStateOf("") }
    var openStudent by remember { mutableStateOf<Progress?>(null) }
    var confirmAll by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val approved = Sample.approvedGrades
    val notes = remember { mutableStateMapOf<String, String>() }

    val groupToClass = Sample.groups.associate { it.name to it.classCode.replace('-', ' ') }
    fun classOf(p: Progress): String =
        p.student.classCode.ifBlank { groupToClass[p.student.group].orEmpty() }

    val all = if (selectedClass == "Semua kelas") {
        Sample.progress
    } else {
        Sample.progress.filter { p ->
            classOf(p).equals(selectedClass, ignoreCase = true)
        }
    }

    val list = all.filter {
        when (tab) {
            "Ikhwan" -> it.student.gender == Gender.IKHWAN
            "Akhwat" -> it.student.gender == Gender.AKHWAT
            "Di bawah 60" -> it.recommended(w) < 60
            else -> true
        }
    }.filter { p ->
        query.isBlank() ||
            p.student.name.contains(query.trim(), ignoreCase = true) ||
            p.student.nim.contains(query.trim()) ||
            classOf(p).contains(query.trim(), ignoreCase = true)
    }.sortedByDescending { it.recommended(w) }

    val avg = if (all.isEmpty()) 0.0 else all.map { it.recommended(w) }.average()
    val approvedCount = all.count { it.student.id.toLongOrNull() in approved }

    PageHead("Rekap nilai", "$selectedClass · ${all.size} mahasiswa · bobot v${Sample.weightVersion}")

    if (classOptions.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        Text(
            "Filter kelas yang diampu (${assignedClasses.size.coerceAtLeast(1)} kelas)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        FilterChips(classOptions, selectedClass, { selectedClass = it })
    }

    Text(
        "${all.count { it.recommended(w) < 60 }} mahasiswa di bawah 60. $approvedCount dari ${all.size} nilai sudah disahkan. " +
            "Kontribusi 20% ke Agama dihitung dari nilai akhir.",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    Spacer(Modifier.height(14.dp))
    if (all.isEmpty()) {
        QCard {
            Text("Belum ada mahasiswa pada kelas ini.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        QCard(padding = 0) {
            Row(Modifier.fillMaxWidth()) {
                MiniStat("Rata-rata", fmt1(avg), Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
                MiniStat("Tertinggi", fmt1(all.maxOf { it.recommended(w) }), Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
                MiniStat("Terendah", fmt1(all.minOf { it.recommended(w) }), Modifier.weight(1f))
            }
        }
    }

    SectionHead("Sebaran huruf")
    QCard {
        val dist = listOf("A", "A-", "B+", "B", "B-", "C+", "C", "D", "E")
            .map { letter ->
                letter to list.count { p -> letterFor(p.recommended(w), p.surahPassed, p.mentorScore) == letter }
            }
            .filter { it.second > 0 }
        if (dist.isEmpty()) {
            Text("Belum ada nilai pada filter ini.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            DistributionBars(dist)
        }
    }

    Spacer(Modifier.height(14.dp))
    QSearchField(query, { query = it }, placeholder = "Cari nama atau NIM")
    Spacer(Modifier.height(8.dp))
    FilterChips(listOf("Semua", "Ikhwan", "Akhwat", "Di bawah 60"), tab, { tab = it })
    Spacer(Modifier.height(4.dp))

    QCard(padding = 0) {
        Column {
            list.forEachIndexed { index, p ->
                if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                val score = p.recommended(w)
                val letter = letterFor(score, p.surahPassed, p.mentorScore)
                val studentCls = classOf(p)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { openStudent = p }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.student.name, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                            if (selectedClass == "Semua kelas" && studentCls.isNotBlank()) {
                                Spacer(Modifier.width(6.dp))
                                StatusPill(studentCls, Tone.DATA)
                            }
                            if (score >= 85 && letter != "A") {
                                Spacer(Modifier.width(6.dp))
                                StatusPill("A terkunci", Tone.WARNING)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${p.student.nim} · ${p.hadir}/${p.meetingsHeld} hadir · ${p.surahPassed}/25 surah",
                            fontSize = 10.sp,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(fmt1(score), fontFamily = GeistMono, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(6.dp))
                    Text(letter, fontSize = 12.sp, color = if (score < 60) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(22.dp))
                    Spacer(Modifier.width(4.dp))
                    StatusPill(if (p.student.id.toLongOrNull() in approved) "Sah" else "Draf", if (p.student.id.toLongOrNull() in approved) Tone.POSITIVE else Tone.NEUTRAL)
                }
            }
            if (list.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Tidak ada mahasiswa pada filter ini.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    PrimaryButton(
        if (approvedCount == all.size) "Semua nilai disahkan" else "Sahkan ${all.size - approvedCount} nilai",
        onClick = { confirmAll = true },
        enabled = approvedCount < all.size,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        "Pengesahan menetapkan nilai akhir dan kontribusi 20% ke SIAKAD. Setelah sah, nilai tidak dapat diubah Pementor.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    )

    openStudent?.let { p ->
        DosenGradeSheet(
            p = p,
            w = w,
            isApproved = p.student.id.toLongOrNull() in approved,
            notes = notes,
            onClose = { openStudent = null },
            onApprove = {
                val profile = Live.profile
                val uid = p.student.id.toLongOrNull()
                val gid = Live.groups.firstOrNull { it.name == p.student.group }?.id?.toLongOrNull()
                if (profile == null || uid == null || gid == null) {
                    Toast.makeText(context, "Tidak bisa mengesahkan nilai saat ini", Toast.LENGTH_LONG).show()
                } else if (!busy) {
                    busy = true
                    val score = p.recommended(w)
                    val letter = letterFor(score, p.surahPassed, p.mentorScore)
                    val preKey = "${p.student.id}:pre"
                    val postKey = "${p.student.id}:post"
                    scope.launch {
                        RepoWrite.dosenApproveGrades(
                            listOf(
                                RepoWrite.GradeRow(
                                    studentId = uid,
                                    groupId = gid,
                                    score = score,
                                    letter = letter,
                                    weightVersion = Sample.weightVersion,
                                    preNotes = notes[preKey],
                                    postNotes = notes[postKey],
                                ),
                            ),
                        ).onSuccess {
                            Sync.refresh(profile)
                            openStudent = null
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal mengesahkan nilai", Toast.LENGTH_LONG).show()
                        }
                        busy = false
                    }
                }
            },
        )
    }
    if (confirmAll) {
        QConfirmDialog(
            title = "Sahkan seluruh nilai?",
            body = "Nilai akhir ${all.size} mahasiswa akan ditetapkan dengan bobot v${Sample.weightVersion}. Tindakan ini tercatat atas nama Dosen Pengampu.",
            confirm = "Sahkan semua",
            onConfirm = {
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Tidak bisa mengesahkan nilai saat ini", Toast.LENGTH_LONG).show()
                    confirmAll = false
                } else if (!busy) {
                    busy = true
                    val rows = all.mapNotNull { p ->
                        val uid = p.student.id.toLongOrNull() ?: return@mapNotNull null
                        val gid = Live.groups.firstOrNull { it.name == p.student.group }?.id?.toLongOrNull()
                            ?: return@mapNotNull null
                        val score = p.recommended(w)
                        RepoWrite.GradeRow(
                            studentId = uid,
                            groupId = gid,
                            score = score,
                            letter = letterFor(score, p.surahPassed, p.mentorScore),
                            weightVersion = Sample.weightVersion,
                            preNotes = notes["${p.student.id}:pre"],
                            postNotes = notes["${p.student.id}:post"],
                        )
                    }
                    if (rows.isEmpty()) {
                        Toast.makeText(context, "Tidak ada mahasiswa untuk disahkan", Toast.LENGTH_LONG).show()
                        busy = false
                        confirmAll = false
                    } else {
                        scope.launch {
                            RepoWrite.dosenApproveGrades(rows)
                                .onSuccess {
                                    Sync.refresh(profile)
                                    confirmAll = false
                                }
                                .onFailure {
                                    Toast.makeText(context, it.message ?: "Gagal mengesahkan nilai", Toast.LENGTH_LONG).show()
                                }
                            busy = false
                        }
                    }
                }
            },
            onDismiss = { if (!busy) confirmAll = false },
        )
    }
}

@Composable
private fun DosenGradeSheet(
    p: Progress,
    w: Weights,
    isApproved: Boolean,
    notes: MutableMap<String, String>,
    onClose: () -> Unit,
    onApprove: () -> Unit,
) {
    val score = p.recommended(w)
    val letter = letterFor(score, p.surahPassed, p.mentorScore)
    val preKey = "${p.student.id}:pre"
    val postKey = "${p.student.id}:post"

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
                    Text("Rekap nilai", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Lucide.X, contentDescription = "Tutup", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    }
                }
                Text(p.student.name, fontSize = 22.sp, lineHeight = 28.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text("${p.student.nim} · ${p.student.group}", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(fmt1(score), fontFamily = GeistMono, fontSize = 40.sp, lineHeight = 44.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    Text("  $letter", fontSize = 20.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(bottom = 6.dp))
                    Spacer(Modifier.weight(1f))
                    StatusPill(if (isApproved) "Sah" else "Draf", if (isApproved) Tone.POSITIVE else Tone.NEUTRAL)
                }
                if (score >= 85 && letter != "A") {
                    Spacer(Modifier.height(8.dp))
                    StatusPill("Belum layak A — syarat hafalan/mentoring", Tone.WARNING)
                }
                Spacer(Modifier.height(16.dp))
                QCard {
                    ScoreBarRow("Kehadiran", w.attendance, p.attendancePct)
                    ScoreBarRow("Tugas", w.assignment, p.avgAssignment)
                    ScoreBarRow("Kuis / Google Form", w.quiz, p.avgQuiz)
                    ScoreBarRow("Capaian hafalan", w.memorization, p.hafalanPct)
                    ScoreBarRow("Progres mentoring", w.mentor, p.mentorScore)
                }
                SectionHead("Rincian")
                QCard {
                    DetailRow("Pertemuan hadir", "${p.hadir} dari ${p.meetingsHeld}")
                    DetailRow("Tugas dinilai", "${p.tugasDone} dari ${p.tugasTotal}")
                    DetailRow("Kuis dinilai", "${p.quizDone} dari ${p.quizTotal}")
                    DetailRow("Surah lulus", "${p.surahPassed} dari 25")
                    DetailRow("Nilai mentoring", fmt1(p.mentorScore))
                    DetailRow("Kontribusi SIAKAD ${Sample.weightSiakad}%", fmt1(score * Sample.weightSiakad / 100.0))
                    DetailRow("Bobot berlaku", "v${Sample.weightVersion} · total ${w.total}%")
                }
                SectionHead("Syarat nilai A")
                val unmet = mutableListOf<String>()
                if (p.surahPassed < Sample.weightMinSurah) unmet += "hafalan ${p.surahPassed}/${Sample.weightMinSurah} surah"
                if (p.mentorScore < 60.0) unmet += "mentoring ${fmt1(p.mentorScore)}/60,0"
                if (score < 85) unmet += "nilai ${fmt1(score)}/85,0"
                QCard {
                    Text(
                        if (unmet.isEmpty()) "Seluruh syarat terpenuhi." else "Belum terpenuhi: ${unmet.joinToString(", ")}.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    )
                }
                SectionHead("Catatan uji")
                QCard {
                    DosenNoteField(
                        "Catatan pra-uji",
                        notes[preKey].orEmpty(),
                        { notes[preKey] = it },
                        "Kesiapan hafalan sebelum uji lisan…",
                    )
                    Spacer(Modifier.height(12.dp))
                    DosenNoteField(
                        "Catatan pasca-uji",
                        notes[postKey].orEmpty(),
                        { notes[postKey] = it },
                        "Tindak lanjut setelah uji lisan…",
                    )
                }
                Spacer(Modifier.height(18.dp))
                if (isApproved) {
                    StatusPill("Nilai sudah disahkan", Tone.POSITIVE)
                } else {
                    PrimaryButton("Sahkan nilai", onClick = onApprove)
                    Spacer(Modifier.height(8.dp))
                    Text("Pengesahan atas nama ${Sample.dosen.name}.", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun DosenNoteField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .border(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            if (value.isEmpty()) Text(placeholder, fontSize = 13.sp, lineHeight = 19.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = TextStyle(fontFamily = Geist, fontSize = 14.sp, lineHeight = 20.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(androidx.compose.material3.MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontFamily = GeistMono, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
    }
}

/** Tab Pementor "Tugas & kuis": dua jenis tugas tautan, nilai diisi Pementor per mahasiswa. */
@Composable
fun TugasKuisScreen(groupName: String, groupIdOverride: Long? = null) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showTask by remember { mutableStateOf(false) }
    var editTask by remember { mutableStateOf<Assignment?>(null) }
    var showQuiz by remember { mutableStateOf(false) }
    var editQuiz by remember { mutableStateOf<Quiz?>(null) }
    var gradeTarget by remember { mutableStateOf<Pair<String, Any>?>(null) }
    var deleteTarget by remember { mutableStateOf<Pair<String, Any>?>(null) }
    var busy by remember { mutableStateOf(false) }

    val groupId = groupIdOverride ?: Live.myGroupId
    val allStudents = Sample.students
    val students = remember(allStudents, groupName) { allStudents.filter { it.group == groupName } }
    fun gradesOf(kind: String, id: Long) =
        Sample.taskGrades.filter { it.kind == kind && it.taskId == id }.associateBy { it.studentId }

    fun publishTask(title: String, description: String, links: List<String>, due: java.time.LocalDate) {
        val profile = Live.profile
        if (profile == null || groupId == null) {
            Toast.makeText(context, "Masuk sebagai Pementor untuk membuat tugas", Toast.LENGTH_LONG).show()
            return
        }
        if (busy) return
        busy = true
        scope.launch {
            RepoWrite.saveTask(groupId, title, description, links, dueIsoFrom(due), editTask?.id?.toLongOrNull())
                .onSuccess {
                    Sync.refresh(profile)
                    showTask = false
                    editTask = null
                    Toast.makeText(context, "Tugas tersimpan", Toast.LENGTH_SHORT).show()
                }
                .onFailure { Toast.makeText(context, it.message ?: "Gagal menyimpan tugas", Toast.LENGTH_LONG).show() }
            busy = false
        }
    }

    fun publishQuiz(title: String, description: String, link: String, due: java.time.LocalDate) {
        val profile = Live.profile
        if (profile == null || groupId == null) {
            Toast.makeText(context, "Masuk sebagai Pementor untuk membuat kuis", Toast.LENGTH_LONG).show()
            return
        }
        if (busy) return
        busy = true
        scope.launch {
            RepoWrite.saveQuiz(groupId, title, description, link, dueIsoFrom(due), editQuiz?.id?.toLongOrNull())
                .onSuccess {
                    Sync.refresh(profile)
                    showQuiz = false
                    editQuiz = null
                    Toast.makeText(context, "Kuis tersimpan", Toast.LENGTH_SHORT).show()
                }
                .onFailure { Toast.makeText(context, it.message ?: "Gagal menyimpan kuis", Toast.LENGTH_LONG).show() }
            busy = false
        }
    }

    PageHead("Tugas & kuis", "$groupName · ${Sample.assignments.size} tugas · ${Sample.quizzes.size} kuis")
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PrimaryButton("Buat tugas", onClick = { editTask = null; showTask = true }, modifier = Modifier.weight(1f))
        SecondaryButton("Buat kuis", onClick = { editQuiz = null; showQuiz = true }, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(6.dp))
    Text(
        "Tugas berisi satu atau lebih tautan; kuis memakai tautan Google Form. Nilai diisi Pementor untuk tiap mahasiswa.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    SectionHead("Tugas")
    if (Sample.assignments.isEmpty()) {
        EmptyFrame("Belum ada tugas. Tekan Buat tugas untuk menerbitkan.")
    } else {
        Sample.assignments.forEach { task ->
            val g = gradesOf("TASK", task.id.toLongOrNull() ?: 0)
            TaskManageCard(
                kind = "TUGAS",
                title = task.title,
                description = task.instructions,
                detail = "Tenggat ${task.due}" + if (task.links.isNotEmpty()) " · ${task.links.size} tautan" else "",
                links = task.links,
                graded = g.size,
                total = students.size,
                onEdit = { editTask = task; showTask = true },
                onGrade = { gradeTarget = "TUGAS" to task },
                onDelete = { deleteTarget = "TUGAS" to task },
            )
        }
    }

    SectionHead("Kuis")
    if (Sample.quizzes.isEmpty()) {
        EmptyFrame("Belum ada kuis. Tekan Buat kuis untuk menautkan Google Form.")
    } else {
        Sample.quizzes.forEach { quiz ->
            val g = gradesOf("QUIZ", quiz.id.toLongOrNull() ?: 0)
            TaskManageCard(
                kind = "KUIS",
                title = quiz.title,
                description = "",
                detail = "Tenggat ${quiz.due}",
                links = listOfNotNull(quiz.link.takeIf { it.isNotBlank() }),
                graded = g.size,
                total = students.size,
                onEdit = { editQuiz = quiz; showQuiz = true },
                onGrade = { gradeTarget = "KUIS" to quiz },
                onDelete = { deleteTarget = "KUIS" to quiz },
            )
        }
    }

    if (showTask) {
        CreateTaskDialog(
            initial = editTask,
            onClose = { if (!busy) { showTask = false; editTask = null } },
            onSave = { title, description, links, due -> publishTask(title, description, links, due) },
        )
    }
    if (showQuiz) {
        CreateQuizDialog(
            initial = editQuiz,
            onClose = { if (!busy) { showQuiz = false; editQuiz = null } },
            onSave = { title, description, link, due -> publishQuiz(title, description, link, due) },
        )
    }
    val target = gradeTarget?.let { (kind, task) ->
        when (task) {
            is Assignment -> Triple(kind, task.id.toLongOrNull() ?: 0, task.title)
            is Quiz -> Triple(kind, task.id.toLongOrNull() ?: 0, task.title)
            else -> null
        }
    }
    target?.let { (kind, taskId, taskTitle) ->
        TaskStudentsSheet(
            kind = kind,
            taskId = taskId,
            title = taskTitle,
            students = students,
            grades = gradesOf(kind, taskId),
            groupId = groupId,
            busy = busy,
            onBusy = { busy = it },
            onClose = { if (!busy) gradeTarget = null },
        )
    }

    deleteTarget?.let { (kind, task) ->
        val taskId = when (task) {
            is Assignment -> task.id.toLongOrNull()
            is Quiz -> task.id.toLongOrNull()
            else -> null
        }
        val taskTitle = when (task) {
            is Assignment -> task.title
            is Quiz -> task.title
            else -> ""
        }
        val label = if (kind == "TUGAS") "tugas" else "kuis"
        QConfirmDialog(
            title = "Hapus $label?",
            body = "\"$taskTitle\" akan dihapus permanen beserta nilai mahasiswa yang sudah masuk untuk $label ini. Rata-rata nilai akan dihitung ulang. Nilai yang sudah disahkan Dosen tidak berubah.",
            confirm = "Hapus",
            danger = true,
            onConfirm = {
                val profile = Live.profile
                if (profile == null || groupId == null || taskId == null) {
                    Toast.makeText(context, "Tidak bisa menghapus saat ini", Toast.LENGTH_LONG).show()
                    deleteTarget = null
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        val result = if (kind == "TUGAS") {
                            RepoWrite.deleteTask(groupId, taskId)
                        } else {
                            RepoWrite.deleteQuiz(groupId, taskId)
                        }
                        result
                            .onSuccess {
                                Sync.refresh(profile)
                                deleteTarget = null
                                Toast.makeText(context, "${label.replaceFirstChar { it.uppercase() }} dihapus", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { Toast.makeText(context, it.message ?: "Gagal menghapus $label", Toast.LENGTH_LONG).show() }
                        busy = false
                    }
                }
            },
            onDismiss = { if (!busy) deleteTarget = null },
        )
    }
}

@Composable
private fun TaskManageCard(
    kind: String,
    title: String,
    description: String,
    detail: String,
    links: List<String>,
    graded: Int,
    total: Int,
    onEdit: () -> Unit,
    onGrade: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    QCard(modifier = Modifier.padding(bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(kind, fontSize = 11.sp, color = cs.primary, modifier = Modifier.weight(1f))
            StatusPill("$graded/$total dinilai", if (total > 0 && graded >= total) Tone.POSITIVE else Tone.NEUTRAL)
        }
        Spacer(Modifier.height(6.dp))
        Text(title, fontSize = 15.sp, lineHeight = 20.sp, color = cs.onSurface)
        Spacer(Modifier.height(4.dp))
        Text(detail, fontSize = 11.sp, color = cs.onSurfaceVariant)
        if (description.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(description, fontSize = 12.sp, lineHeight = 17.sp, color = cs.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        links.firstOrNull()?.let { link ->
            Spacer(Modifier.height(8.dp))
            TextAction("Buka tautan", onClick = {
                runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(link))) }
                    .onFailure { Toast.makeText(context, "Tidak ada aplikasi pembuka", Toast.LENGTH_SHORT).show() }
            })
        }
        Spacer(Modifier.height(4.dp))
        Row {
            TextAction("Isi nilai", onClick = onGrade)
            Spacer(Modifier.width(16.dp))
            TextAction("Ubah", onClick = onEdit)
            Spacer(Modifier.width(16.dp))
            TextAction("Hapus", onClick = onDelete, color = cs.error)
        }
    }
}

@Composable
private fun TaskStudentsSheet(
    kind: String,
    taskId: Long,
    title: String,
    students: List<id.quranova.app.data.Student>,
    grades: Map<Long, TaskGrade>,
    groupId: Long?,
    busy: Boolean,
    onBusy: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var editing by remember { mutableStateOf<id.quranova.app.data.Student?>(null) }

    QBottomSheet(onClose = {
        if (editing != null) {
            if (!busy) editing = null
        } else {
            onClose()
        }
    }) {
        val st = editing
        if (st == null) {
            SheetHeader(
                icon = Lucide.ClipboardList,
                kicker = if (kind == "TUGAS") "Tugas kelompok" else "Kuis kelompok",
                title = title,
                subtitle = if (kind == "TUGAS") "Nilai tugas" else "Nilai kuis",
                onClose = onClose,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "${grades.size} dari ${students.size} mahasiswa sudah dinilai",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            if (students.isEmpty()) {
                EmptyFrame("Belum ada mahasiswa terdaftar di kelompok ini.")
            } else {
                QCard(padding = 0) {
                    Column {
                        students.forEachIndexed { index, student ->
                            if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                            val sid = student.id.toLongOrNull()
                            val g = sid?.let { grades[it] }
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        student.name.ifBlank { student.nim },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        if (g != null) "Nilai ${g.score.toInt().takeIf { g.score % 1.0 == 0.0 } ?: g.score} · ${g.gradedAt}" else "Belum dinilai",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                TextAction(if (g != null) "Ubah" else "Isi", onClick = { editing = student })
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        } else {
            val sid = st.id.toLongOrNull() ?: 0
            val current = grades[sid]
            var score by remember(st) {
                mutableStateOf(
                    current?.score?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
                )
            }
            var feedback by remember(st) { mutableStateOf(current?.feedback.orEmpty()) }
            val value = score.toDoubleOrNull()

            SheetHeader(
                icon = Lucide.ClipboardList,
                kicker = if (kind == "TUGAS") "Tugas · $title" else "Kuis · $title",
                title = st.name.ifBlank { st.nim },
                subtitle = "Isi nilai 0–100 untuk mahasiswa ini",
                onClose = null,
                trailing = {
                    IconButton(
                        onClick = { if (!busy) editing = null },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Lucide.ArrowLeft, contentDescription = "Kembali", tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                },
            )
            Spacer(Modifier.height(18.dp))
            Text("Nilai (0–100)", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.surfaceVariant)
                    .border(1.5.dp, cs.outlineVariant, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    value = score,
                    onValueChange = { input -> score = input.filter { it.isDigit() }.take(3) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = GeistMono, fontSize = 17.sp, color = cs.onSurface),
                    cursorBrush = SolidColor(cs.primary),
                )
            }
            Spacer(Modifier.height(12.dp))
            QFieldInline("Catatan untuk mahasiswa (opsional)", feedback) { feedback = it }
            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                if (busy) "Menyimpan..." else "Simpan nilai",
                onClick = {
                    val profile = Live.profile
                    if (profile == null || groupId == null) {
                        Toast.makeText(context, "Masuk sebagai Pementor untuk menilai", Toast.LENGTH_LONG).show()
                    } else if (value != null) {
                        onBusy(true)
                        scope.launch {
                            RepoWrite.saveTaskGrade(
                                groupId, kind, taskId, sid,
                                value.coerceIn(0.0, 100.0),
                                feedback.trim().ifBlank { null },
                            )
                                .onSuccess {
                                    Sync.refresh(profile)
                                    editing = null
                                }
                                .onFailure {
                                    Toast.makeText(context, it.message ?: "Gagal menyimpan nilai", Toast.LENGTH_LONG).show()
                                }
                            onBusy(false)
                        }
                    }
                },
                enabled = !busy && value != null && value <= 100,
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}

/** Dialog buat/ubah kuis tautan Google Form. */
@Composable
private fun CreateQuizDialog(
    initial: Quiz? = null,
    onClose: () -> Unit,
    onSave: (title: String, description: String, link: String, due: java.time.LocalDate) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var link by remember { mutableStateOf(initial?.link.orEmpty()) }
    val fmt = remember { java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.forLanguageTag("id-ID")) }
    var due by remember {
        mutableStateOf(initial?.due?.let { d -> runCatching { java.time.LocalDate.parse(d, fmt) }.getOrNull() })
    }
    val linkValid = (link.startsWith("http://") || link.startsWith("https://"))
    QBottomSheet(onClose = onClose) {
        SheetHeader(
            icon = Lucide.ClipboardList,
            kicker = "Kuis kelompok",
            title = if (initial == null) "Buat kuis" else "Ubah kuis",
            subtitle = "Tempelkan tautan Google Form. Nilai dikoreksi di luar aplikasi lalu diisi Pementor.",
            onClose = onClose,
        )
        Spacer(Modifier.height(16.dp))
        QField("Judul kuis", title, { title = it }, "Kuis Tajwid — Hukum Nun Sukun")
        Spacer(Modifier.height(10.dp))
        QField("Tautan Google Form", link, { link = it }, "https://forms.gle/...")
        if (link.isNotBlank() && !linkValid) {
            Spacer(Modifier.height(4.dp))
            Text("Tautan harus diawali http:// atau https://", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(14.dp))
        DueDateField(label = "Tenggat", date = due, onPick = { due = it })
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            if (initial == null) "Terbitkan kuis" else "Simpan perubahan",
            onClick = { due?.let { onSave(title.trim(), "", link.trim(), it) } },
            enabled = title.isNotBlank() && linkValid && due != null,
        )
        Spacer(Modifier.height(6.dp))
    }
}
