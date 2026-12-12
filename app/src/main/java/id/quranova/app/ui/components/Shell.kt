package id.quranova.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.X
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.quranova.app.R
import id.quranova.app.ui.theme.HeroChipBg
import id.quranova.app.ui.theme.HeroOnDarkPrimary
import id.quranova.app.ui.theme.HeroOnDarkSecondary
import id.quranova.app.ui.theme.QBrush
import id.quranova.app.ui.theme.ThemePrefs

data class NavItem(val key: String, val label: String, val icon: ImageVector)

/** Logo resmi QURANOVA dari aset drawable baru. */
@Composable
fun QuranovaBrandLogo(size: Int = 34, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Image(
        painter = painterResource(id = R.drawable.logo_quranova_mark),
        contentDescription = "Logo QURANOVA",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size.dp)
            .clip(MaterialTheme.shapes.small)
            .border(1.dp, cs.outlineVariant, MaterialTheme.shapes.small),
    )
}

/** Legacy mark dipertahankan untuk kompatibilitas bila dipanggil. */
@Composable
fun QMark(size: Int = 20, tint: Color = MaterialTheme.colorScheme.primary) {
    Canvas(Modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val sw = h * 0.085f
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.96f)
            lineTo(w * 0.18f, h * 0.46f)
            cubicTo(w * 0.18f, h * 0.16f, w * 0.34f, h * 0.03f, w * 0.5f, h * 0.03f)
            cubicTo(w * 0.66f, h * 0.03f, w * 0.82f, h * 0.16f, w * 0.82f, h * 0.46f)
            lineTo(w * 0.82f, h * 0.96f)
        }
        drawPath(path, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round))
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(w * 0.06f, h * 0.96f),
            end = androidx.compose.ui.geometry.Offset(w * 0.94f, h * 0.96f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun QTopBar(
    subtitle: String,
    onMenu: () -> Unit,
    onSubtitleClick: (() -> Unit)? = null,
    userName: String = "",
) {
    val headerShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(headerShape)
            .background(QBrush.hero),
    ) {
        // Aksen garis putih abstrak tipis agar curved header terlihat lebih hidup tanpa mengganggu keterbacaan.
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val thin = 1.25.dp.toPx()
            val hair = 0.9.dp.toPx()

            // Lengkungan abstrak halus 1 (kanan atas menyapu ke tengah bawah)
            val wave1 = Path().apply {
                moveTo(w * 0.42f, -h * 0.12f)
                cubicTo(w * 0.56f, h * 0.52f, w * 0.78f, h * 0.18f, w * 1.06f, h * 0.72f)
            }
            drawPath(
                path = wave1,
                color = HeroOnDarkPrimary.copy(alpha = 0.11f),
                style = Stroke(width = thin, cap = StrokeCap.Round),
            )

            // Lengkungan gema paralel 2 (sedikit bergeser agar terasa berlapis)
            val wave2 = Path().apply {
                moveTo(w * 0.54f, -h * 0.15f)
                cubicTo(w * 0.68f, h * 0.58f, w * 0.86f, h * 0.34f, w * 1.08f, h * 0.94f)
            }
            drawPath(
                path = wave2,
                color = HeroOnDarkPrimary.copy(alpha = 0.07f),
                style = Stroke(width = hair, cap = StrokeCap.Round),
            )

            // Busur halus di sudut kiri bawah (keseimbangan visual ringan)
            val arcLeft = Path().apply {
                moveTo(-w * 0.04f, h * 0.68f)
                cubicTo(w * 0.10f, h * 0.54f, w * 0.24f, h * 0.86f, w * 0.36f, h * 1.08f)
            }
            drawPath(
                path = arcLeft,
                color = HeroOnDarkPrimary.copy(alpha = 0.08f),
                style = Stroke(width = hair, cap = StrokeCap.Round),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_quranova_white),
                    contentDescription = "Logo QURANOVA",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(46.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .then(if (onSubtitleClick != null) Modifier.clickable { onSubtitleClick() } else Modifier),
                ) {
                    Text(
                        text = "Hallo",
                        style = MaterialTheme.typography.bodySmall,
                        color = HeroOnDarkSecondary,
                        maxLines = 1,
                    )
                    Text(
                        text = userName.ifBlank { "QURANOVA" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = HeroOnDarkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = HeroOnDarkSecondary.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (onSubtitleClick != null) {
                            Spacer(Modifier.width(4.dp))
                            Text("▾", style = MaterialTheme.typography.labelSmall, color = HeroOnDarkPrimary)
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = onMenu,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Lucide.Settings,
                        contentDescription = "Buka menu",
                        tint = HeroOnDarkPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun QBottomBar(
    items: List<NavItem>,
    selectedKey: String,
    onSelect: (NavItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val selectedIndex = items.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "nav-notch-index",
    )

    val barHeight = 64.dp
    val topOverhang = 26.dp
    val circleSize = 48.dp
    val sideInset = 10.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight + topOverhang),
        ) {
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val sideInsetPx = with(density) { sideInset.toPx() }
            val usableWidthPx = (totalWidthPx - sideInsetPx * 2f).coerceAtLeast(1f)
            val tabWidthPx = usableWidthPx / items.size
            val centerX = sideInsetPx + tabWidthPx * (animatedIndex + 0.5f)
            val topYPx = with(density) { topOverhang.toPx() }
            val barHeightPx = with(density) { barHeight.toPx() }
            val cornerR = with(density) { 20.dp.toPx() }
            val notchHalf = with(density) { 39.dp.toPx() }
            val notchDepth = with(density) { 29.dp.toPx() }
            val circleSizePx = with(density) { circleSize.toPx() }

            val barColor = cs.surface
            val borderColor = cs.outlineVariant
            val shadowColor = Color.Black.copy(alpha = 0.07f)

            // Latar belakang melengkung dengan cekungan (notch) animasi halus di bawah ikon aktif
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val topY = topYPx
                val bottomY = topY + barHeightPx
                val r = cornerR.coerceAtMost(barHeightPx / 2f)

                val nLeft = (centerX - notchHalf).coerceAtLeast(r * 0.75f)
                val nRight = (centerX + notchHalf).coerceAtMost(w - r * 0.75f)
                val spanL = centerX - nLeft
                val spanR = nRight - centerX

                fun buildBarPath(yOffset: Float = 0f): Path = Path().apply {
                    val ty = topY + yOffset
                    val by = bottomY + yOffset
                    moveTo(0f, ty + r)
                    quadraticTo(0f, ty, r, ty)
                    if (nLeft > r) {
                        lineTo(nLeft, ty)
                    }
                    // Kurva S masuk ke cekungan bawah lingkaran aktif
                    cubicTo(
                        nLeft + spanL * 0.44f, ty,
                        centerX - spanL * 0.50f, ty + notchDepth,
                        centerX, ty + notchDepth,
                    )
                    // Kurva S keluar dari cekungan kembali ke garis atas bar
                    cubicTo(
                        centerX + spanR * 0.50f, ty + notchDepth,
                        nRight - spanR * 0.44f, ty,
                        nRight, ty,
                    )
                    if (nRight < w - r) {
                        lineTo(w - r, ty)
                    }
                    quadraticTo(w, ty, w, ty + r)
                    lineTo(w, by - r)
                    quadraticTo(w, by, w - r, by)
                    lineTo(r, by)
                    quadraticTo(0f, by, 0f, by - r)
                    close()
                }

                // Bayangan lembut di bawah dock
                drawPath(path = buildBarPath(yOffset = 3.dp.toPx()), color = shadowColor)
                // Permukaan utama dock
                val barPath = buildBarPath()
                drawPath(path = barPath, color = barColor)
                // Garis tepi tipis mengikuti kontur cekungan
                drawPath(
                    path = barPath,
                    color = borderColor,
                    style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Lingkaran aktif mengambang dengan gradien Navy-Slate QURANOVA
            val activeItem = items[selectedIndex]
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (centerX - circleSizePx / 2f).roundToInt(),
                            y = (topYPx - circleSizePx * 0.52f).roundToInt(),
                        )
                    }
                    .size(circleSize)
                    .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(QBrush.hero)
                    .border(2.dp, HeroOnDarkPrimary.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = activeItem.icon,
                    contentDescription = activeItem.label,
                    tint = HeroOnDarkPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }

            // Deretan tab sentuh (ikon + label untuk tab pasif, label tegas untuk tab aktif)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(horizontal = sideInset),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onSelect(item) },
                            )
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        if (!selected) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) cs.primary else cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QMenuSheet(
    visible: Boolean,
    onClose: () -> Unit,
    userName: String,
    userMeta: String,
    contextLine: String,
    navItems: List<NavItem>,
    selectedKey: String,
    onSelect: (NavItem) -> Unit,
    onSignOut: () -> Unit,
    extraTitle: String = "Akses cepat",
    extraItems: List<NavItem> = emptyList(),
    onExtraSelect: (NavItem) -> Unit = {},
    footerAction: Pair<String, () -> Unit>? = null,
) {
    if (!visible) return
    val cs = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = cs.background) {
            Column(
                Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState()),
            ) {
                // Curved Navy-Slate Hero Profile Header (setema dengan Login & QTopBar)
                val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(headerShape)
                        .background(QBrush.hero),
                ) {
                    Canvas(Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val thin = 1.25.dp.toPx()
                        val hair = 0.9.dp.toPx()
                        val wave1 = Path().apply {
                            moveTo(w * 0.40f, -h * 0.10f)
                            cubicTo(w * 0.56f, h * 0.50f, w * 0.78f, h * 0.20f, w * 1.06f, h * 0.75f)
                        }
                        drawPath(wave1, HeroOnDarkPrimary.copy(alpha = 0.11f), style = Stroke(thin, cap = StrokeCap.Round))
                        val wave2 = Path().apply {
                            moveTo(w * 0.52f, -h * 0.14f)
                            cubicTo(w * 0.68f, h * 0.56f, w * 0.86f, h * 0.36f, w * 1.08f, h * 0.94f)
                        }
                        drawPath(wave2, HeroOnDarkPrimary.copy(alpha = 0.07f), style = Stroke(hair, cap = StrokeCap.Round))
                    }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logo_quranova_white),
                                contentDescription = "Logo QURANOVA",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(34.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "QURANOVA",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.6.sp,
                                ),
                                color = HeroOnDarkPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    Lucide.X,
                                    contentDescription = "Tutup menu",
                                    tint = HeroOnDarkPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(HeroChipBg.copy(alpha = 0.16f))
                                .border(1.dp, HeroOnDarkPrimary.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                .padding(14.dp),
                        ) {
                            Column {
                                Text(
                                    userName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = HeroOnDarkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    userMeta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HeroOnDarkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (contextLine.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        contextLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HeroOnDarkSecondary.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                ) {
                    Text(
                        "Navigasi",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
                    )
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.outlinedCardColors(containerColor = cs.surface),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                    ) {
                        Column(Modifier.padding(6.dp)) {
                            navItems.forEach { item ->
                                MenuRow(
                                    label = item.label,
                                    selected = item.key == selectedKey,
                                    icon = item.icon,
                                    onClick = { onSelect(item); onClose() },
                                )
                            }
                        }
                    }
                    if (extraItems.isNotEmpty()) {
                        Spacer(Modifier.height(18.dp))
                        Text(
                            extraTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
                        )
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.outlinedCardColors(containerColor = cs.surface),
                            border = BorderStroke(1.dp, cs.outlineVariant),
                        ) {
                            Column(Modifier.padding(6.dp)) {
                                extraItems.forEach { item ->
                                    MenuRow(
                                        label = item.label,
                                        selected = false,
                                        icon = item.icon,
                                        onClick = { onExtraSelect(item); onClose() },
                                    )
                                }
                            }
                        }
                    }
                    if (footerAction != null) {
                        Spacer(Modifier.height(16.dp))
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.outlinedCardColors(containerColor = cs.surface),
                            border = BorderStroke(1.dp, cs.outlineVariant),
                        ) {
                            Column(Modifier.padding(6.dp)) {
                                MenuRow(
                                    label = footerAction.first,
                                    selected = false,
                                    icon = Lucide.Settings,
                                    onClick = { onClose(); footerAction.second() },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        "Tampilan",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
                    )
                    val context = LocalContext.current
                    val isDark = ThemePrefs.darkMode
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.outlinedCardColors(containerColor = cs.surface),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { ThemePrefs.setDarkMode(context, !isDark) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cs.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isDark) Lucide.Moon else Lucide.Sun,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Mode gelap",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    if (isDark) "Aktif" else "Nonaktif",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = isDark,
                                onCheckedChange = { ThemePrefs.setDarkMode(context, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = cs.onPrimary,
                                    checkedTrackColor = cs.primary,
                                    uncheckedThumbColor = cs.outline,
                                    uncheckedTrackColor = cs.surfaceVariant,
                                    uncheckedBorderColor = cs.outline,
                                ),
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.error.copy(alpha = 0.08f))
                            .border(1.dp, cs.error.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .clickable { onSignOut() }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Lucide.LogOut,
                            contentDescription = null,
                            tint = cs.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Keluar dari akun",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.error,
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun MenuRow(label: String, selected: Boolean, icon: ImageVector?, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) cs.primaryContainer else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) cs.primary else cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) cs.onPrimaryContainer else cs.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(Lucide.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun PageHead(title: String, subline: String? = null) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
        if (subline != null) {
            Spacer(Modifier.height(4.dp))
            Text(subline, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
fun SectionHead(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = cs.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button) { onAction() }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
fun DividerLine() {
    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
}
