package id.quranova.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import android.widget.Toast
import id.quranova.app.data.Live
import id.quranova.app.data.RepoWrite
import id.quranova.app.data.Sample
import id.quranova.app.data.Sync
import id.quranova.app.data.Weights
import id.quranova.app.ui.components.DividerLine
import id.quranova.app.ui.components.PageHead
import id.quranova.app.ui.components.PrimaryButton
import id.quranova.app.ui.components.QCard
import id.quranova.app.ui.components.QConfirmDialog
import id.quranova.app.ui.components.SectionHead
import id.quranova.app.ui.components.StatusPill
import id.quranova.app.ui.components.Tone
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.Q
import kotlinx.coroutines.launch

@Composable
fun AdminBobotScreen() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val base = Sample.weights ?: Weights()
    var attendance by remember(base) { mutableStateOf(base.attendance) }
    var assignment by remember(base) { mutableStateOf(base.assignment) }
    var quiz by remember(base) { mutableStateOf(base.quiz) }
    var memorization by remember(base) { mutableStateOf(base.memorization) }
    var mentor by remember(base) { mutableStateOf(base.mentor) }
    var minSurah by remember { mutableStateOf(Sample.weightMinSurah) }
    var siakad by remember { mutableStateOf(Sample.weightSiakad) }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val savedVersion = Sample.weightVersion

    val total = attendance + assignment + quiz + memorization + mentor
    val changed = total != 100

    PageHead("Bobot penilaian", "Konfigurasi v$savedVersion · total $total%")

    Spacer(Modifier.height(12.dp))
    QCard {
        WeightStepper("Kehadiran", attendance) { attendance = it }
        DividerLine()
        WeightStepper("Tugas rangkuman", assignment) { assignment = it }
        DividerLine()
        WeightStepper("Kuis latihan", quiz) { quiz = it }
        DividerLine()
        WeightStepper("Capaian hafalan", memorization) { memorization = it }
        DividerLine()
        WeightStepper("Progres mentoring", mentor) { mentor = it }
        Spacer(Modifier.height(12.dp))
        DividerLine()
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Total", fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(
                "$total%",
                fontFamily = GeistMono,
                fontSize = 20.sp,
                color = if (changed) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.width(10.dp))
            StatusPill(if (changed) "Belum pas" else "Pas 100%", if (changed) Tone.NEGATIVE else Tone.POSITIVE)
        }
    }

    SectionHead("Syarat & kontribusi")
    QCard {
        CountStepper("Surah minimum untuk nilai A", minSurah, 0, 25) { minSurah = it }
        Spacer(Modifier.height(6.dp))
        DividerLine()
        Spacer(Modifier.height(6.dp))
        CountStepper("Kontribusi mentoring ke SIAKAD", siakad, 0, 100, suffix = "%") { siakad = it }
    }

    SectionHead("Dampak perubahan")
    QCard {
        ImpactRow("Versi berlaku", "v$savedVersion")
        ImpactRow("Versi baru", "v${savedVersion + 1}")
        ImpactRow("Nilai disahkan", "tetap memakai v$savedVersion")
        ImpactRow("Rekap mahasiswa", "dihitung ulang otomatis")
    }

    Spacer(Modifier.height(18.dp))
    PrimaryButton(
        if (savedVersion > 1) "Simpan sebagai v${savedVersion + 1}" else "Simpan sebagai v2",
        onClick = { confirm = true },
        enabled = !changed,
    )

    if (confirm) {
        QConfirmDialog(
            title = "Simpan bobot v${savedVersion + 1}?",
            body = "Bobot baru berlaku untuk perhitungan berikutnya. Nilai yang sudah disahkan tetap memakai v$savedVersion.",
            confirm = "Simpan versi",
            onConfirm = {
                val profile = Live.profile
                if (profile == null) {
                    Toast.makeText(context, "Masuk sebagai Admin untuk menyimpan bobot", Toast.LENGTH_LONG).show()
                    confirm = false
                } else if (!busy) {
                    busy = true
                    scope.launch {
                        RepoWrite.adminSaveWeights(
                            attendance = attendance,
                            assignment = assignment,
                            quiz = quiz,
                            memorization = memorization,
                            mentor = mentor,
                            minSurah = minSurah,
                            siakad = siakad,
                        ).onSuccess {
                            Sync.refresh(profile)
                            confirm = false
                        }.onFailure {
                            Toast.makeText(context, it.message ?: "Gagal menyimpan bobot", Toast.LENGTH_LONG).show()
                        }
                        busy = false
                    }
                }
            },
            onDismiss = { if (!busy) confirm = false },
        )
    }
}

@Composable
private fun WeightStepper(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        StepperButton("−", enabled = value > 0) { onChange(value - 5) }
        Text(
            "$value%",
            fontFamily = GeistMono,
            fontSize = 15.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(52.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        StepperButton("+", enabled = value < 100) { onChange(value + 5) }
    }
}

@Composable
private fun CountStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    suffix: String = "",
    onChange: (Int) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        StepperButton("−", enabled = value > min) { onChange(value - 1) }
        Text(
            "$value$suffix",
            fontFamily = GeistMono,
            fontSize = 14.sp,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(52.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        StepperButton("+", enabled = value < max) { onChange(value + 1) }
    }
}

@Composable
private fun StepperButton(sign: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .background(if (enabled) androidx.compose.material3.MaterialTheme.colorScheme.surface else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
            .border(1.dp, if (enabled) androidx.compose.material3.MaterialTheme.colorScheme.outline else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
            .then(if (enabled) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(sign, fontSize = 16.sp, color = if (enabled) androidx.compose.material3.MaterialTheme.colorScheme.onSurface else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ImpactRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, fontSize = 13.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontSize = 12.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
    }
}
