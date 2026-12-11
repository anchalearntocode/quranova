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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import id.quranova.app.data.PendingSubmission
import id.quranova.app.data.Progress
import id.quranova.app.data.QuestionItem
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
import id.quranova.app.ui.components.QConfirmDialog
import id.quranova.app.ui.components.QField
import id.quranova.app.ui.components.QSearchField
import id.quranova.app.ui.components.ScoreBarRow
import id.quranova.app.ui.components.SecondaryButton
import id.quranova.app.ui.components.SectionHead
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
    val belumSyarat = list.count { it.surahPassed < 20 }
    val locked = list.count { it.blockedFromA(w) }
    val letters = listOf("A", "A-", "B+", "B", "B-", "C+", "C", "D", "E")
        .map { l -> l to list.count { it.letter(w) == l } }
        .filter { it.second > 0 }

    PageHead(
        "Ringkasan kelas",
        if (allClasses) "Semua kelas · ${list.size} mahasiswa · ${Sample.classes.size} kelas diampu"
        else "$classShort · ${list.size} mahasiswa · ${Sample.classes.size} kelas diampu",
    )
    val hafalanNote = if (belumSyarat == list.size) {
        "belum ada yang memenuhi syarat hafalan nilai A (20 surah)"
    } else {
        "$belumSyarat belum memenuhi syarat hafalan nilai A (20 surah)"
    }
    Text(
        "$below60 mahasiswa di bawah 60; $hafalanNote." +
            if (locked > 0) " $locked nilai A tertahan syarat hafalan/mentoring." else "",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    Spacer(Modifier.height(14.dp))
    PrimaryButton("Tinjau rekap nilai", onClick = onOpenNilai)

    Spacer(Modifier.height(14.dp))
    QCard(padding = 0) {
        Row(Modifier.fillMaxWidth()) {
            MiniStat("Rata-rata", fmt1(avg), Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
            MiniStat("Hadir", "${fmtScore(avgHadir)}%", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant))
            MiniStat("Hafalan", "${fmtScore(avgHafalan)}%", Modifier.weight(1f))
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        "Kontribusi 20% ke nilai mata kuliah Agama: rata-rata ${fmt1(avg * 0.2)} dari ${fmt1(avg)}.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    )

    SectionHead("Sebaran nilai rekomendasi")
    QCard {
        if (letters.isEmpty()) {
            Text("Belum ada nilai terekap.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            DistributionBars(letters, labelWidth = 32)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Huruf dihitung dari bobot v${Sample.weightVersion}. A hanya jika ≥20 surah dan mentoring di atas C.",
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    SectionHead("Kelompok", action = "Kelas & PJ", onAction = onOpenKelas)
    groups.forEach { group ->
        val members = list.filter { it.student.group == group.name }
        val groupAvg = if (members.isEmpty()) 0.0 else members.map { it.recommended(w) }.average()
        QCard(modifier = Modifier.padding(bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(group.name, fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(2.dp))
                    Text("${group.mentor} · PJ ${group.pj}", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(fmt1(groupAvg), fontFamily = GeistMono, fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    Text("${members.size} mahasiswa", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    SectionHead("Aktivitas Pementor")
    QCard(padding = 0) {
        val pendingHafalan = Sample.pendingSetoran.size
        val pendingTugas = Sample.pendingSubmissions.size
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
                        name = "Tugas rangkuman",
                        activity = "$pendingTugas kiriman tugas menunggu penilaian",
                        group = "Semua kelompok",
                        tone = Tone.NEUTRAL,
                        pill = "$pendingTugas baru",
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
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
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
                    ScoreBarRow("Tugas rangkuman", w.assignment, p.avgAssignment)
                    ScoreBarRow("Kuis latihan", w.quiz, p.avgQuiz)
                    ScoreBarRow("Capaian hafalan", w.memorization, p.hafalanPct)
                    ScoreBarRow("Progres mentoring", w.mentor, p.mentorScore)
                }
                SectionHead("Rincian")
                QCard {
                    DetailRow("Pertemuan hadir", "${p.hadir} dari ${p.meetingsHeld}")
                    DetailRow("Tugas terkumpul", "${p.tugasDone} dari ${p.tugasTotal}")
                    DetailRow("Kuis selesai", "${p.quizDone} dari ${p.quizTotal}")
                    DetailRow("Surah lulus", "${p.surahPassed} dari 25")
                    DetailRow("Nilai mentoring", fmt1(p.mentorScore))
                    DetailRow("Kontribusi SIAKAD 20%", fmt1(p.siakadContribution(w)))
                    DetailRow("Bobot berlaku", "v1 · total ${w.total}%")
                }
                SectionHead("Syarat nilai A")
                val unmet = mutableListOf<String>()
                if (p.surahPassed < 20) unmet += "hafalan ${p.surahPassed}/20 surah"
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

@Composable
fun DosenBankSoalScreen(classShort: String, groupIdOverride: Long? = null) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Semua") }
    val questions = Sample.questionBank
    val assignments = Sample.assignments
    val groupStudents = Sample.progress.filter { it.student.group == classShort }
    val p = Sample.progress.filter { it.student.group == classShort }.ifEmpty { Sample.progress }
    val missing = p.filter { it.tugasDone < it.tugasTotal }
    val submittedCount = (p.size - missing.size).coerceAtLeast(0)
    var addQuestion by remember { mutableStateOf(false) }
    var createQuiz by remember { mutableStateOf(false) }
    var createTask by remember { mutableStateOf(false) }
    var gradeSub by remember { mutableStateOf<PendingSubmission?>(null) }
    var gradeBusy by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    val topics = listOf("Semua") + questions.map { it.topic }.distinct()
    val filtered = questions.filter { tab == "Semua" || it.topic == tab }
    val active = questions.count { it.active }
    val topTopic = questions.groupBy { it.topic }.map { it.key to it.value.size }.maxByOrNull { it.second }

    PageHead("Bank soal", "$classShort · ${questions.size} soal · $active aktif")
    if (topTopic != null) {
        Spacer(Modifier.height(8.dp))
        InfoLine("Topik terbanyak: ${topTopic.first} (${topTopic.second} soal).")
    }

    Spacer(Modifier.height(16.dp))
    val distTopics = questions.groupBy { it.topic }.map { it.key to it.value.size }.sortedByDescending { it.second }
    if (distTopics.isEmpty()) {
        EmptyFrame("Belum ada soal pada bank soal")
    } else {
        QCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DistributionBars(distTopics)
            }
        }
    }

    SectionHead("Tugas aktif")
    if (assignments.isEmpty()) {
        EmptyFrame("Belum ada tugas aktif pada kelompok $classShort.")
    } else {
        Spacer(Modifier.height(8.dp))
        InfoLine(
            when {
                missing.isEmpty() -> "Seluruh ${p.size} mahasiswa sudah mengumpulkan tugas."
                else -> "$submittedCount dari ${p.size} tugas terkumpul. Belum mengirim: " +
                    missing.joinToString(", ") { it.student.name.substringBefore(' ') } + "."
            },
        )
        Spacer(Modifier.height(12.dp))
        assignments.forEach { task ->
            ActiveTaskCard(task, groupStudents.size)
        }
    }

    SectionHead("Menunggu penilaian")
    val pendingSubs = Sample.pendingSubmissions
    if (pendingSubs.isEmpty()) {
        EmptyFrame("Tidak ada tugas menunggu penilaian.")
    } else {
        QCard(padding = 0) {
            Column {
                pendingSubs.forEachIndexed { index, s ->
                    if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(s.studentName, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${s.assignmentTitle} · v${s.version} · ${s.submittedAt}",
                                fontSize = 11.sp,
                                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextAction("Beri nilai", onClick = { gradeSub = s })
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PrimaryButton("Tambah soal", onClick = { addQuestion = true }, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        SecondaryButton("Buat tugas", onClick = { createTask = true }, modifier = Modifier.weight(1f))
    }

    Spacer(Modifier.height(18.dp))
    FilterChips(topics, tab, { tab = it })
    Spacer(Modifier.height(10.dp))
    QCard(padding = 0) {
        Column {
            filtered.forEachIndexed { index, item ->
                if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        TopicTag(item.topic)
                        Spacer(Modifier.height(6.dp))
                        Text(item.question, fontSize = 13.sp, lineHeight = 18.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Kunci ${item.answer}", fontFamily = GeistMono, fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        StatusPill(if (item.active) "Aktif" else "Nonaktif", if (item.active) Tone.NEUTRAL else Tone.NEGATIVE)
                    }
                }
            }
            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Belum ada soal pada topik ini.", fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))

    if (addQuestion) {
        AddQuestionDialog(
            onClose = { if (!busy) addQuestion = false },
            onSave = { item ->
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Pementor untuk menambah soal", Toast.LENGTH_LONG).show()
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.createQuestion(
                            createdBy = profile.id,
                            topic = item.topic,
                            question = item.question,
                            optionA = item.options.getOrElse(0) { "Opsi A" },
                            optionB = item.options.getOrElse(1) { "Opsi B" },
                            optionC = item.options.getOrElse(2) { "Opsi C" },
                            optionD = item.options.getOrElse(3) { "Opsi D" },
                            answer = item.answer,
                        ).onSuccess {
                            Sync.refresh(profile)
                            tab = "Semua"
                            addQuestion = false
                            Toast.makeText(context, "Soal tersimpan ke Bank Soal", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal menyimpan soal", Toast.LENGTH_LONG).show()
                        }
                        busy = false
                    }
                }
            },
        )
    }
    if (createQuiz) {
        CreateQuizDialog(
            activeCount = active,
            onClose = { if (!busy) createQuiz = false },
            onSave = { quiz ->
                val profile = Live.profile
                val gid = groupIdOverride ?: Live.myGroupId
                if (profile == null || gid == null) {
                    Toast.makeText(context, "Masuk sebagai Pementor untuk membuat kuis", Toast.LENGTH_LONG).show()
                } else if (!busy) {
                    busy = true
                    val now = java.time.OffsetDateTime.now()
                    scope.launch {
                        RepoWrite.createQuiz(
                            groupId = gid,
                            createdBy = profile.id,
                            title = quiz.title,
                            durationMin = quiz.durationMin,
                            startIso = now.toString(),
                            endIso = now.plusDays(7).toString(),
                            questions = questions,
                        ).onSuccess {
                            Sync.refresh(profile)
                            createQuiz = false
                            Toast.makeText(context, "Kuis berhasil dipublikasikan", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal membuat kuis", Toast.LENGTH_LONG).show()
                        }
                        busy = false
                    }
                }
            },
        )
    }
    if (createTask) {
        CreateTaskDialog(
            onClose = { if (!busy) createTask = false },
            onSave = { assignment ->
                val profile = Live.profile
                val gid = groupIdOverride ?: Live.myGroupId
                if (profile == null || gid == null) {
                    Toast.makeText(context, "Masuk sebagai Pementor untuk menerbitkan tugas", Toast.LENGTH_LONG).show()
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.createAssignment(
                            groupId = gid,
                            mentorId = profile.id,
                            title = assignment.title,
                            instructions = assignment.instructions,
                            dueIso = dueIsoFrom(assignment.due),
                            links = assignment.links,
                        ).onSuccess {
                            Sync.refresh(profile)
                            createTask = false
                            Toast.makeText(context, "Tugas diterbitkan", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal menerbitkan tugas", Toast.LENGTH_LONG).show()
                        }
                        busy = false
                    }
                }
            },
        )
    }
    gradeSub?.let { sub ->
        GradeSubmissionDialog(
            item = sub,
            busy = gradeBusy,
            onClose = { if (!gradeBusy) gradeSub = null },
            onSave = { score, feedback ->
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Pementor untuk menilai", Toast.LENGTH_LONG).show()
                } else if (!gradeBusy) {
                    gradeBusy = true
                    scope.launch {
                        RepoWrite.gradeSubmission(sub.id, score, feedback, profile.id)
                            .onSuccess {
                                Sync.refresh(profile)
                                gradeSub = null
                            }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal menyimpan nilai", Toast.LENGTH_LONG).show()
                            }
                        gradeBusy = false
                    }
                }
            },
        )
    }
}

@Composable
private fun AddQuestionDialog(onClose: () -> Unit, onSave: (QuestionItem) -> Unit) {
    val topicOptions = listOf("Tajwid", "Sirah", "Fikih", "Akhlak", "Tauhid")
    var topic by remember { mutableStateOf(topicOptions.first()) }
    var question by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("A") }
    var active by remember { mutableStateOf(true) }
    val valid = question.trim().isNotEmpty() &&
        optA.trim().isNotEmpty() &&
        optB.trim().isNotEmpty() &&
        optC.trim().isNotEmpty() &&
        optD.trim().isNotEmpty()

    Dialog(onDismissRequest = onClose) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(18.dp)) {
                Text("Tambah soal", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(12.dp))
                Text("Topik", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(topicOptions, topic, { topic = it })
                Spacer(Modifier.height(12.dp))
                QField("Pertanyaan", question, { question = it }, "Tulis pertanyaan pilihan ganda…")
                Spacer(Modifier.height(10.dp))
                QField("Opsi A", optA, { optA = it }, "Jawaban A")
                Spacer(Modifier.height(8.dp))
                QField("Opsi B", optB, { optB = it }, "Jawaban B")
                Spacer(Modifier.height(8.dp))
                QField("Opsi C", optC, { optC = it }, "Jawaban C")
                Spacer(Modifier.height(8.dp))
                QField("Opsi D", optD, { optD = it }, "Jawaban D")
                Spacer(Modifier.height(12.dp))
                Text("Kunci jawaban", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(listOf("A", "B", "C", "D"), answer, { answer = it })
                Spacer(Modifier.height(12.dp))
                Text("Status", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(listOf("Aktif", "Nonaktif"), if (active) "Aktif" else "Nonaktif", { active = it == "Aktif" })
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    "Simpan soal",
                    onClick = {
                        onSave(
                            QuestionItem(
                                topic = topic,
                                question = question.trim(),
                                active = active,
                                answer = answer,
                                options = listOf(optA.trim(), optB.trim(), optC.trim(), optD.trim()),
                            ),
                        )
                    },
                    enabled = valid,
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Batal", onClick = onClose)
            }
        }
    }
}

@Composable
private fun CreateQuizDialog(activeCount: Int, onClose: () -> Unit, onSave: (Quiz) -> Unit) {
    var title by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("15") }
    var window by remember { mutableStateOf("") }
    val valid = title.trim().isNotEmpty() && (duration.toIntOrNull() ?: 0) > 0

    Dialog(onDismissRequest = onClose) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text("Buat kuis", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text("Kuis memakai $activeCount soal aktif dan dikoreksi otomatis.", fontSize = 12.sp, lineHeight = 17.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                QField("Judul kuis", title, { title = it }, "Kuis Tajwid — Hukum Nun Sukun")
                Spacer(Modifier.height(10.dp))
                QField(
                    "Durasi (menit)",
                    duration,
                    { duration = it.filter { c -> c.isDigit() }.take(3) },
                    "15",
                )
                Spacer(Modifier.height(10.dp))
                QField("Jendela pengerjaan", window, { window = it }, "24–28 Nov 2026")
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    "Simpan kuis",
                    onClick = {
                        onSave(
                            Quiz(
                                id = "q-${System.currentTimeMillis()}",
                                title = title.trim(),
                                questions = emptyList(),
                                durationMin = duration.toIntOrNull() ?: 15,
                                window = window.trim().ifBlank { "Minggu depan" },
                            ),
                        )
                    },
                    enabled = valid,
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Batal", onClick = onClose)
            }
        }
    }
}
