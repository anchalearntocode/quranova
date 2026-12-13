package id.quranova.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.UserCheck
import id.quranova.app.data.Live
import id.quranova.app.data.MentoringRelation
import id.quranova.app.data.Offering
import id.quranova.app.data.RepoWrite
import id.quranova.app.data.Sample
import id.quranova.app.data.Sync
import id.quranova.app.ui.components.CardHeader
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.EmptyFrame
import id.quranova.app.ui.components.FilterChips
import id.quranova.app.ui.components.GenderBadge
import id.quranova.app.ui.components.PageHead
import id.quranova.app.ui.components.PrimaryButton
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.QConfirmDialog
import id.quranova.app.ui.components.QField
import id.quranova.app.ui.components.QHeroCard
import id.quranova.app.ui.components.SecondaryButton
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.TextAction
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.theme.GeistMono
import kotlinx.coroutines.launch

@Composable
fun PjBookingScreen(onOpenRiwayat: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Offering?>(null) }
    var releaseOpen by remember { mutableStateOf(false) }

    val groupId = Sample.myGroupId
    val gender = Sample.myGender
    val groupLabel = Sample.myGroupName.ifBlank { Sample.groups.firstOrNull()?.name ?: "Kelas" }
    val term = Sample.term
    val activeRelation = Sample.relations.firstOrNull {
        it.isActive && (groupId == null || it.groupId == groupId)
    }

    val offerings = Sample.offerings
        .filter { gender == null || it.gender == gender }
        .filter { it.status == "OPEN" || it.status == "TAKEN" }
        .filter { it.status != "TAKEN" || it.takenByGroupId != groupId }
        .sortedWith(compareBy({ it.day }, { it.start }))
    val openCount = offerings.count { it.isOpen }
    val takenCount = offerings.count { !it.isOpen }

    Spacer(Modifier.height(6.dp))
    QHeroCard(
        eyebrow = "Pementor · $groupLabel",
        title = activeRelation?.let { "${it.dayName}, ${it.time}" } ?: "$openCount jadwal terbuka",
        subtitle = activeRelation?.let {
            "${it.mentor} · berlanjut sampai ${term?.endDate ?: "akhir semester"}"
        } ?: "Pilih jadwal tetap Pementor untuk kelas ini",
        pill = if (activeRelation != null) "Terjalin" else "Belum terjalin",
        stats = listOf(
            "Terbuka" to "$openCount",
            "Dipakai" to "$takenCount",
        ),
    )
    Spacer(Modifier.height(14.dp))

    if (activeRelation != null) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.outlinedCardColors(containerColor = cs.surface),
            border = BorderStroke(1.5.dp, cs.primary),
        ) {
            Column(Modifier.padding(16.dp)) {
                CardHeader(Lucide.UserCheck, "Pementor aktif") {
                    StatusPill("Berlanjut", Tone.POSITIVE)
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(activeRelation.mentor, style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                    if (gender != null) {
                        Spacer(Modifier.width(8.dp))
                        GenderBadge(gender)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "${activeRelation.dayName} · ${activeRelation.time} setiap pekan",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                if (activeRelation.subuh) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill("Sesi subuh · 04.30–06.00", Tone.DATA)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Mulai ${activeRelation.startedAt} · sampai ${term?.endDate ?: "akhir semester"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                DividerLine()
                Spacer(Modifier.height(4.dp))
                TextAction("Lepas Pementor", onClick = { releaseOpen = true }, color = cs.error)
            }
        }
        Spacer(Modifier.height(14.dp))
    }

    SectionHead("Jadwal Pementor", action = "Riwayat", onAction = onOpenRiwayat)

    if (offerings.isEmpty()) {
        EmptyFrame("Belum ada jadwal Pementor yang cocok dengan kelas ini")
    }

    offerings.forEach { offering ->
        val taken = offering.status == "TAKEN"
        val eligible = !taken && activeRelation == null
        val statusText = when {
            taken -> "Terisi kelas lain"
            activeRelation != null -> "Lepas Pementor dulu"
            else -> "Terbuka"
        }

        OutlinedCard(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.outlinedCardColors(containerColor = cs.surface),
            border = BorderStroke(if (eligible) 1.5.dp else 1.dp, if (eligible) cs.primary else cs.outlineVariant),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(offering.mentor, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                            Spacer(Modifier.width(8.dp))
                            GenderBadge(offering.gender)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Setiap ${offering.dayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                            if (offering.subuh) {
                                Spacer(Modifier.width(8.dp))
                                StatusPill("Subuh", Tone.DATA)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            offering.time,
                            fontFamily = GeistMono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurface,
                        )
                        if (taken && offering.takenByGroup != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Dipakai ${offering.takenByGroup}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        statusText,
                        when {
                            taken -> Tone.NEGATIVE
                            eligible -> Tone.POSITIVE
                            else -> Tone.NEUTRAL
                        },
                    )
                }
                if (eligible) {
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        text = if (busy) "Memproses..." else "Pilih Pementor",
                        onClick = { if (!busy) pending = offering },
                        enabled = !busy,
                    )
                }
            }
        }
    }

    pending?.let { offering ->
        QConfirmDialog(
            title = "Pilih ${offering.mentor}?",
            body = "Setiap ${offering.dayName}, ${offering.time}. Relasi berlaku sampai ${term?.endDate ?: "akhir semester"} dan dapat dilepas nanti dengan alasan.",
            confirm = if (busy) "Memproses…" else "Pilih sekarang",
            onConfirm = {
                val p = Live.profile
                val gid = groupId
                if (p == null || gid == null) {
                    Toast.makeText(context, "Masuk sebagai PJ untuk memilih Pementor", Toast.LENGTH_LONG).show()
                    pending = null
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.claimOffering(offering.id, gid)
                            .onSuccess {
                                Toast.makeText(context, "Pementor terpilih. Sesi bimbingan dibuat otomatis.", Toast.LENGTH_LONG).show()
                                Sync.refresh(p)
                            }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal memilih Pementor", Toast.LENGTH_LONG).show()
                            }
                        busy = false
                        pending = null
                    }
                }
            },
            onDismiss = { if (!busy) pending = null },
        )
    }
    if (releaseOpen && activeRelation != null) {
        ReleaseMentorDialog(
            relation = activeRelation,
            onClose = { if (!busy) releaseOpen = false },
            onConfirm = { reason ->
                val p = Live.profile
                if (p == null) {
                    Toast.makeText(context, "Sesi pengguna tidak ditemukan", Toast.LENGTH_LONG).show()
                    releaseOpen = false
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.releaseAssignment(activeRelation.id, reason)
                            .onSuccess {
                                Toast.makeText(context, "Relasi dilepas. Kelas dapat memilih Pementor lain.", Toast.LENGTH_LONG).show()
                                Sync.refresh(p)
                            }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal melepas Pementor", Toast.LENGTH_LONG).show()
                            }
                        busy = false
                        releaseOpen = false
                    }
                }
            },
        )
    }
}

@Composable
private fun ReleaseMentorDialog(
    relation: MentoringRelation,
    onClose: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val reasons = listOf(
        "Pementor tidak aktif",
        "Jadwal bentrok dengan kelas",
        "Kesepakatan kelas berubah",
        "Pementor pindah domisili",
    )
    var reason by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onClose) {
        Surface(color = cs.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(20.dp)) {
                Text("Lepas Pementor", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${relation.mentor} · ${relation.dayName}, ${relation.time}. Relasi berakhir sekarang dan kelas dapat memilih Pementor lain.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Text("Alasan cepat", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(reasons, "", { reason = it })
                Spacer(Modifier.height(12.dp))
                QField(
                    "Alasan pelepasan (wajib)",
                    reason,
                    { reason = it },
                    "Tulis alasan yang jelas",
                    helper = "Alasan dicatat dan terlihat oleh Dosen serta Admin.",
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    "Lepas Pementor",
                    onClick = { onConfirm(reason.trim()) },
                    enabled = reason.trim().length >= 3,
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Tutup", onClick = onClose)
            }
        }
    }
}


@Composable
fun PjRiwayatScreen() {
    val cs = MaterialTheme.colorScheme
    val relations = Sample.relations
    val active = relations.count { it.isActive }
    val ended = relations.count { !it.isActive }
    var filter by remember { mutableStateOf("Semua") }

    PageHead(
        "Riwayat relasi Pementor",
        "${Sample.myGroupName.ifBlank { "Kelas" }} · ${Sample.term?.name ?: "Semester aktif"}",
    )

    QCard(padding = 0) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MiniStat("Total", relations.size.toString(), Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(cs.outlineVariant))
            MiniStat("Aktif", active.toString(), Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(cs.outlineVariant))
            MiniStat("Selesai", ended.toString(), Modifier.weight(1f))
        }
    }

    Spacer(Modifier.height(14.dp))
    FilterChips(listOf("Semua", "Aktif", "Selesai"), filter, { filter = it })
    Spacer(Modifier.height(12.dp))

    val shown = when (filter) {
        "Aktif" -> relations.filter { it.isActive }
        "Selesai" -> relations.filter { !it.isActive }
        else -> relations
    }

    if (shown.isEmpty()) {
        EmptyFrame("Belum ada relasi Pementor tercatat")
    } else {
        QCard(padding = 0) {
            Column {
                shown.forEachIndexed { index, relation ->
                    if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(relation.mentor, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${relation.dayName} · ${relation.time} setiap pekan",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (relation.isActive) {
                                    "Mulai ${relation.startedAt}"
                                } else {
                                    "${relation.startedAt} – ${relation.endedAt ?: "-"}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                            if (!relation.isActive && !relation.endReason.isNullOrBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    relation.endReason + (relation.endedBy?.let { " · oleh $it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.error,
                                )
                            }
                        }
                        StatusPill(
                            if (relation.isActive) "Aktif" else "Selesai",
                            if (relation.isActive) Tone.POSITIVE else Tone.NEUTRAL,
                        )
                    }
                }
            }
        }
    }
}