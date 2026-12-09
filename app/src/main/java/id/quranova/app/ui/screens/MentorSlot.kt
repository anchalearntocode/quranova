package id.quranova.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import id.quranova.app.data.Gender
import id.quranova.app.data.Live
import id.quranova.app.data.RepoWrite
import id.quranova.app.data.Sample
import id.quranova.app.data.Slot
import id.quranova.app.data.Sync
import id.quranova.app.data.fmtDate
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.FilterChips
import id.quranova.app.ui.components.PageHead
import id.quranova.app.ui.components.PrimaryButton
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.QConfirmDialog
import id.quranova.app.ui.components.QHeroCard
import id.quranova.app.ui.components.SecondaryButton
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.TextAction
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.Q
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val MAX_SLOTS = 3

@Composable
fun MentorSlotScreen(groupName: String) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val profile = Live.profile
    val mentorName = profile?.name
        ?: if (groupName.startsWith("Akhwat")) Sample.mentorAkhwat.name else Sample.mentorIkhwan.name
    val mySlots = Sample.slots.filter { slot ->
        if (profile != null && slot.mentorId != null) slot.mentorId == profile.id else slot.mentor == mentorName
    }
    val published = mySlots.count { it.status == "AVAILABLE" }
    val subuhCount = mySlots.count { it.subuh }
    // Batas tiga slot berlaku per pekan, sama dengan trigger trg_slot_limit di database.
    val thisWeek = LocalDate.now().let { it.minusDays((it.dayOfWeek.value - 1).toLong()) }
    val weekCount = mySlots.count { slot ->
        slot.isoDate?.let { iso ->
            runCatching { LocalDate.parse(iso.take(10)) }.getOrNull()?.let { d ->
                d >= thisWeek && d < thisWeek.plusDays(7)
            } ?: false
        } ?: false
    }
    val gender = profile?.gender ?: Sample.myGender
    var busy by remember { mutableStateOf(false) }
    var addOpen by remember { mutableStateOf(false) }
    var deleteSlot by remember { mutableStateOf<Slot?>(null) }

    Spacer(Modifier.height(6.dp))
    QHeroCard(
        eyebrow = "Atur jadwal · $groupName",
        title = "$published / $MAX_SLOTS slot terbit",
        subtitle = if (weekCount >= MAX_SLOTS) {
            "Batas slot pekan ini tercapai"
        } else {
            "Sisa ${MAX_SLOTS - weekCount} slot lagi untuk pekan ini"
        },
        pill = if (subuhCount > 0) "$subuhCount subuh" else mentorName,
        stats = listOf(
            "Terbit" to "$published",
            "Pekan ini" to "$weekCount/$MAX_SLOTS",
            "Subuh" to "$subuhCount",
        ),
    )

    SectionHead("Slot pekan ini")
    if (mySlots.isEmpty()) {
        QCard {
            Text(
                "Belum ada slot. Tambahkan waktu kosong agar PJ kelas dapat memesan.",
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    mySlots.forEach { slot ->
        QCard(modifier = Modifier.padding(bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(slot.day, fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        if (slot.subuh) StatusPill("Subuh", Tone.DATA)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(slot.date, fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(2.dp))
                    Text(slot.time, fontFamily = GeistMono, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                    if (slot.takenBy != null) {
                        Spacer(Modifier.height(4.dp))
                        Text("Dipesan ${slot.takenBy}", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(10.dp))
                StatusPill(
                    if (slot.takenBy != null) "Terisi" else if (slot.published) "Terbit" else "Draf",
                    when {
                        slot.takenBy != null -> Tone.NEUTRAL
                        slot.published -> Tone.POSITIVE
                        else -> Tone.WARNING
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
            DividerLine()
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (slot.takenBy == null) {
                    TextAction(
                        if (slot.status == "AVAILABLE") "Tarik dari War Booking" else "Publikasikan",
                        onClick = {
                            val sid = slot.id.toLongOrNull()
                            val p = Live.profile
                            if (sid != null && p != null && !busy) {
                                busy = true
                                scope.launch {
                                    RepoWrite.setSlotStatus(
                                        sid,
                                        if (slot.status == "AVAILABLE") "CANCELLED" else "AVAILABLE",
                                    ).onSuccess { Sync.refresh(p) }
                                        .onFailure {
                                            Toast.makeText(context, it.message ?: "Gagal memperbarui", Toast.LENGTH_LONG).show()
                                        }
                                    busy = false
                                }
                            }
                        },
                    )
                    Spacer(Modifier.weight(1f))
                    TextAction("Hapus", onClick = { if (!busy) deleteSlot = slot }, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                } else {
                    Text("Slot terkunci oleh booking PJ", fontSize = 11.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    Spacer(Modifier.height(4.dp))
    if (weekCount < MAX_SLOTS) {
        PrimaryButton("Tambah slot pekan ini ($weekCount/$MAX_SLOTS)", onClick = { addOpen = true })
    } else {
        Text(
            "Slot penuh ($MAX_SLOTS/$MAX_SLOTS). Hapus slot yang belum dipesan untuk mengganti jadwal.",
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Sesi subuh memakai rentang 04.30–06.00 sesuai kesepakatan dengan Dosen. Slot terisi tidak dapat dihapus atau ditarik.",
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (addOpen) {
        AddSlotDialog(
            onClose = { if (!busy) addOpen = false },
            onSave = { iso, start, end, subuh ->
                val p = Live.profile
                val g = gender
                if (p == null || g == null) {
                    Toast.makeText(context, "Masuk sebagai Pementor untuk menambah slot", Toast.LENGTH_LONG).show()
                } else if (!busy) {
                    busy = true
                    val usedNumbers = mySlots.filter { it.isoDate == iso }.map { it.number }
                    val nextNumber = (1..MAX_SLOTS).firstOrNull { n -> n !in usedNumbers } ?: 1
                    scope.launch {
                        RepoWrite.addSlot(
                            mentorId = p.id,
                            slotNumber = nextNumber,
                            gender = if (g == Gender.IKHWAN) "IKHWAN" else "AKHWAT",
                            isoDate = iso,
                            start = start,
                            end = end,
                            subuh = subuh,
                        ).onSuccess { Sync.refresh(p) }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal menambah slot", Toast.LENGTH_LONG).show()
                            }
                        busy = false
                        addOpen = false
                    }
                }
            },
        )
    }
    deleteSlot?.let { slot ->
        QConfirmDialog(
            title = "Hapus slot ${slot.day}?",
            body = "${slot.date}, ${slot.time} akan dihapus dari War Booking dan tidak bisa dipesan PJ.",
            confirm = "Hapus slot",
            onConfirm = {
                val sid = slot.id.toLongOrNull()
                val p = Live.profile
                if (sid != null && p != null && !busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.deleteSlot(sid)
                            .onSuccess { Sync.refresh(p) }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal menghapus", Toast.LENGTH_LONG).show()
                            }
                        busy = false
                    }
                }
                deleteSlot = null
            },
            onDismiss = { deleteSlot = null },
            danger = true,
        )
    }
}

@Composable
private fun AddSlotDialog(
    onClose: () -> Unit,
    onSave: (String, String, String, Boolean) -> Unit,
) {
    val dates = remember {
        val today = LocalDate.now()
        (1..14).map { today.plusDays(it.toLong()) }
    }
    val times = listOf(
        "04:30" to "06:00",
        "07:00" to "08:30",
        "16:00" to "17:30",
        "19:30" to "21:00",
    )
    val labels = times.map { "${it.first.replace(':', '.')}–${it.second.replace(':', '.')}" }
    var iso by remember { mutableStateOf(dates.first().toString()) }
    var timeIdx by remember { mutableStateOf(2) }
    val subuh = times[timeIdx].first == "04:30"

    Dialog(onDismissRequest = onClose) {
        Surface(color = androidx.compose.material3.MaterialTheme.colorScheme.surface, shape = androidx.compose.material3.MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text("Tambah slot", fontSize = 16.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Slot langsung terbit di War Booking dan hanya tampil untuk kelas yang waktunya cocok.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Text("Tanggal", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(
                    options = dates.map { fmtDate(it.toString()) },
                    selected = fmtDate(iso),
                    onSelect = { label ->
                        dates.firstOrNull { fmtDate(it.toString()) == label }?.let { iso = it.toString() }
                    },
                )
                Spacer(Modifier.height(12.dp))
                Text("Jam", fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(
                    options = labels,
                    selected = labels[timeIdx],
                    onSelect = { label -> timeIdx = labels.indexOf(label).coerceAtLeast(0) },
                )
                if (subuh) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill("Sesi subuh · 04.30–06.00", Tone.DATA)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    "Tambahkan slot",
                    onClick = {
                        val t = times[timeIdx]
                        onSave(iso, t.first, t.second, subuh)
                    },
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Tutup", onClick = onClose)
            }
        }
    }
}
