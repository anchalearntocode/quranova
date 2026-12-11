package id.quranova.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.quranova.app.data.GroupMonitor
import id.quranova.app.data.Sample
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.FilterChips
import id.quranova.app.ui.components.PageHead
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.components.fmtScore
import id.quranova.app.ui.theme.GeistMono

private fun sessionTone(m: GroupMonitor): Tone = when {
    !m.started -> Tone.NEGATIVE
    m.sessionsHeld >= m.target -> Tone.POSITIVE
    else -> Tone.WARNING
}

private fun sessionLabel(m: GroupMonitor): String = when {
    !m.started -> "Belum mulai"
    m.sessionsHeld >= m.target -> "Tuntas"
    else -> "Berjalan"
}

private fun attendanceTone(m: GroupMonitor): Tone = when {
    !m.started -> Tone.NEUTRAL
    m.attendancePct >= 80 -> Tone.POSITIVE
    m.attendancePct >= 50 -> Tone.WARNING
    else -> Tone.NEGATIVE
}

private fun setoranTone(m: GroupMonitor): Tone = when {
    m.setoranSubmitted == 0 -> Tone.NEGATIVE
    m.setoranWaiting > 0 -> Tone.WARNING
    else -> Tone.POSITIVE
}

private fun setoranLabel(m: GroupMonitor): String = when {
    m.setoranSubmitted == 0 -> "Belum ada"
    m.setoranWaiting > 0 -> "${m.setoranWaiting} menunggu"
    else -> "Berjalan"
}

@Composable
fun DosenMonitoringScreen(classShort: String) {
    val allClasses = classShort == "Semua kelas"
    val monitors = Sample.groupMonitors
        .filter { allClasses || it.classShort.equals(classShort, ignoreCase = true) }
        .sortedWith(compareBy({ it.classShort }, { it.gender.name }))
    var detail by remember { mutableStateOf<GroupMonitor?>(null) }

    val notStarted = monitors.filter { !it.started }
    val noMentor = monitors.filter { !it.hasMentor }
    val noPj = monitors.filter { !it.hasPj }
    val avgAttendance = monitors.filter { it.started }.map { it.attendancePct }
        .let { if (it.isEmpty()) 0.0 else it.average() }
    val totalSetoran = monitors.sumOf { it.setoranSubmitted }
    val totalWaiting = monitors.sumOf { it.setoranWaiting }

    PageHead(
        "Monitoring kelompok",
        if (allClasses) "Semua kelas · ${monitors.size} kelompok" else "$classShort · ${monitors.size} kelompok",
    )
    Text(
        "Pantau apakah tiap kelompok sudah memulai mentoring, mengisi presensi, dan menjalankan setoran hafalan.",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    if (notStarted.isNotEmpty() || noMentor.isNotEmpty() || noPj.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        QCard {
            Text("Perlu perhatian", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            if (noPj.isNotEmpty()) {
                AttentionLine("${noPj.size} kelompok belum punya PJ — belum bisa memesan jadwal.", Tone.NEGATIVE)
            }
            if (noMentor.isNotEmpty()) {
                AttentionLine("${noMentor.size} kelompok belum punya Pementor — PJ belum memilih jadwal.", Tone.WARNING)
            }
            if (notStarted.isNotEmpty()) {
                AttentionLine("${notStarted.size} kelompok belum pernah mengadakan sesi mentoring.", Tone.WARNING)
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    QCard(padding = 0) {
        Row(Modifier.fillMaxWidth()) {
            MiniStat("Kelompok", "${monitors.size}", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(MaterialTheme.colorScheme.outlineVariant))
            MiniStat("Rata hadir", "${fmtScore(avgAttendance)}%", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(MaterialTheme.colorScheme.outlineVariant))
            MiniStat("Setoran", "$totalSetoran", Modifier.weight(1f))
        }
    }
    if (totalWaiting > 0) {
        Spacer(Modifier.height(8.dp))
        Text(
            "$totalWaiting setoran hafalan menunggu verifikasi Pementor.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    SectionHead("Status tiap kelompok")
    if (monitors.isEmpty()) {
        QCard {
            Text("Belum ada kelompok pada kelas ini.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        monitors.forEach { m ->
            QCard(modifier = Modifier.padding(bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.groupName, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${m.classShort.ifBlank { "-" }} · ${m.students} mahasiswa · Pementor ${m.mentor} · PJ ${m.pj}",
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusPill(sessionLabel(m), sessionTone(m))
                }
                Spacer(Modifier.height(12.dp))
                DividerLine()
                Spacer(Modifier.height(10.dp))
                MonitorRow(
                    "Sesi mentoring",
                    if (!m.started) "Belum ada sesi" else "${m.sessionsHeld} dari ${m.target} pertemuan",
                    sessionLabel(m),
                    sessionTone(m),
                )
                Spacer(Modifier.height(8.dp))
                MonitorRow(
                    "Presensi",
                    if (!m.started) "—" else "${m.attendanceFilled}/${m.attendanceExpected} terisi · ${fmtScore(m.attendancePct)}% hadir",
                    if (!m.started) "Belum" else "H ${m.hadir} · I ${m.izin} · S ${m.sakit} · A ${m.alpa}",
                    attendanceTone(m),
                )
                Spacer(Modifier.height(8.dp))
                MonitorRow(
                    "Setoran hafalan",
                    "${m.setoranSubmitted} setoran · ${m.setoranPassed} lulus",
                    setoranLabel(m),
                    setoranTone(m),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Lihat rincian",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .clickable { detail = m },
                )
            }
        }
    }

    detail?.let { m -> MonitorDetailDialog(m, onClose = { detail = null }) }
}

@Composable
private fun AttentionLine(text: String, tone: Tone) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .background(
                    when (tone) {
                        Tone.NEGATIVE -> MaterialTheme.colorScheme.error
                        Tone.WARNING -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.primary
                    },
                    RoundedCornerShape(999.dp),
                ),
        )
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun MonitorRow(label: String, detail: String, pill: String, tone: Tone) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(
                detail,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        StatusPill(pill, tone)
    }
}

@Composable
private fun MonitorDetailDialog(m: GroupMonitor, onClose: () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Monitoring kelompok", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    }
                }
                Text(m.groupName, fontSize = 22.sp, lineHeight = 28.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${m.classShort.ifBlank { "-" }} · ${m.gender.label} · ${m.students} mahasiswa",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(sessionLabel(m), sessionTone(m))
                    StatusPill("Presensi ${if (m.started) "${fmtScore(m.attendancePct)}%" else "belum"}", attendanceTone(m))
                    StatusPill(setoranLabel(m), setoranTone(m))
                }

                SectionHead("Pengurus kelompok")
                QCard {
                    DetailLine("Pementor", if (m.hasMentor) m.mentor else "Belum dipilih PJ")
                    DetailLine("PJ kelas", if (m.hasPj) m.pj else "Belum ditetapkan Dosen")
                    DetailLine("Target pertemuan", "${m.target} pertemuan")
                }

                SectionHead("Sesi mentoring")
                QCard {
                    DetailLine("Sesi terlaksana", "${m.sessionsHeld} dari ${m.target}")
                    DetailLine("Sesi terakhir", m.lastSessionDate?.let { "${fmtShortDate(it)}" } ?: "Belum ada")
                    DetailLine("Topik terakhir", m.lastSessionTopic ?: "—")
                }

                SectionHead("Presensi")
                QCard {
                    DetailLine("Baris terisi", if (m.started) "${m.attendanceFilled} dari ${m.attendanceExpected}" else "Belum ada sesi")
                    DetailLine("Hadir", "${m.hadir}")
                    DetailLine("Izin", "${m.izin}")
                    DetailLine("Sakit", "${m.sakit}")
                    DetailLine("Alpa", "${m.alpa}")
                }

                SectionHead("Setoran hafalan")
                QCard {
                    DetailLine("Total setoran", "${m.setoranSubmitted}")
                    DetailLine("Menunggu verifikasi", "${m.setoranWaiting}")
                    DetailLine("Lulus", "${m.setoranPassed}")
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontFamily = GeistMono, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun fmtShortDate(iso: String): String {
    val p = iso.take(10).split("-")
    if (p.size != 3) return iso
    val months = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    val m = p[1].toIntOrNull() ?: return iso
    return "${p[2].toIntOrNull() ?: p[2]} ${months.getOrElse(m - 1) { p[1] }} ${p[0]}"
}

@Composable
fun MentorMonitoringScreen(groupName: String) {
    val mine = Sample.groupMonitors.firstOrNull { it.groupName == groupName }
    var detail by remember { mutableStateOf<GroupMonitor?>(null) }

    PageHead("Monitoring kelompok", groupName)
    if (mine == null) {
        Text(
            "Tab monitoring terbuka setelah PJ memilih Pementor untuk kelompokmu. Minta PJ memesan slot jadwal lewat War Booking.",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(Modifier.height(14.dp))
        QCard {
            Text("Belum ada kelompok yang ditetapkan untukmu.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    Text(
        "Ringkasan aktivitas kelompokmu: sesi mentoring, presensi, dan setoran hafalan.",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp),
    )

    Spacer(Modifier.height(14.dp))
    QCard(padding = 0) {
        Row(Modifier.fillMaxWidth()) {
            MiniStat("Sesi", "${mine.sessionsHeld}/${mine.target}", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(MaterialTheme.colorScheme.outlineVariant))
            MiniStat("Hadir", "${fmtScore(mine.attendancePct)}%", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(MaterialTheme.colorScheme.outlineVariant))
            MiniStat("Setoran", "${mine.setoranSubmitted}", Modifier.weight(1f))
        }
    }

    SectionHead("Status")
    QCard {
        MonitorRow(
            "Sesi mentoring",
            if (!mine.started) "Belum ada sesi" else "${mine.sessionsHeld} dari ${mine.target} pertemuan",
            sessionLabel(mine),
            sessionTone(mine),
        )
        Spacer(Modifier.height(10.dp))
        MonitorRow(
            "Presensi",
            if (!mine.started) "—" else "${mine.attendanceFilled}/${mine.attendanceExpected} terisi",
            if (!mine.started) "Belum" else "${fmtScore(mine.attendancePct)}%",
            attendanceTone(mine),
        )
        Spacer(Modifier.height(10.dp))
        MonitorRow(
            "Setoran hafalan",
            "${mine.setoranSubmitted} setoran · ${mine.setoranPassed} lulus",
            setoranLabel(mine),
            setoranTone(mine),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Lihat rincian",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(vertical = 4.dp)
                .clickable { detail = mine },
        )
    }

    detail?.let { d -> MonitorDetailDialog(d, onClose = { detail = null }) }
}
