package id.quranova.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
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
import id.quranova.app.data.Live
import id.quranova.app.data.Offering
import id.quranova.app.data.RepoWrite
import id.quranova.app.data.Sample
import id.quranova.app.data.Sync
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.EmptyFrame
import id.quranova.app.ui.components.FilterChips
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
import kotlinx.coroutines.launch

private const val MAX_OFFERINGS = 3
private const val SESSION_MINUTES = 90
private const val SLOT_MIN = 4 * 60
private const val SLOT_MAX = 21 * 60

private val DAY_LABELS = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

private fun clock(minutes: Int): String =
    "%02d:%02d".format(minutes / 60, minutes % 60)

@Composable
fun MentorSlotScreen(groupName: String) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val profile = Live.profile
    val mentorName = profile?.name
        ?: if (groupName.startsWith("Akhwat")) Sample.mentorAkhwat.name else Sample.mentorIkhwan.name
    val myOfferings = Sample.offerings.filter { offering ->
        if (profile != null) offering.mentorId == profile.id else offering.mentor == mentorName
    }
    val open = myOfferings.count { it.isOpen }
    val taken = myOfferings.count { it.status == "TAKEN" }
    val active = open + taken
    val subuhCount = myOfferings.count { it.subuh }
    val term = Sample.term

    var busy by remember { mutableStateOf(false) }
    var addOpen by remember { mutableStateOf(false) }
    var withdraw by remember { mutableStateOf<Offering?>(null) }

    Spacer(Modifier.height(6.dp))
    QHeroCard(
        eyebrow = "Jadwal tetap · $groupName",
        title = "$active / $MAX_OFFERINGS jadwal",
        subtitle = "Berlaku setiap pekan sampai ${term?.endDate ?: "semester selesai"}",
        pill = if (subuhCount > 0) "$subuhCount subuh" else mentorName,
        stats = listOf(
            "Terbuka" to "$open",
            "Dipakai" to "$taken",
            "Subuh" to "$subuhCount",
        ),
    )

    SectionHead("Tawaran jadwal")
    if (myOfferings.isEmpty()) {
        EmptyFrame("Belum ada jadwal. Tambahkan hari dan jam agar PJ kelas dapat memilihmu.")
    }
    myOfferings.forEach { offering ->
        val isTaken = offering.status == "TAKEN"
        QCard(modifier = Modifier.padding(bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Setiap ${offering.dayName}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (offering.subuh) {
                            Spacer(Modifier.width(8.dp))
                            StatusPill("Subuh", Tone.DATA)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        offering.time,
                        fontFamily = GeistMono,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (isTaken) {
                            offering.takenByGroup?.let { "Dipakai $it" } ?: "Sudah dipakai kelas"
                        } else {
                            "Terbuka untuk PJ kelas"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(10.dp))
                StatusPill(
                    if (isTaken) "Dipakai kelas" else "Terbuka",
                    if (isTaken) Tone.NEUTRAL else Tone.POSITIVE,
                )
            }
            if (!isTaken) {
                Spacer(Modifier.height(10.dp))
                DividerLine()
                Spacer(Modifier.height(2.dp))
                TextAction(
                    "Tarik jadwal",
                    onClick = { if (!busy) withdraw = offering },
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }

    Spacer(Modifier.height(4.dp))
    if (active < MAX_OFFERINGS) {
        PrimaryButton(
            "Tambah jadwal ($active/$MAX_OFFERINGS)",
            onClick = { addOpen = true },
            enabled = !busy,
        )
    } else {
        Text(
            "Batas $MAX_OFFERINGS jadwal tercapai.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (addOpen) {
        AddOfferingDialog(
            onClose = { if (!busy) addOpen = false },
            onSave = { day, start, end, subuh ->
                val p = Live.profile
                if (p == null) {
                    Toast.makeText(context, "Masuk sebagai Pementor untuk menambah jadwal", Toast.LENGTH_LONG).show()
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.saveOffering(day = day, start = start, end = end, subuh = subuh)
                            .onSuccess { Sync.refresh(p) }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal menambah jadwal", Toast.LENGTH_LONG).show()
                            }
                        busy = false
                        addOpen = false
                    }
                }
            },
        )
    }
    withdraw?.let { offering ->
        QConfirmDialog(
            title = "Tarik jadwal ${offering.dayName}?",
            body = "Jadwal ${offering.time} ditarik dari daftar PJ kelas. Kamu bisa membuka jadwal baru nanti.",
            confirm = "Tarik jadwal",
            onConfirm = {
                val p = Live.profile
                if (p != null && !busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.withdrawOffering(offering.id)
                            .onSuccess { Sync.refresh(p) }
                            .onFailure {
                                Toast.makeText(context, it.message ?: "Gagal menarik jadwal", Toast.LENGTH_LONG).show()
                            }
                        busy = false
                    }
                }
                withdraw = null
            },
            onDismiss = { withdraw = null },
            danger = true,
        )
    }
}

@Composable
private fun AddOfferingDialog(
    onClose: () -> Unit,
    onSave: (Int, String, String, Boolean) -> Unit,
) {
    var dayLabel by remember { mutableStateOf(DAY_LABELS.first()) }
    var startMin by remember { mutableStateOf(19 * 60 + 30) }
    val startStr = clock(startMin)
    val endStr = clock(startMin + SESSION_MINUTES)
    val subuh = startStr == "04:30"

    Dialog(onDismissRequest = onClose) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(18.dp)) {
                Text("Tambah jadwal tetap", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(14.dp))
                Text("Hari", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FilterChips(DAY_LABELS, dayLabel, { dayLabel = it })
                Spacer(Modifier.height(12.dp))
                Text("Jam mulai", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(2.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextAction(
                        "−30 mnt",
                        onClick = { if (startMin - 30 >= SLOT_MIN) startMin -= 30 },
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "$startStr–$endStr",
                        fontFamily = GeistMono,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TextAction(
                        "+30 mnt",
                        onClick = { if (startMin + 30 <= SLOT_MAX) startMin += 30 },
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (subuh) {
                    Spacer(Modifier.height(4.dp))
                    StatusPill("Sesi subuh", Tone.DATA)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    "Simpan jadwal",
                    onClick = { onSave(DAY_LABELS.indexOf(dayLabel) + 1, startStr, endStr, subuh) },
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Tutup", onClick = onClose)
            }
        }
    }
}