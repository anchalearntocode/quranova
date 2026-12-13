package id.quranova.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import androidx.compose.ui.graphics.Path
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.X
import id.quranova.app.data.Gender
import id.quranova.app.ui.theme.GeistMono
import id.quranova.app.ui.theme.HeroChipBg
import id.quranova.app.ui.theme.HeroOnDarkPrimary
import id.quranova.app.ui.theme.HeroOnDarkSecondary
import id.quranova.app.ui.theme.HeroTrackBg
import id.quranova.app.ui.theme.LocalExtendedColors
import id.quranova.app.ui.theme.NavyPrimary
import id.quranova.app.ui.theme.Poppins
import id.quranova.app.ui.theme.QBrush
import java.util.Locale

fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v).replace('.', ',')
fun fmtScore(v: Double): String = String.format(Locale.US, "%.0f", v)

@Composable
fun QCard(
    modifier: Modifier = Modifier,
    padding: Int = 16,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    val border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    if (onClick != null) {
        OutlinedCard(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = colors,
            border = border,
        ) {
            Column(Modifier.padding(padding.dp)) { content() }
        }
    } else {
        OutlinedCard(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = colors,
            border = border,
        ) {
            Column(Modifier.padding(padding.dp)) { content() }
        }
    }
}

enum class Tone { POSITIVE, NEGATIVE, WARNING, NEUTRAL, DATA }

@Composable
fun StatusPill(text: String, tone: Tone) {
    val ext = LocalExtendedColors.current
    val (bg, ink) = when (tone) {
        Tone.POSITIVE -> ext.statusVerified.container to ext.statusVerified.onContainer
        Tone.NEGATIVE -> ext.statusRejected.container to ext.statusRejected.onContainer
        Tone.WARNING -> ext.statusPending.container to ext.statusPending.onContainer
        Tone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        Tone.DATA -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun GenderBadge(gender: Gender) {
    val ext = LocalExtendedColors.current
    val pair = if (gender == Gender.IKHWAN) ext.groupIkhwan else ext.groupAkhwat
    Box(
        Modifier
            .clip(MaterialTheme.shapes.small)
            .background(pair.container)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = gender.label,
            style = MaterialTheme.typography.labelSmall,
            color = pair.onContainer,
            maxLines = 1,
        )
    }
}

@Composable
fun GradeAMilestoneBanner(
    surahPassed: Int,
    mentorScore: Double,
    modifier: Modifier = Modifier,
) {
    val ext = LocalExtendedColors.current
    val eligible = surahPassed >= 20 && mentorScore >= 60.0
    val pair = if (eligible) ext.hafalanLulus else ext.gradeAHighlight
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(pair.container)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Lucide.Award,
            contentDescription = null,
            tint = pair.onContainer,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = if (eligible) {
                "Syarat Nilai A terpenuhi ($surahPassed/25 surah lulus)."
            } else {
                "Syarat Nilai A: minimal 20 surah lulus ($surahPassed/25) dan nilai mentoring >= 60."
            },
            style = MaterialTheme.typography.bodySmall,
            color = pair.onContainer,
        )
    }
}

data class QStat(val label: String, val value: String, val unit: String? = null)

/** Tinted Icon Box (DESIGN.md §7): ikon 20dp di kotak 40dp, primaryContainer + tint primary. */
@Composable
fun TintedIconBox(icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(cs.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
    }
}

/** Header kartu: tinted icon + label kecil + slot trailing (badge/pill). */
@Composable
fun CardHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TintedIconBox(icon)
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) trailing()
    }
}

@Composable
fun StatStrip(stats: List<QStat>, columns: Int = stats.size) {
    val cs = MaterialTheme.colorScheme
    QCard(padding = 0) {
        Column {
            val rows = stats.chunked(columns)
            rows.forEachIndexed { rowIndex, row ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    row.forEachIndexed { index, stat ->
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                stat.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    stat.value,
                                    fontFamily = GeistMono,
                                    fontSize = 24.sp,
                                    lineHeight = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                )
                                if (stat.unit != null) {
                                    Text(
                                        " ${stat.unit}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 3.dp),
                                    )
                                }
                            }
                        }
                        if (index < row.size - 1) {
                            Box(
                                Modifier
                                    .width(1.dp)
                                    .height(40.dp)
                                    .background(cs.outlineVariant),
                            )
                        }
                    }
                }
                if (rowIndex < rows.lastIndex) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(cs.outlineVariant),
                    )
                }
            }
        }
    }
}

/** Progress bar sesuai DESIGN.md: tinggi 8dp, stroke round, surfaceVariant track & progressFill. */
@Composable
fun ProgressTrack(
    ratio: Float,
    left: String? = null,
    right: String? = null,
    markerRatio: Float? = null,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val clamped = ratio.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 600),
        label = "progress-track",
    )
    val fillColor = if (clamped >= 1f) cs.tertiary else ext.progressFill.container
    Column(Modifier.fillMaxWidth()) {
        if (left != null || right != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (left != null) {
                    Text(
                        left,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (right != null) {
                    Text(
                        right,
                        fontFamily = GeistMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.onSurface,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(cs.surfaceVariant)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
                    contentDescription = right ?: left ?: "Progres"
                }
                .then(
                    if (markerRatio != null) {
                        Modifier.drawBehind {
                            val x = size.width * markerRatio.coerceIn(0f, 1f)
                            drawLine(
                                color = cs.primary,
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (animated > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(animated)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(fillColor),
                )
            }
        }
    }
}

@Composable
fun QRow(
    title: String,
    subline: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subline != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subline,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
        if (showChevron) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Lucide.ChevronRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .then(
                if (enabled) Modifier.background(QBrush.hero)
                else Modifier.background(cs.surfaceVariant),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (enabled) HeroOnDarkPrimary else cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Kartu hero Navy-Slate seragam dengan Login, Splash, dan QTopBar untuk ringkasan tiap role. */
@Composable
fun QHeroCard(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    pill: String? = null,
    stats: List<Pair<String, String>> = emptyList(),
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(QBrush.hero)
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.55f), shape),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val thin = 1.2.dp.toPx()
            val hair = 0.85.dp.toPx()
            val wave1 = Path().apply {
                moveTo(w * 0.45f, -h * 0.10f)
                cubicTo(w * 0.62f, h * 0.48f, w * 0.82f, h * 0.16f, w * 1.06f, h * 0.70f)
            }
            drawPath(wave1, HeroOnDarkPrimary.copy(alpha = 0.10f), style = Stroke(thin, cap = StrokeCap.Round))
            val wave2 = Path().apply {
                moveTo(w * 0.58f, -h * 0.12f)
                cubicTo(w * 0.72f, h * 0.55f, w * 0.88f, h * 0.34f, w * 1.08f, h * 0.92f)
            }
            drawPath(wave2, HeroOnDarkPrimary.copy(alpha = 0.06f), style = Stroke(hair, cap = StrokeCap.Round))
        }
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelMedium,
                    color = HeroOnDarkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (pill != null) {
                    Spacer(Modifier.width(8.dp))
                    HeroChip(pill)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = HeroOnDarkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = HeroOnDarkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (stats.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(HeroChipBg.copy(alpha = 0.14f))
                        .border(1.dp, HeroOnDarkPrimary.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    stats.forEachIndexed { index, (label, value) ->
                        if (index > 0) {
                            Box(
                                Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(HeroOnDarkPrimary.copy(alpha = 0.16f)),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = value,
                                fontFamily = GeistMono,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = HeroOnDarkPrimary,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = HeroOnDarkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(HeroOnDarkPrimary)
                        .clickable(onClick = onAction)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = NavyPrimary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = null,
                        tint = NavyPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/** Hero card utama dengan gradien Navy-Slate editorial sesuai logo & DESIGN.md. */
@Composable
fun HeroScoreCard(
    label: String,
    score: String,
    letter: String,
    note: String,
    ratio: Float,
    left: String,
    right: String,
    trailing: String? = null,
    pill: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val animated by animateFloatAsState(
        targetValue = ratio.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "hero-score",
    )
    val shape = MaterialTheme.shapes.large
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(QBrush.hero)
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.6f), shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = HeroOnDarkSecondary,
                modifier = Modifier.weight(1f),
            )
            if (pill != null) {
                HeroChip(pill)
                if (trailing != null) Spacer(Modifier.width(6.dp))
            }
            if (trailing != null) HeroChip(trailing)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                score,
                fontFamily = GeistMono,
                fontSize = 38.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Bold,
                color = HeroOnDarkPrimary,
            )
            Text(
                "  $letter",
                style = MaterialTheme.typography.headlineSmall,
                color = HeroOnDarkPrimary,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            note,
            style = MaterialTheme.typography.bodySmall,
            color = HeroOnDarkSecondary,
        )
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(HeroTrackBg),
        ) {
            if (animated > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(animated)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(QBrush.heroBar),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row {
            Text(
                left,
                style = MaterialTheme.typography.labelSmall,
                color = HeroOnDarkSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                right,
                fontFamily = GeistMono,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = HeroOnDarkPrimary,
            )
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(HeroChipBg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = HeroOnDarkPrimary,
            maxLines = 1,
        )
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, cs.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = cs.surface,
            contentColor = cs.primary,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TextAction(
    text: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 8.dp),
    )
}

@Composable
fun QField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    error: String? = null,
    helper: String? = null,
) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = if (placeholder.isNotEmpty()) {
                { Text(placeholder, color = cs.onSurfaceVariant.copy(alpha = 0.7f)) }
            } else null,
            singleLine = true,
            isError = error != null,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = cs.surface,
                unfocusedContainerColor = cs.surface,
                focusedBorderColor = cs.primary,
                unfocusedBorderColor = cs.outline,
                errorBorderColor = cs.error,
                focusedLabelColor = cs.primary,
                unfocusedLabelColor = cs.onSurfaceVariant,
                cursorColor = cs.primary,
            ),
            supportingText = when {
                error != null -> {
                    { Text(error, style = MaterialTheme.typography.bodySmall, color = cs.error) }
                }
                helper != null -> {
                    { Text(helper, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                }
                else -> null
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun EmptyFrame(text: String) {
    val cs = MaterialTheme.colorScheme
    val strokeColor = cs.outline
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .drawBehind {
                drawRoundRect(
                    color = strokeColor,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                    ),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                )
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    QCard(padding = 24) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Lucide.Info,
                contentDescription = null,
                tint = cs.outline,
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                SecondaryButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

@Composable
fun UnderlineTabs(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            options.forEach { option ->
                val active = option == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(option) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (active) cs.primary else cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .background(if (active) cs.primary else Color.Transparent),
                    )
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(cs.outlineVariant),
        )
    }
}

/** Horizontal filter chips dengan target sentuh nyaman dan kontras M3. */
@Composable
fun FilterChips(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val active = option == selected
            Box(
                Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (active) cs.primary else cs.surface)
                    .border(1.dp, if (active) cs.primary else cs.outlineVariant, RoundedCornerShape(999.dp))
                    .clickable { onSelect(option) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) cs.onPrimary else cs.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun KeyValueRow(label: String, value: String, mono: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = if (mono) GeistMono else Poppins,
                fontWeight = FontWeight.Medium,
            ),
            color = cs.onSurface,
        )
    }
}

@Composable
fun QConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        shape = MaterialTheme.shapes.large,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    confirm,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (danger) cs.error else cs.primary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
            }
        },
    )
}

/** Search input seragam dengan ikon Icons.Rounded.Search dan bentuk M3. */
@Composable
fun QSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "Cari",
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = cs.onSurfaceVariant) },
        leadingIcon = {
            Icon(
                imageVector = Lucide.Search,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = cs.surface,
            unfocusedContainerColor = cs.surface,
            focusedBorderColor = cs.primary,
            unfocusedBorderColor = cs.outlineVariant,
            cursorColor = cs.primary,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Radial progress untuk indikator capaian hafalan / presensi. */
@Composable
fun ProgressRing(
    ratio: Float,
    label: String,
    sublabel: String? = null,
    size: Int = 64,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val clamped = ratio.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 700),
        label = "progress-ring",
    )
    val trackColor = cs.surfaceVariant
    val arcColor = accentColor ?: if (clamped >= 1f) cs.tertiary else ext.progressFill.container
    Box(
        modifier
            .size(size.dp)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
                contentDescription = label
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * 0.11f
            val diameter = this.size.minDimension - stroke
            drawCircle(
                color = trackColor,
                radius = diameter / 2,
                style = Stroke(stroke),
            )
            if (animated > 0f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(diameter, diameter),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                label,
                fontFamily = GeistMono,
                fontSize = (size * 0.24f).sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
            )
            if (sublabel != null) {
                Text(
                    sublabel,
                    fontSize = (size * 0.15f).sp,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Skeleton Loading (shimmer) — dipakai saat sinkronisasi pertama belum selesai.
// -----------------------------------------------------------------------------

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 8,
) {
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "skeleton")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skeleton-shift",
    )
    Box(
        modifier
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(
                        cs.surfaceVariant,
                        cs.outlineVariant.copy(alpha = 0.55f),
                        cs.surfaceVariant,
                    ),
                    start = Offset(x = 900f * shift, y = 0f),
                    end = Offset(x = 900f * shift + 500f, y = 500f),
                ),
            ),
    )
}

/** Placeholder beranda: hero nilai, kartu kehadiran, kartu hafalan. */
@Composable
fun BerandaSkeleton() {
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(6.dp))
        QCard(padding = 16) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { SkeletonBlock(Modifier.weight(1f).height(64.dp), 12) }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { SkeletonBlock(Modifier.weight(1f).height(64.dp), 12) }
            }
        }
        Spacer(Modifier.height(14.dp))
        QCard {
            SkeletonBlock(Modifier.fillMaxWidth(0.4f).height(14.dp), 6)
            Spacer(Modifier.height(12.dp))
            SkeletonBlock(Modifier.fillMaxWidth(0.55f).height(34.dp), 8)
            Spacer(Modifier.height(14.dp))
            SkeletonBlock(Modifier.fillMaxWidth().height(8.dp), 999)
        }
        Spacer(Modifier.height(24.dp))
        QCard {
            SkeletonBlock(Modifier.fillMaxWidth(0.3f).height(14.dp), 6)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.5f).height(30.dp), 8)
                    Spacer(Modifier.height(8.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.7f).height(12.dp), 6)
                }
                SkeletonBlock(Modifier.size(64.dp), 32)
            }
            Spacer(Modifier.height(14.dp))
            SkeletonBlock(Modifier.fillMaxWidth().height(36.dp), 12)
        }
        Spacer(Modifier.height(24.dp))
        QCard {
            SkeletonBlock(Modifier.fillMaxWidth(0.35f).height(14.dp), 6)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.5f).height(30.dp), 8)
                    Spacer(Modifier.height(8.dp))
                    SkeletonBlock(Modifier.fillMaxWidth(0.6f).height(12.dp), 6)
                }
                SkeletonBlock(Modifier.size(62.dp), 31)
            }
            Spacer(Modifier.height(16.dp))
            SkeletonBlock(Modifier.fillMaxWidth().height(8.dp), 999)
            Spacer(Modifier.height(14.dp))
            SkeletonBlock(Modifier.fillMaxWidth().height(52.dp), 12)
        }
    }
}

/** Bottom sheet standar aplikasi: drag handle, scroll vertikal, padding 20dp. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QBottomSheet(
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = cs.surface,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = cs.outlineVariant) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            content = content,
        )
    }
}

/** Header seragam bottom sheet: tile ikon, kicker, judul, aksi tutup. */
@Composable
fun SheetHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    kicker: String,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    closeDescription: String = "Tutup",
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(cs.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (onClose != null) {
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                Icon(Lucide.X, contentDescription = closeDescription, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
    }
}
