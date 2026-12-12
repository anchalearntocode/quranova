package id.quranova.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.quranova.app.data.MemorizationStatus
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.LocalExtendedColors
import id.quranova.app.ui.theme.QuranTextStyles

enum class AttendanceKind(val label: String) {
    HADIR("Hadir"), IZIN("Izin"), SAKIT("Sakit"), ALPA("Alpa"), BELUM("Belum")
}

@Composable
fun AttendanceStrip(
    kinds: List<AttendanceKind>,
    total: Int = 16,
    showLegend: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val cells = (0 until total).map { kinds.getOrNull(it) ?: AttendanceKind.BELUM }
    val hadirColor = cs.tertiary
    val izinColor = cs.secondary.copy(alpha = 0.65f)
    val sakitColor = cs.outline
    val alpaColor = cs.error.copy(alpha = 0.78f)

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    val counts = AttendanceKind.entries
                        .filter { it != AttendanceKind.BELUM }
                        .joinToString(", ") { k -> "${k.label} ${cells.count { it == k }}" }
                    contentDescription = "Rekap presensi: $counts"
                },
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            cells.forEach { kind ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            when (kind) {
                                AttendanceKind.HADIR -> hadirColor
                                AttendanceKind.IZIN -> izinColor
                                AttendanceKind.SAKIT -> Color.Transparent
                                AttendanceKind.ALPA -> alpaColor
                                AttendanceKind.BELUM -> cs.surfaceVariant
                            },
                        )
                        .then(
                            if (kind == AttendanceKind.SAKIT) {
                                // Pola garis diagonal = isyarat kedua selain warna (WCAG 1.4.1).
                                Modifier
                                    .drawBehind {
                                        val step = 5.dp.toPx()
                                        var x = -size.height
                                        while (x < size.width) {
                                            drawLine(
                                                color = sakitColor,
                                                start = Offset(x, size.height),
                                                end = Offset(x + size.height, 0f),
                                                strokeWidth = 1.dp.toPx(),
                                            )
                                            x += step
                                        }
                                    }
                                    .border(1.2.dp, sakitColor, RoundedCornerShape(4.dp))
                            } else {
                                Modifier
                            },
                        ),
                )
            }
        }
        if (showLegend) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendItem(hadirColor, "Hadir")
                LegendItem(izinColor, "Izin")
                LegendItem(Color.Transparent, "Sakit", border = sakitColor)
                LegendItem(alpaColor, "Alpa")
                LegendItem(cs.surfaceVariant, "Belum")
            }
        }
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    border: Color? = null,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
                .then(if (border != null) Modifier.border(1.dp, border, CircleShape) else Modifier),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

data class SurahRowData(
    val number: Int,
    val latin: String,
    val arabic: String,
    val ayah: Int,
    val passed: Boolean,
    val score: Double?,
    val status: MemorizationStatus? = null,
    val note: String? = null,
)

@Composable
fun SurahRow(data: SurahRowData, onClick: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val resolvedStatus = data.status ?: if (data.passed) MemorizationStatus.LULUS else MemorizationStatus.BELUM_SETOR
    val statusPair = when (resolvedStatus) {
        MemorizationStatus.LULUS -> ext.hafalanLulus
        MemorizationStatus.MENUNGGU_REVIEW -> ext.hafalanReview
        MemorizationStatus.PERLU_PERBAIKAN -> ext.hafalanRevisi
        MemorizationStatus.BELUM_SETOR -> ext.hafalanBelum
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = data.number.toString().padStart(2, '0'),
                    style = QuranTextStyles.surahIndex,
                    color = cs.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = data.latin,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${data.ayah} ayat", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    if (data.score != null) {
                        Text("  ·  ", style = MaterialTheme.typography.bodySmall, color = cs.outline)
                        Text(
                            fmtScore(data.score),
                            fontFamily = GeistMono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = cs.onSurface,
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = data.arabic,
                    style = QuranTextStyles.arabicSurahCompact,
                    color = cs.onSurface,
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(statusPair.container)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = resolvedStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusPair.onContainer,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun ScoreBarRow(label: String, weight: Int, value: Double, note: String? = null) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, modifier = Modifier.weight(1f))
            Text("bobot $weight%", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            Text(
                fmt1(value),
                fontFamily = GeistMono,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
            )
        }
        if (note != null) {
            Spacer(Modifier.height(3.dp))
            Text(note, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(cs.surfaceVariant),
        ) {
            Box(
                Modifier
                    .fillMaxWidth((value / 100.0).toFloat().coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (value < 60) cs.error else ext.progressFill.container),
            )
        }
    }
}

@Composable
fun DistributionBars(items: List<Pair<String, Int>>, labelWidth: Int = 64) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val max = items.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, count) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    fontFamily = GeistMono,
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.width(labelWidth.dp),
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(cs.surfaceVariant),
                ) {
                    if (count > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth(count.toFloat() / max)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (count == max) ext.progressFill.container else cs.primary),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    count.toString(),
                    fontFamily = GeistMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = cs.onSurface,
                    modifier = Modifier.width(24.dp),
                )
            }
        }
    }
}
