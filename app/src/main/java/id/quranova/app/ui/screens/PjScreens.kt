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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.composables.icons.lucide.CalendarCheck
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Lucide
import id.quranova.app.ui.components.CardHeader
import id.quranova.app.ui.components.QHeroCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import id.quranova.app.data.Live
import id.quranova.app.data.RepoWrite
import id.quranova.app.data.Sample
import id.quranova.app.data.Slot
import id.quranova.app.data.Sync
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.EmptyFrame
import id.quranova.app.ui.components.FilterChips
import id.quranova.app.ui.components.GenderBadge
import id.quranova.app.ui.components.PageHead
import id.quranova.app.ui.components.PrimaryButton
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.QConfirmDialog
import id.quranova.app.ui.components.QField
import id.quranova.app.ui.components.SecondaryButton
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.TextAction
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.LocalExtendedColors
import kotlinx.coroutines.launch
import java.time.LocalDate

private fun isoDow(iso: String?): Int =
    runCatching { LocalDate.parse(iso!!.take(10)).dayOfWeek.value }.getOrDefault(0)

@Composable
fun PjBookingScreen(onOpenRiwayat: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Slot?>(null) }
    var cancelOpen by remember { mutableStateOf(false) }
    var addAvailOpen by remember { mutableStateOf(false) }

    val groupId = Sample.myGroupId
    val gender = Sample.myGender
    val groupLabel = Sample.myGroupName.ifBlank { Sample.groups.firstOrNull()?.name ?: "Kelas" }
    val availability = Sample.availability
    val activeBooking = Sample.bookings.firstOrNull {
        (it.rawStatus == "ACTIVE" || (it.rawStatus == null && it.status == "Aktif")) &&
            (groupId == null || it.groupId == groupId)
    }
    val bookedSlotId = activeBooking?.slotId

    fun inWindow(slot: Slot): Boolean {
        if (availability.isEmpty()) return true
        val dow = isoDow(slot.isoDate)
        if (dow == 0) return false
        val start = slot.start?.take(5) ?: return false
        val end = slot.end?.take(5) ?: return false
        return availability.any { it.day == dow && it.start <= start && it.end >= end }
    }

    val bookedSlotKey = bookedSlotId?.toString()
    val today = LocalDate.now().toString()
    val slots = Sample.slots
        .filter { slot -> slot.gender == null || gender == null || slot.gender == gender }
        .filter { slot -> slot.status != "CANCELLED" }
        .filter { slot -> slot.id == bookedSlotKey || (slot.isoDate ?: "") >= today }
        .filter { slot -> slot.id == bookedSlotKey || inWindow(slot) }
        .sortedWith(compareBy({ it.isoDate ?: "" }, { it.start ?: "" }))
    val booked = slots.firstOrNull { it.id == bookedSlotKey }
    val openCount = slots.count { it.status == "AVAILABLE" && it.id != bookedSlotKey }

    Spacer(Modifier.height(6.dp))
    QHeroCard(
        eyebrow = "War Booking · $groupLabel",
        title = if (booked != null) "${booked.day}, ${booked.date}" else "$openCount slot tersedia",
        subtitle = if (booked != null) {
            "${booked.time} · ${booked.mentor}"
        } else {
            "PJ ${Live.profile?.name ?: Sample.pjAkhwat.name}"
        },
        pill = if (booked != null) "Terkunci" else "Terbuka",
        stats = listOf(
            "Slot terbuka" to "$openCount",
            "Waktu kosong" to "${availability.size}",
        ),
    )

    SectionHead("Waktu kosong kelas", action = "Tambah", onAction = { addAvailOpen = true })
    if (availability.isEmpty()) {
        EmptyFrame("Belum ada waktu kosong ditandai")
    } else {
        QCard(padding = 0) {
            Column {
                availability.forEachIndexed { index, a ->
                    if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(a.dayName, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Text(a.time, fontFamily = GeistMono, fontSize = 12.sp, color = cs.onSurfaceVariant)
                        }
                        TextAction(
                            "Hapus",
                            onClick = {
                                val p = Live.profile
                                if (p == null || busy) return@TextAction
                                busy = true
                                scope.launch {
                                    RepoWrite.removeAvailability(a.id).onSuccess { Sync.refresh(p) }
                                        .onFailure {
                                            Toast.makeText(context, it.message ?: "Gagal menghapus", Toast.LENGTH_LONG).show()
                                        }
                                    busy = false
                                }
                            },
                            color = cs.error,
                        )
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))

    if (booked == null) {
        EmptyFrame("Belum ada booking aktif")
    } else {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.outlinedCardColors(containerColor = cs.surface),
            border = BorderStroke(1.5.dp, cs.primary),
        ) {
            Column(Modifier.padding(16.dp)) {
                CardHeader(Lucide.CalendarCheck, "Booking aktif") {
                    StatusPill("Aktif", Tone.POSITIVE)
                }
                Spacer(Modifier.height(10.dp))
                Text("${booked.day}, ${booked.date}", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
                Spacer(Modifier.height(2.dp))
                Text("${booked.time} · ${booked.mentor}", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                if (booked.subuh) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill("Sesi subuh · 04.30–06.00", Tone.DATA)
                }
                Spacer(Modifier.height(12.dp))
                DividerLine()
                Spacer(Modifier.height(4.dp))
                TextAction("Batalkan booking", onClick = { cancelOpen = true }, color = cs.error)
            }
        }
    }

    SectionHead("Slot Pementor", action = "Riwayat", onAction = onOpenRiwayat)

    if (slots.isEmpty()) {
        EmptyFrame("Belum ada slot Pementor yang cocok")
    }

    slots.forEach { slot ->
        val mine = slot.id == bookedSlotKey
        val taken = !mine && (slot.takenBy != null || slot.status == "BOOKED")
        val slotPair = when {
            mine -> ext.slotBooked
            taken -> ext.slotFull
            else -> ext.slotAvailable
        }
        val statusText = when {
            mine -> "Milik $groupLabel"
            taken -> "Terisi"
            activeBooking != null -> "Batal dulu"
            else -> "Tersedia"
        }

        OutlinedCard(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.outlinedCardColors(containerColor = cs.surface),
            border = BorderStroke(if (mine) 1.5.dp else 1.dp, if (mine) cs.primary else cs.outlineVariant),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(slot.mentor, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                            if (slot.gender != null) {
                                Spacer(Modifier.width(8.dp))
                                GenderBadge(slot.gender)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${slot.day}, ${slot.date}", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                            if (slot.subuh) {
                                Spacer(Modifier.width(8.dp))
                                StatusPill("Subuh", Tone.DATA)
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(slot.time, fontFamily = GeistMono, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = cs.onSurface)
                        if (taken && slot.takenBy != null) {
                            Spacer(Modifier.height(2.dp))
                            Text("Dipesan ${slot.takenBy}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(slotPair.container)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(statusText, style = MaterialTheme.typography.labelSmall, color = slotPair.onContainer, maxLines = 1)
                    }
                }
                if (!mine && !taken && activeBooking == null) {
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        text = if (busy) "Memproses..." else "Pesan slot",
                        onClick = { if (!busy) pending = slot },
                        enabled = !busy,
                    )
                }
            }
        }
    }

    Text(
        "Slot dikunci dengan transaksi atomik. Jika kelas lain memesan lebih dulu, permintaan ditolak otomatis dan slot berubah menjadi Terisi.",
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurfaceVariant,
    )

    pending?.let { slot ->
        QConfirmDialog(
            title = "Pesan slot ${slot.day}?",
            body = "${slot.date}, ${slot.time} bersama ${slot.mentor}. Slot dikunci saat kamu menekan Pesan.",
            confirm = if (busy) "Memproses…" else "Pesan sekarang",
            onConfirm = {
                val p = Live.profile
                val sid = slot.id.toLongOrNull()
                val gid = groupId
                if (p == null || sid == null || gid == null) {
                    Toast.makeText(context, "Masuk sebagai PJ untuk memesan slot", Toast.LENGTH_LONG).show()
                    pending = null
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.bookSlot(sid, gid, p.id)
                            .onSuccess { Sync.refresh(p) }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal memesan slot", Toast.LENGTH_LONG).show()
                            }
                        busy = false
                        pending = null
                    }
                }
            },
            onDismiss = { if (!busy) pending = null },
        )
    }
    if (cancelOpen && booked != null) {
        val bookingId = activeBooking?.id?.toLongOrNull()
        CancelBookingDialog(
            slot = booked,
            onClose = { if (!busy) cancelOpen = false },
            onConfirm = { reason ->
                val p = Live.profile
                if (p == null || bookingId == null) {
                    Toast.makeText(context, "Sesi booking tidak ditemukan", Toast.LENGTH_LONG).show()
                    cancelOpen = false
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.cancelBooking(bookingId, reason)
                            .onSuccess { Sync.refresh(p) }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal membatalkan", Toast.LENGTH_LONG).show()
                            }
                        busy = false
                        cancelOpen = false
                    }
                }
            },
        )
    }
    if (addAvailOpen) {
        AddAvailabilityDialog(
            onClose = { if (!busy) addAvailOpen = false },
            onSave = { day, start, end ->
                val p = Live.profile
                val gid = groupId
                if (p == null || gid == null) {
                    Toast.makeText(context, "Masuk sebagai PJ untuk mengatur waktu", Toast.LENGTH_LONG).show()
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.addAvailability(gid, day, start, end)
                            .onSuccess { Sync.refresh(p) }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal menyimpan", Toast.LENGTH_LONG).show()
                            }
                        busy = false
                        addAvailOpen = false
                    }
                }
            },
        )
    }
}

@Composable
private fun CancelBookingDialog(slot: Slot, onClose: () -> Unit, onConfirm: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val reasons = listOf(
        "Bentrok jadwal kelas",
        "Kegiatan kampus",
        "Sesi subuh tidak memungkinkan",
        "Pementor berhalangan",
    )
    var reason by remember { mutableStateOf(reasons.first()) }
    var note by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onClose) {
        Surface(color = cs.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(20.dp)) {
                Text("Batalkan booking", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${slot.date}, ${slot.time} · ${slot.mentor}. Slot dilepas dan bisa diambil kelas lain.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Text("Alasan pembatalan", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(reasons, reason, { reason = it })
                Spacer(Modifier.height(12.dp))
                QField(
                    "Catatan (opsional)",
                    note,
                    { note = it },
                    "Tambahkan keterangan untuk Pementor",
                    helper = "Alasan dicatat pada riwayat booking.",
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    "Batalkan booking",
                    onClick = { onConfirm(if (note.isBlank()) reason else "$reason — $note") },
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Tutup", onClick = onClose)
            }
        }
    }
}

@Composable
private fun AddAvailabilityDialog(onClose: () -> Unit, onSave: (Int, String, String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val days = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
    var day by remember { mutableStateOf("Senin") }
    var start by remember { mutableStateOf("16:00") }
    var end by remember { mutableStateOf("17:30") }
    val timePattern = Regex("^\\d{2}:\\d{2}$")
    val valid = timePattern.matches(start) && timePattern.matches(end) && start < end

    Dialog(onDismissRequest = onClose) {
        Surface(color = cs.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(20.dp)) {
                Text("Tambah waktu kosong", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Jam format 24 jam dan harus selesai setelah mulai, contoh 16:00–17:30.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Text("Hari", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(days, day, { day = it })
                Spacer(Modifier.height(12.dp))
                QField("Jam mulai", start, { start = it }, "16:00")
                Spacer(Modifier.height(10.dp))
                QField("Jam selesai", end, { end = it }, "17:30")
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    "Simpan waktu",
                    onClick = { onSave(days.indexOf(day) + 1, start, end) },
                    enabled = valid,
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
    val bookings = Sample.bookings
    val active = bookings.count { it.rawStatus == "ACTIVE" || (it.rawStatus == null && it.status == "Aktif") }
    val cancelled = bookings.count { it.status == "Dibatalkan" }

    PageHead("Riwayat booking", "${Sample.myGroupName.ifBlank { "Kelas" }} · semester 2026/2027 Ganjil")

    QCard(padding = 0) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MiniStat("Total", bookings.size.toString(), Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(cs.outlineVariant))
            MiniStat("Aktif", active.toString(), Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(52.dp).background(cs.outlineVariant))
            MiniStat("Dibatalkan", cancelled.toString(), Modifier.weight(1f))
        }
    }

    SectionHead("Semua pemesanan")
    Text(
        "Terbaru di atas · ${bookings.size} pemesanan tercatat.",
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    QCard(padding = 0) {
        Column {
            bookings.forEachIndexed { index, booking ->
                if (index > 0) Box(Modifier.padding(horizontal = 16.dp)) { DividerLine() }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(booking.date, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text("${booking.time} · ${booking.mentor}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        if (booking.status == "Dibatalkan") {
                            Spacer(Modifier.height(2.dp))
                            Text(booking.note, style = MaterialTheme.typography.labelSmall, color = cs.error)
                        } else {
                            Spacer(Modifier.height(2.dp))
                            Text(booking.note, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                    StatusPill(
                        booking.status,
                        if (booking.status == "Aktif") Tone.POSITIVE else Tone.NEGATIVE,
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Pembatalan paling lambat 24 jam (H-1) sebelum sesi dimulai. Alasan pembatalan tercatat pada riwayat.",
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurfaceVariant,
    )
}
