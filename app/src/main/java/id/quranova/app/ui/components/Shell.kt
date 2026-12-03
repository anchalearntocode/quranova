package id.quranova.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
                    painter = painterResource(id = R.drawable.logo_quranova_mark),
                    contentDescription = "Logo QURANOVA",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(HeroOnDarkPrimary)
                        .border(1.5.dp, HeroOnDarkPrimary.copy(alpha = 0.35f), CircleShape),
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
                    modifier = Modifier.size(44.dp),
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
fun QBottomBar(items: List<NavItem>, selectedKey: String, onSelect: (NavItem) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(cs.surface)) {
        HorizontalDivider(thickness = 1.dp, color = cs.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = item.key == selectedKey
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable { onSelect(item) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) cs.primaryContainer else Color.Transparent)
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = item.label,
                            tint = if (selected) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QuranovaBrandLogo(size = 34)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "QURANOVA",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Tutup menu",
                            tint = cs.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Text(
                    contextLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.outlinedCardColors(containerColor = cs.surface),
                    border = BorderStroke(1.dp, cs.outlineVariant),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(userName, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text(userMeta, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(20.dp))
                navItems.forEach { item ->
                    MenuRow(
                        label = item.label,
                        selected = item.key == selectedKey,
                        icon = item.icon,
                        onClick = { onSelect(item); onClose() },
                    )
                }
                if (extraItems.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        extraTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
                    )
                    extraItems.forEach { item ->
                        MenuRow(
                            label = item.label,
                            selected = false,
                            icon = item.icon,
                            onClick = { onExtraSelect(item); onClose() },
                        )
                    }
                }
                if (footerAction != null) {
                    Spacer(Modifier.height(20.dp))
                    MenuRow(
                        label = footerAction.first,
                        selected = false,
                        icon = null,
                        onClick = { onClose(); footerAction.second() },
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    "Pengaturan tampilan",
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
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Mode gelap",
                                style = MaterialTheme.typography.titleSmall,
                                color = cs.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (isDark) "Aktif · tema gelap" else "Nonaktif · tema terang (default)",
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
                Spacer(Modifier.height(24.dp))
                Text(
                    "Keluar",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onSignOut() }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "QURANOVA LMS · Material 3",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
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
            color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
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
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onAction() }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun DividerLine() {
    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
}
