package id.quranova.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// -----------------------------------------------------------------------------
// Core Palette Tokens (DESIGN.md Section 3A — Academic Modern Islamic LMS)
// -----------------------------------------------------------------------------

// Light Mode Core
val NavyPrimary = Color(0xFF0E2A47)
val PureWhite = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFE3ECF2)
val NavyInk = Color(0xFF081A2E)

val SlateSecondary = Color(0xFF1F4E6B)
val SecondaryContainerLight = Color(0xFFDCE8EF)

val EmeraldTertiary = Color(0xFF0A7348)
val TertiaryContainerLight = Color(0xFFDCFCE7)
val OnTertiaryContainerLight = Color(0xFF14532D)

val CoolOffWhite = Color(0xFFF2F5F7)
val SurfaceVariantLight = Color(0xFFE7EEF2)
val SlateMuted = Color(0xFF4A6579)

// Border/outline yang lolos WCAG 1.4.11 (>= 3:1) di atas surface putih.
val OutlineLight = Color(0xFF5D788D)
val OutlineVariantLight = Color(0xFF6E8CA3)

// Aksen dingin terang; tetap dipakai sebagai primary dark mode, onSurfaceVariant
// dark mode, dan stop gradien agar kontras teks di latar navy tetap tinggi.
val OutlineSoft = Color(0xFF9FB8C9)

val ErrorRed = Color(0xFFDC2626)
val ErrorContainerLight = Color(0xFFFEE2E2)
val OnErrorContainerLight = Color(0xFF991B1B)

// Warna status presensi (terang, terbedakan jelas).
val HadirGreen = Color(0xFF22C55E)
val IzinGrey = Color(0xFF475569)
val SakitYellow = Color(0xFFFACC15)
val AlpaRed = Color(0xFFEF4444)

// Dark Mode Core
val DarkSurfaceVariant = Color(0xFF163858)
val DarkSecondary = Color(0xFF6BA3C7)
val DarkEmeraldTertiary = Color(0xFF34D399)
val DarkOutline = Color(0xFF5C8AAB)
val DarkOutlineVariant = Color(0xFF4E7A99)
val DarkError = Color(0xFFF87171)
val DarkOnError = Color(0xFF450A0A)

// Hero Card Always-On-Dark Foreground Tokens (agar kontras tetap tinggi di Light & Dark Mode)
val HeroOnDarkPrimary = Color(0xFFFFFFFF)
val HeroOnDarkSecondary = Color(0xFFCDE0EE)
val HeroChipBg = Color(0x2EFFFFFF)
val HeroTrackBg = Color(0x3DFFFFFF)

// -----------------------------------------------------------------------------
// Domain Semantic Tokens (DESIGN.md Section 3B — LocalExtendedColors)
// -----------------------------------------------------------------------------

@Immutable
data class SemanticColorPair(
    val container: Color,
    val onContainer: Color,
)

@Immutable
data class ExtendedColors(
    // Verifikasi NIM
    val statusVerified: SemanticColorPair,
    val statusPending: SemanticColorPair,
    val statusRejected: SemanticColorPair,
    // Status Hafalan 25 Surah Wajib
    val hafalanLulus: SemanticColorPair,
    val hafalanReview: SemanticColorPair,
    val hafalanRevisi: SemanticColorPair,
    val hafalanBelum: SemanticColorPair,
    // War Booking Slot Pementor
    val slotAvailable: SemanticColorPair,
    val slotBooked: SemanticColorPair,
    val slotFull: SemanticColorPair,
    val slotUrgent: SemanticColorPair,
    // Kelompok Gender
    val groupIkhwan: SemanticColorPair,
    val groupAkhwat: SemanticColorPair,
    // Presensi & Media
    val presensiHadir: SemanticColorPair,
    val presensiIzin: SemanticColorPair,
    val presensiAlpa: SemanticColorPair,
    val progressFill: SemanticColorPair,
    val videoBadge: SemanticColorPair,
    // Milestone Nilai A (>= 20 surah lulus)
    val gradeAHighlight: SemanticColorPair,
)

val LightExtendedColors = ExtendedColors(
    statusVerified = SemanticColorPair(container = Color(0xFFDCFCE7), onContainer = Color(0xFF166534)),
    statusPending = SemanticColorPair(container = Color(0xFFFEF3C7), onContainer = Color(0xFF92400E)),
    statusRejected = SemanticColorPair(container = Color(0xFFFEE2E2), onContainer = Color(0xFF991B1B)),
    hafalanLulus = SemanticColorPair(container = Color(0xFFDCFCE7), onContainer = Color(0xFF166534)),
    hafalanReview = SemanticColorPair(container = Color(0xFFFEF3C7), onContainer = Color(0xFF92400E)),
    hafalanRevisi = SemanticColorPair(container = Color(0xFFFEE2E2), onContainer = Color(0xFF991B1B)),
    hafalanBelum = SemanticColorPair(container = Color(0xFFE7EEF2), onContainer = Color(0xFF4A6579)),
    slotAvailable = SemanticColorPair(container = Color(0xFFECFDF5), onContainer = Color(0xFF065F46)),
    slotBooked = SemanticColorPair(container = Color(0xFFE3ECF2), onContainer = Color(0xFF0E2A47)),
    slotFull = SemanticColorPair(container = Color(0xFFE7EEF2), onContainer = Color(0xFF4A6579)),
    slotUrgent = SemanticColorPair(container = Color(0xFFFFEDD5), onContainer = Color(0xFF9A3412)),
    groupIkhwan = SemanticColorPair(container = Color(0xFFDCE8EF), onContainer = Color(0xFF1F4E6B)),
    groupAkhwat = SemanticColorPair(container = Color(0xFFFCE7F3), onContainer = Color(0xFF9D174D)),
    presensiHadir = SemanticColorPair(container = Color(0xFFDCFCE7), onContainer = Color(0xFF166534)),
    presensiIzin = SemanticColorPair(container = Color(0xFFFEF3C7), onContainer = Color(0xFF92400E)),
    presensiAlpa = SemanticColorPair(container = Color(0xFFFEE2E2), onContainer = Color(0xFF991B1B)),
    progressFill = SemanticColorPair(container = Color(0xFF1F4E6B), onContainer = Color(0xFFFFFFFF)),
    videoBadge = SemanticColorPair(container = Color(0xFFEDE9FE), onContainer = Color(0xFF5B21B6)),
    gradeAHighlight = SemanticColorPair(container = Color(0xFFFEF9C3), onContainer = Color(0xFF854D0E)),
)

val DarkExtendedColors = ExtendedColors(
    statusVerified = SemanticColorPair(container = Color(0xFF14532D), onContainer = Color(0xFFBBF7D0)),
    statusPending = SemanticColorPair(container = Color(0xFF78350F), onContainer = Color(0xFFFDE68A)),
    statusRejected = SemanticColorPair(container = Color(0xFF7F1D1D), onContainer = Color(0xFFFECACA)),
    hafalanLulus = SemanticColorPair(container = Color(0xFF14532D), onContainer = Color(0xFFBBF7D0)),
    hafalanReview = SemanticColorPair(container = Color(0xFF78350F), onContainer = Color(0xFFFDE68A)),
    hafalanRevisi = SemanticColorPair(container = Color(0xFF7F1D1D), onContainer = Color(0xFFFECACA)),
    hafalanBelum = SemanticColorPair(container = Color(0xFF163858), onContainer = Color(0xFF9FB8C9)),
    slotAvailable = SemanticColorPair(container = Color(0xFF064E3B), onContainer = Color(0xFFA7F3D0)),
    slotBooked = SemanticColorPair(container = Color(0xFF1F4E6B), onContainer = Color(0xFFE3ECF2)),
    slotFull = SemanticColorPair(container = Color(0xFF163858), onContainer = Color(0xFF9FB8C9)),
    slotUrgent = SemanticColorPair(container = Color(0xFF7C2D12), onContainer = Color(0xFFFED7AA)),
    groupIkhwan = SemanticColorPair(container = Color(0xFF1E3A5F), onContainer = Color(0xFFBFDBFE)),
    groupAkhwat = SemanticColorPair(container = Color(0xFF831843), onContainer = Color(0xFFFBCFE8)),
    presensiHadir = SemanticColorPair(container = Color(0xFF14532D), onContainer = Color(0xFFBBF7D0)),
    presensiIzin = SemanticColorPair(container = Color(0xFF78350F), onContainer = Color(0xFFFDE68A)),
    presensiAlpa = SemanticColorPair(container = Color(0xFF7F1D1D), onContainer = Color(0xFFFECACA)),
    progressFill = SemanticColorPair(container = Color(0xFF9FB8C9), onContainer = Color(0xFF081A2E)),
    videoBadge = SemanticColorPair(container = Color(0xFF4C1D95), onContainer = Color(0xFFDDD6FE)),
    gradeAHighlight = SemanticColorPair(container = Color(0xFF713F12), onContainer = Color(0xFFFEF08A)),
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

// -----------------------------------------------------------------------------
// Legacy Compatibility Bridge (Remapped to DESIGN.md Navy & Slate Palette)
// Pertahankan agar layar yang belum dimigrasi di Fase 2/3 tetap kompilasi
// dan langsung menggunakan palet warna baru.
// -----------------------------------------------------------------------------

object Q {
    val ground = CoolOffWhite
    val surface = PureWhite
    val raised = SurfaceVariantLight
    val border = OutlineVariantLight
    val rule = PrimaryContainerLight
    val control = OutlineLight
    val text = NavyInk
    val muted = SlateMuted
    val faint = Color(0xFF5D788D)
    val ink = NavyPrimary

    val data = SlateSecondary
    val soft = OutlineSoft

    val positive = LightExtendedColors.statusVerified.onContainer
    val negative = ErrorRed
    val warning = LightExtendedColors.statusPending.onContainer

    val posBg = LightExtendedColors.statusVerified.container
    val posInk = LightExtendedColors.statusVerified.onContainer
    val negBg = LightExtendedColors.statusRejected.container
    val negInk = LightExtendedColors.statusRejected.onContainer
    val warnBg = LightExtendedColors.statusPending.container
    val warnInk = LightExtendedColors.statusPending.onContainer
    val neutralBg = SurfaceVariantLight
    val neutralInk = SlateMuted
    val dataBg = PrimaryContainerLight
    val dataInk = NavyPrimary

    val white = PureWhite
    val heroChip = Color(0x24FFFFFF)
    val heroTrack = Color(0x38FFFFFF)

    val heroEnd = SlateSecondary
    val buttonEnd = NavyInk
}

object QBrush {
    val hero = Brush.linearGradient(listOf(NavyPrimary, SlateSecondary))
    val button = Brush.verticalGradient(listOf(NavyPrimary, NavyInk))
    val bar = Brush.horizontalGradient(listOf(OutlineSoft, SlateSecondary, NavyPrimary))
    val heroBar = Brush.horizontalGradient(listOf(PrimaryContainerLight, OutlineSoft))
    val cover = Brush.linearGradient(listOf(NavyPrimary, SlateSecondary))
}
