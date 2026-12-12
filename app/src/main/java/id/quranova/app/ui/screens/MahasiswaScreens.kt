package id.quranova.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.BookText
import com.composables.icons.lucide.CalendarCheck
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.ListChecks
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.X
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import id.quranova.app.ui.components.CardHeader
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.quranova.app.data.AttendanceSession
import id.quranova.app.data.Live
import id.quranova.app.data.Sample
import id.quranova.app.data.Weights
import id.quranova.app.ui.components.AttendanceKind
import id.quranova.app.ui.components.AttendanceStrip
import id.quranova.app.ui.components.BerandaSkeleton
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.EmptyFrame
import id.quranova.app.ui.components.EmptyStateCard
import id.quranova.app.ui.components.GenderBadge
import id.quranova.app.ui.components.HeroScoreCard
import id.quranova.app.ui.components.PageHead
import id.quranova.app.ui.components.PrimaryButton
import id.quranova.app.ui.components.ProgressRing
import id.quranova.app.ui.components.ProgressTrack
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.ScoreBarRow
import id.quranova.app.ui.components.SecondaryButton
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.components.fmt1
import id.quranova.app.ui.components.fmtScore
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.LocalExtendedColors
import id.quranova.app.ui.theme.QuranTextStyles

@Composable
fun MahasiswaBerandaScreen(
    onOpenBelajar: (String) -> Unit,
    onOpenHafalan: () -> Unit,
    onOpenNilai: () -> Unit,
    onOpenBooking: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val p = Sample.myProgress()
    val w = Sample.weights ?: Weights()
    val approved = Sample.myApprovedGrade()
    val score = approved?.score ?: p.recommended(w)
    val letter = approved?.letter ?: p.letter(w)
    val nextTask = Sample.assignments.firstOrNull { !it.submitted }
    val nextSurah = Sample.surahs.getOrNull(p.surahPassed)
    val myGroup = Sample.myGroupName.ifBlank { p.student.group }
    val bookedSlot = Sample.slots.firstOrNull {
        myGroup.isNotBlank() && (it.takenBy == myGroup || it.takenBy?.endsWith(myGroup) == true)
    }
    var attendanceOpen by remember { mutableStateOf(false) }

    if (!Live.synced) {
        Spacer(Modifier.height(6.dp))
        if (Live.syncing || Live.lastError == null) {
            BerandaSkeleton()
        } else {
            EmptyStateCard(
                title = "Gagal memuat data",
                description = Live.lastError
                    ?: "Periksa koneksi internet lalu tarik layar untuk memuat ulang.",
            )
        }
        return
    }

    Spacer(Modifier.height(6.dp))
    MahasiswaQuickMenuGrid(
        items = listOf(
            QuickMenuAction("Tugas", Lucide.NotebookPen, MenuTone.NAVY) { onOpenBelajar("Tugas") },
            QuickMenuAction("Materi", Lucide.BookText, MenuTone.SLATE) { onOpenBelajar("Materi") },
            QuickMenuAction("Kuis", Lucide.ListChecks, MenuTone.VIOLET) { onOpenBelajar("Kuis") },
            QuickMenuAction("Hafalan", Lucide.BookOpen, MenuTone.EMERALD, onOpenHafalan),
            QuickMenuAction("Presensi", Lucide.CalendarCheck, MenuTone.AMBER) { attendanceOpen = true },
            QuickMenuAction("Nilai", Lucide.Award, MenuTone.DEEP, onOpenNilai),
        ),
    )

    Spacer(Modifier.height(12.dp))
    QCard {
        CardHeader(Lucide.CalendarClock, "Jadwal bimbingan") {
            if (onOpenBooking != null) {
                StatusPill("PJ Kelas", Tone.DATA)
                Spacer(Modifier.width(6.dp))
            }
            GenderBadge(Sample.myGender ?: p.student.gender)
            if (bookedSlot != null) {
                Spacer(Modifier.width(6.dp))
                StatusPill("Terkunci", Tone.POSITIVE)
            }
        }
        if (bookedSlot != null) {
            Spacer(Modifier.height(10.dp))
            Text("${bookedSlot.day}, ${bookedSlot.date}", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
            Spacer(Modifier.height(2.dp))
            Text("${bookedSlot.time} · ${bookedSlot.mentor}", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            if (bookedSlot.subuh) {
                Spacer(Modifier.height(8.dp))
                StatusPill("Sesi subuh", Tone.DATA)
            }
            if (onOpenBooking != null) {
                Spacer(Modifier.height(14.dp))
                SecondaryButton("Kelola War Booking", onClick = onOpenBooking)
            }
        } else {
            Spacer(Modifier.height(12.dp))
            EmptyFrame(
                if (onOpenBooking != null) "Belum ada jadwal bimbingan pekan ini."
                else "Belum ada jadwal bimbingan pekan ini. Slot akan muncul setelah PJ kelas mengunci jadwal.",
            )
            if (onOpenBooking != null) {
                Spacer(Modifier.height(14.dp))
                PrimaryButton("Buka War Booking", onClick = onOpenBooking)
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    QCard {
        CardHeader(Lucide.NotebookPen, "Tugas terdekat") {
            if (nextTask != null) StatusPill(nextTask.dueNote, Tone.WARNING)
        }
        if (nextTask != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                nextTask.title,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Pertemuan ${nextTask.meeting} · tenggat ${nextTask.due}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            ProgressTrack(
                ratio = if (p.tugasTotal == 0) 0f else p.tugasDone.toFloat() / p.tugasTotal,
                left = "Terkumpul",
                right = "${p.tugasDone} dari ${p.tugasTotal} tugas",
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Kumpulkan tugas", onClick = { onOpenBelajar("Tugas") })
        } else {
            Spacer(Modifier.height(12.dp))
            EmptyFrame("Semua tugas sudah terkumpul. Tugas baru akan tampil di sini saat diberikan pementor.")
        }
    }

    Spacer(Modifier.height(12.dp))
    HeroScoreCard(
        label = if (approved != null) "Nilai akhir disahkan" else "Nilai",
        score = fmt1(score),
        letter = letter,
        note = if (approved != null) {
            "Disahkan · ${approved.approvedAt}"
        } else {
            "Belum disahkan Dosen"
        },
        ratio = (score / 100.0).toFloat(),
        left = "Batas A 85,0",
        right = "${fmt1(score)} dari 100",
        pill = if (approved != null) "Disahkan" else null,
        trailing = "Rincian",
        onClick = onOpenNilai,
    )

    val izinCount = p.attendance.count { it == AttendanceKind.IZIN }
    val sakitCount = p.attendance.count { it == AttendanceKind.SAKIT }
    val alpaCount = p.attendance.count { it == AttendanceKind.ALPA }

    SectionHead("Kehadiran", action = "Riwayat", onAction = { attendanceOpen = true })
    QCard(onClick = { attendanceOpen = true }) {
        val pct = p.attendancePct
        val pctPair = when {
            pct >= 75.0 -> ext.statusVerified
            pct >= 50.0 -> ext.statusPending
            else -> ext.statusRejected
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "${p.hadir}",
                        fontFamily = GeistMono,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                    )
                    Text(
                        " / ${p.meetingsHeld} pertemuan",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Kehadiran bimbingan pekanan",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(pctPair.container)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    "${fmtScore(pct)}%",
                    fontFamily = GeistMono,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = pctPair.onContainer,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        AttendanceStrip(p.attendance, showLegend = false)
        if (p.meetingsHeld == 0) {
            Spacer(Modifier.height(10.dp))
            EmptyFrame("Belum ada pertemuan tercatat. Presensi diisi pementor setiap sesi bimbingan.")
        }
        Spacer(Modifier.height(14.dp))
        DividerLine()
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AttendanceCountCell(
                dotColor = cs.tertiary,
                count = p.hadir,
                label = "Hadir",
                modifier = Modifier.weight(1f),
            )
            AttendanceCountCell(
                dotColor = cs.secondary.copy(alpha = 0.65f),
                count = izinCount,
                label = "Izin",
                modifier = Modifier.weight(1f),
            )
            AttendanceCountCell(
                dotColor = Color.Transparent,
                borderColor = cs.outline,
                count = sakitCount,
                label = "Sakit",
                modifier = Modifier.weight(1f),
            )
            AttendanceCountCell(
                dotColor = cs.error.copy(alpha = 0.78f),
                count = alpaCount,
                label = "Alpa",
                modifier = Modifier.weight(1f),
            )
        }
    }

    SectionHead("Hafalan wajib", action = "Lihat semua", onAction = onOpenHafalan)
    QCard(onClick = onOpenHafalan) {
        val reachedTargetA = p.surahPassed >= Sample.weightMinSurah
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "${p.surahPassed}",
                        fontFamily = GeistMono,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                    )
                    Text(
                        " / 25 surah",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (reachedTargetA) ext.statusVerified.container else cs.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = if (reachedTargetA) "Target A tercapai" else "Target A · ${Sample.weightMinSurah} surah",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reachedTargetA) ext.statusVerified.onContainer else cs.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Hafalan 25 surah wajib",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            ProgressRing(
                ratio = p.surahPassed / 25f,
                label = "${fmtScore(p.hafalanPct)}%",
                size = 62,
                accentColor = cs.tertiary,
            )
        }
        Spacer(Modifier.height(14.dp))
        HafalanMilestoneBar(passed = p.surahPassed, targetA = Sample.weightMinSurah)
        Spacer(Modifier.height(12.dp))
        if (nextSurah != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.surfaceVariant.copy(alpha = 0.45f))
                    .border(1.dp, cs.outlineVariant, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(cs.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = nextSurah.number.toString(),
                        fontFamily = GeistMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onPrimary,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = nextSurah.latin,
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = "${nextSurah.ayah} ayat · Berikutnya",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = nextSurah.arabic,
                    style = QuranTextStyles.arabicSurahCompact,
                    color = cs.onSurface,
                    maxLines = 1,
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Lucide.ChevronRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.statusVerified.container)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Lucide.CircleCheck,
                    contentDescription = null,
                    tint = ext.statusVerified.onContainer,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "25 surah wajib lulus",
                    style = MaterialTheme.typography.titleSmall,
                    color = ext.statusVerified.onContainer,
                )
            }
        }
    }

    SectionHead("Kuis latihan", action = "Kerjakan", onAction = { onOpenBelajar("Kuis") })
    QCard {
        if (Sample.quizzes.isEmpty()) {
            EmptyFrame("Belum ada kuis aktif. Kuis baru muncul setelah dibuka dosen pengampu.")
        }
        Sample.quizzes.forEachIndexed { index, quiz ->
            if (index > 0) {
                Spacer(Modifier.height(10.dp))
                DividerLine()
                Spacer(Modifier.height(10.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        quiz.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "${quiz.window} · ${quiz.durationMin} menit",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                if (quiz.done) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(fmtScore(quiz.score ?: 0.0), fontFamily = GeistMono, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                        Text("nilai", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                } else {
                    StatusPill("Belum", Tone.NEUTRAL)
                }
            }
        }
    }

    if (attendanceOpen) {
        AttendanceHistoryDialog(Sample.attendanceSessions, onClose = { attendanceOpen = false })
    }
}

@Composable
private fun AttendanceCountCell(
    dotColor: Color,
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .then(if (borderColor != null) Modifier.border(1.dp, borderColor, CircleShape) else Modifier),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = count.toString(),
                fontFamily = GeistMono,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun HafalanMilestoneBar(passed: Int, targetA: Int) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Progres hafalan $passed dari 25 surah, target nilai A $targetA surah"
            },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            repeat(5) { segment ->
                val start = segment * 5
                val fill = ((passed - start).coerceIn(0, 5)) / 5f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(cs.surfaceVariant),
                ) {
                    if (fill > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fill)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(cs.tertiary),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "0",
                fontFamily = GeistMono,
                fontSize = 11.sp,
                color = cs.onSurfaceVariant,
                modifier = Modifier.weight(0.74f),
            )
            Text(
                text = "A · $targetA",
                fontFamily = GeistMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = cs.primary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "25",
                fontFamily = GeistMono,
                fontSize = 11.sp,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.26f),
            )
        }
    }
}

private data class QuickMenuAction(
    val label: String,
    val icon: ImageVector,
    val tone: MenuTone,
    val onClick: () -> Unit,
)

/** Warna menu cepat diambil dari token semantik, bukan hex langsung. */
private enum class MenuTone { NAVY, SLATE, VIOLET, EMERALD, AMBER, DEEP }

@Composable
private fun menuToneColors(tone: MenuTone): Pair<Color, Color> {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    return when (tone) {
        MenuTone.NAVY -> cs.primaryContainer to cs.onPrimaryContainer
        MenuTone.SLATE -> cs.secondaryContainer to cs.onSecondaryContainer
        MenuTone.VIOLET -> ext.videoBadge.container to ext.videoBadge.onContainer
        MenuTone.EMERALD -> cs.tertiaryContainer to cs.onTertiaryContainer
        MenuTone.AMBER -> ext.statusPending.container to ext.statusPending.onContainer
        MenuTone.DEEP -> ext.slotBooked.container to ext.slotBooked.onContainer
    }
}

@Composable
private fun MahasiswaQuickMenuGrid(items: List<QuickMenuAction>) {
    val cs = MaterialTheme.colorScheme
    val rows = items.chunked(3)
    QCard(padding = 14) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { item ->
                        val (bg, fg) = menuToneColors(item.tone)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button, onClick = item.onClick)
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceHistoryDialog(sessions: List<AttendanceSession>, onClose: () -> Unit) {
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
                    Text("Riwayat presensi", style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Lucide.X, contentDescription = "Tutup", tint = cs.primary, modifier = Modifier.size(22.dp))
                    }
                }
                Text("Kehadiran", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                Spacer(Modifier.height(4.dp))
                val hadir = sessions.count { it.status == AttendanceKind.HADIR }
                val izin = sessions.count { it.status == AttendanceKind.IZIN }
                Text(
                    "${sessions.size} pertemuan tercatat · $hadir hadir · $izin izin",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                QCard(padding = 0) {
                    Column {
                        sessions.forEachIndexed { index, session ->
                            if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "Pertemuan ${session.meeting} · ${session.date}",
                                            fontFamily = GeistMono,
                                            fontSize = 11.sp,
                                            color = cs.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(session.topic, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill(session.status.label, toneFor(session.status))
                                }
                                if (session.note != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        session.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun toneFor(kind: AttendanceKind): Tone = when (kind) {
    AttendanceKind.HADIR -> Tone.POSITIVE
    AttendanceKind.IZIN -> Tone.DATA
    AttendanceKind.SAKIT -> Tone.WARNING
    AttendanceKind.ALPA -> Tone.NEGATIVE
    AttendanceKind.BELUM -> Tone.NEUTRAL
}

@Composable
fun MahasiswaNilaiScreen() {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val p = Sample.myProgress()
    val w = Sample.weights ?: Weights()
    val approved = Sample.myApprovedGrade()
    val recScore = p.recommended(w)
    val displayScore = approved?.score ?: recScore
    val displayLetter = approved?.letter ?: p.letter(w)
    val minSurah = Sample.weightMinSurah

    PageHead(
        "Nilai saya",
        if (approved != null) {
            "${Sample.classInfo.code} · disahkan ${approved.approvedAt}"
        } else {
            "${Sample.classInfo.code} · belum disahkan"
        },
    )

    HeroScoreCard(
        label = if (approved != null) "Nilai akhir disahkan" else "Rekomendasi sistem",
        score = fmt1(displayScore),
        letter = displayLetter,
        note = when {
            approved != null -> "Disahkan · ${approved.approvedBy.ifBlank { "Dosen Pengampu" }}"
            p.blockedFromA(w) -> "Nilai A tertahan (${p.surahPassed}/$minSurah surah)"
            else -> "Belum disahkan Dosen"
        },
        ratio = (displayScore / 100.0).toFloat(),
        left = "Batas A 85,0",
        right = "${fmt1(displayScore)} dari 100",
        pill = if (approved != null) "Disahkan" else "Draf",
    )

    SectionHead("Komponen nilai")
    QCard {
        ScoreBarRow("Kehadiran", w.attendance, p.attendancePct)
        ScoreBarRow("Tugas rangkuman", w.assignment, p.avgAssignment)
        ScoreBarRow("Kuis latihan", w.quiz, p.avgQuiz)
        ScoreBarRow("Capaian hafalan", w.memorization, p.hafalanPct)
        ScoreBarRow("Progres mentoring", w.mentor, p.mentorScore)
        Spacer(Modifier.height(10.dp))
        DividerLine()
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (approved != null) "Nilai akhir disahkan" else "Nilai rekomendasi",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                Text("Total bobot ${w.total}%", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            Text(fmt1(displayScore), fontFamily = GeistMono, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
        }
    }

    SectionHead("Syarat nilai A")
    QCard {
        RequirementRow("Surah wajib lulus", "$minSurah surah", "${p.surahPassed} surah", p.surahPassed >= minSurah)
        Spacer(Modifier.height(10.dp))
        DividerLine()
        Spacer(Modifier.height(10.dp))
        RequirementRow("Kehadiran", "14 pertemuan", "${p.hadir} pertemuan", p.hadir >= 14)
        Spacer(Modifier.height(10.dp))
        DividerLine()
        Spacer(Modifier.height(10.dp))
        RequirementRow("Nilai mentoring", "60,0", fmt1(p.mentorScore), p.mentorScore >= 60.0)
        Spacer(Modifier.height(10.dp))
        DividerLine()
        Spacer(Modifier.height(10.dp))
        RequirementRow("Nilai rekomendasi", "85,0", fmt1(recScore), recScore >= 85)
    }

    SectionHead("Pengesahan")
    QCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (approved != null) ext.statusVerified.onContainer else cs.primary),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (approved != null) "Disahkan Dosen Pengampu" else "Menunggu Dosen Pengampu",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (approved != null) {
                        val who = approved.approvedBy.ifBlank { Sample.classInfo.dosen.ifBlank { "Dosen Pengampu" } }
                        "$who · ${approved.approvedAt}"
                    } else {
                        Sample.classInfo.dosen.ifBlank { "Belum disahkan" }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
            if (approved != null) {
                Spacer(Modifier.width(8.dp))
                StatusPill("Disahkan", Tone.POSITIVE)
            }
        }
        if (approved != null && (!approved.preNotes.isNullOrBlank() || !approved.postNotes.isNullOrBlank())) {
            Spacer(Modifier.height(12.dp))
            DividerLine()
            Spacer(Modifier.height(10.dp))
            if (!approved.preNotes.isNullOrBlank()) {
                Text("Catatan tes tahsin awal", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
                Text(approved.preNotes, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                Spacer(Modifier.height(8.dp))
            }
            if (!approved.postNotes.isNullOrBlank()) {
                Text("Catatan tes tahsin akhir", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
                Text(approved.postNotes, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
            }
        }
    }
}

@Composable
private fun RequirementRow(label: String, target: String, actual: String, met: Boolean) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
            Spacer(Modifier.height(2.dp))
            Text("Target $target", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
        Text(actual, fontFamily = GeistMono, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = cs.onSurface)
        Spacer(Modifier.width(10.dp))
        StatusPill(if (met) "Terpenuhi" else "Belum", if (met) Tone.POSITIVE else Tone.NEGATIVE)
    }
}

@Composable
fun GradeSummaryRow(name: String, meta: String, score: Double, letter: String, trailing: @Composable (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(meta, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(fmt1(score), fontFamily = GeistMono, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = cs.onSurface, textAlign = TextAlign.End)
        Spacer(Modifier.width(8.dp))
        Text(letter, style = MaterialTheme.typography.titleSmall, color = cs.primary, modifier = Modifier.width(26.dp), textAlign = TextAlign.End)
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun FillBar(ratio: Float, modifier: Modifier = Modifier, height: Int = 8) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    Box(
        modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(cs.surfaceVariant),
    ) {
        if (ratio > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(ext.progressFill.container),
            )
        }
    }
}

@Composable
fun MiniStats(items: List<Pair<String, String>>) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        items.forEach { (label, value) ->
            Column(
                Modifier
                    .weight(1f)
                    .background(cs.surface)
                    .padding(vertical = 12.dp, horizontal = 12.dp),
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(value, fontFamily = GeistMono, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
            }
        }
    }
}
