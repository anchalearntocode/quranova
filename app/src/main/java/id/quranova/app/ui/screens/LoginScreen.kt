package id.quranova.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.quranova.app.R
import id.quranova.app.data.AuthRepository
import id.quranova.app.data.Profile
import id.quranova.app.data.friendlyMessage
import id.quranova.app.ui.theme.HeroChipBg
import id.quranova.app.ui.theme.HeroOnDarkPrimary
import id.quranova.app.ui.theme.HeroOnDarkSecondary
import id.quranova.app.ui.theme.LocalExtendedColors
import id.quranova.app.ui.theme.QBrush
import id.quranova.app.ui.theme.QTheme
import id.quranova.app.ui.theme.ThemePrefs
import kotlinx.coroutines.launch

private enum class AuthStage { ONBOARDING, SIGN_IN, SIGN_UP }

private data class OnboardingSlide(
    val eyebrow: String,
    val title: String,
    val body: String,
    val mainIcon: ImageVector,
    val badgeLabel: String,
)

private val ONBOARDING_SLIDES = listOf(
    OnboardingSlide(
        eyebrow = "QURANOVA LMS",
        title = "Mentoring Al-Qur'an lebih terstruktur",
        body = "Pantau jadwal bimbingan, presensi 16 pertemuan, dan perkembangan mentoring langsung dalam satu aplikasi.",
        mainIcon = Icons.Rounded.DateRange,
        badgeLabel = "16 Pertemuan",
    ),
    OnboardingSlide(
        eyebrow = "HAFALAN WAJIB",
        title = "Setoran 25 surah langsung ke Pementor",
        body = "Rekam video bacaan, terima catatan perbaikan tajwid, dan pantau syarat nilai A secara transparan.",
        mainIcon = Icons.Rounded.Star,
        badgeLabel = "25 Surah Wajib",
    ),
    OnboardingSlide(
        eyebrow = "EVALUASI & NILAI",
        title = "Tugas, kuis, dan nilai akhir terintegrasi",
        body = "Kerjakan tugas rangkuman, ikuti kuis latihan otomatis, hingga pengesahan nilai akhir oleh Dosen.",
        mainIcon = Icons.Rounded.CheckCircle,
        badgeLabel = "Live Supabase",
    ),
)

@Composable
fun LoginScreen(onSignedIn: (Profile) -> Unit) {
    val context = LocalContext.current
    var showOnboarding by rememberSaveable { mutableStateOf(!ThemePrefs.onboardingSeen) }
    var isRegister by rememberSaveable { mutableStateOf(false) }

    QTheme {
        AnimatedContent(
            targetState = showOnboarding,
            transitionSpec = {
                val animSpec = tween<androidx.compose.ui.unit.IntOffset>(340, easing = FastOutSlowInEasing)
                val fadeSpec = tween<Float>(260, easing = FastOutSlowInEasing)
                if (!targetState) {
                    // Onboarding -> Masuk/Daftar: geser ke kiri
                    (slideInHorizontally(animSpec) { it } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(animSpec) { -it / 3 } + fadeOut(fadeSpec))
                } else {
                    // Masuk/Daftar -> Onboarding (kembali): geser ke kanan
                    (slideInHorizontally(animSpec) { -it } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(animSpec) { it / 3 } + fadeOut(fadeSpec))
                }
            },
            label = "onboarding-auth-transition",
        ) { onboarding ->
            if (onboarding) {
                OnboardingGetStartedScreen(
                    onGetStarted = {
                        ThemePrefs.markOnboardingSeen(context)
                        isRegister = false
                        showOnboarding = false
                    },
                    onSignUp = {
                        ThemePrefs.markOnboardingSeen(context)
                        isRegister = true
                        showOnboarding = false
                    },
                )
            } else {
                AuthFormScreen(
                    isRegister = isRegister,
                    onBack = { showOnboarding = true },
                    onSwitchMode = { isRegister = !isRegister },
                    onSignedIn = onSignedIn,
                )
            }
        }
    }
}

@Composable
private fun AuthHeroCanvasBackground(modifier: Modifier = Modifier) {
    Box(modifier.background(QBrush.hero)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val thin = 1.3.dp.toPx()
            val hair = 0.9.dp.toPx()

            val wave1 = Path().apply {
                moveTo(w * 0.34f, -h * 0.03f)
                cubicTo(w * 0.52f, h * 0.22f, w * 0.78f, h * 0.12f, w * 1.08f, h * 0.34f)
            }
            drawPath(wave1, HeroOnDarkPrimary.copy(alpha = 0.11f), style = Stroke(thin, cap = StrokeCap.Round))

            val wave2 = Path().apply {
                moveTo(w * 0.46f, -h * 0.05f)
                cubicTo(w * 0.66f, h * 0.28f, w * 0.86f, h * 0.20f, w * 1.10f, h * 0.40f)
            }
            drawPath(wave2, HeroOnDarkPrimary.copy(alpha = 0.07f), style = Stroke(hair, cap = StrokeCap.Round))

            val arcLeft = Path().apply {
                moveTo(-w * 0.05f, h * 0.26f)
                cubicTo(w * 0.14f, h * 0.18f, w * 0.26f, h * 0.34f, w * 0.42f, h * 0.44f)
            }
            drawPath(arcLeft, HeroOnDarkPrimary.copy(alpha = 0.08f), style = Stroke(hair, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun LayeredSheetContainer(
    modifier: Modifier = Modifier,
    peekHeight: androidx.compose.ui.unit.Dp = 14.dp,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Lapisan kartu transparan tipis di belakang sheet utama (efek bertumpuk elegan ala mockup)
        Box(
            Modifier
                .fillMaxWidth(0.88f)
                .height(peekHeight)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(HeroOnDarkPrimary.copy(alpha = 0.20f)),
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true),
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            color = cs.surface,
        ) {
            content()
        }
    }
}

@Composable
private fun OnboardingGetStartedScreen(
    onGetStarted: () -> Unit,
    onSignUp: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_SLIDES.size })

    Box(Modifier.fillMaxSize()) {
        AuthHeroCanvasBackground(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Top Brand + Pager Dots di latar gradien Navy-Slate
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_quranova_white),
                    contentDescription = "Logo QURANOVA",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "QURANOVA",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    ),
                    color = HeroOnDarkPrimary,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(ONBOARDING_SLIDES.size) { idx ->
                        val selected = pagerState.currentPage == idx
                        Box(
                            Modifier
                                .width(if (selected) 24.dp else 7.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (selected) HeroOnDarkPrimary else HeroOnDarkPrimary.copy(alpha = 0.35f),
                                ),
                        )
                    }
                }
            }

            // Sheet putih melengkung dengan pager 3 slide + tombol Get Started
            LayeredSheetContainer(Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) { page ->
                        val slide = ONBOARDING_SLIDES[page]
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            // Ilustrasi visual kartu berlapis bertema QURANOVA (selaras Light & Dark Mode)
                            Box(
                                modifier = Modifier
                                    .size(210.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                // Lingkaran latar lembut
                                Box(
                                    Modifier
                                        .size(176.dp)
                                        .clip(CircleShape)
                                        .background(cs.primaryContainer.copy(alpha = 0.55f)),
                                )
                                // Kartu mini kiri & kanan (efek mengambang)
                                Box(
                                    Modifier
                                        .offset(x = (-54).dp, y = (-10).dp)
                                        .size(width = 68.dp, height = 88.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cs.surface)
                                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp))
                                        .padding(10.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(Modifier.size(18.dp).clip(CircleShape).background(ext.hafalanLulus.container))
                                        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(cs.surfaceVariant))
                                        Box(Modifier.fillMaxWidth(0.7f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(cs.surfaceVariant))
                                    }
                                }
                                Box(
                                    Modifier
                                        .offset(x = 54.dp, y = (-10).dp)
                                        .size(width = 68.dp, height = 88.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cs.surface)
                                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp))
                                        .padding(10.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(Modifier.size(18.dp).clip(CircleShape).background(ext.gradeAHighlight.container))
                                        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(cs.surfaceVariant))
                                        Box(Modifier.fillMaxWidth(0.6f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(cs.surfaceVariant))
                                    }
                                }
                                // Kartu utama tengah dengan logo QURANOVA
                                Surface(
                                    modifier = Modifier.size(width = 96.dp, height = 116.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = cs.surface,
                                    shadowElevation = 4.dp,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, cs.outlineVariant),
                                ) {
                                    Column(
                                        Modifier.fillMaxSize().padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.logo_quranova_mark),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(RoundedCornerShape(12.dp)),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Box(
                                            Modifier
                                                .fillMaxWidth(0.75f)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(cs.primaryContainer),
                                        )
                                    }
                                }
                                // Lencana ikon gradien mengambang di bawah kartu (seperti tombol bulat pada mockup)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .offset(y = (-14).dp)
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(QBrush.hero)
                                        .border(3.dp, cs.surface, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = slide.mainIcon,
                                        contentDescription = null,
                                        tint = HeroOnDarkPrimary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }

                            Spacer(Modifier.height(22.dp))
                            Text(
                                text = slide.eyebrow,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = cs.tertiary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = cs.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = slide.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    // Tombol utama Get Started
                    GradientAuthButton(
                        text = "Get Started",
                        onClick = onGetStarted,
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = onSignUp) {
                        Text(
                            text = "Mahasiswa baru? Daftar pakai NIM",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFormScreen(
    isRegister: Boolean,
    onBack: () -> Unit,
    onSwitchMode: () -> Unit,
    onSignedIn: (Profile) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalExtendedColors.current
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val heroAnimSpec = tween<androidx.compose.ui.unit.Dp>(durationMillis = 260, easing = FastOutSlowInEasing)
    val heroTopPad by animateDpAsState(if (imeVisible) 2.dp else 44.dp, heroAnimSpec, label = "hero-top")
    val heroBottomPad by animateDpAsState(if (imeVisible) 10.dp else 56.dp, heroAnimSpec, label = "hero-bottom")
    val logoSize by animateDpAsState(if (imeVisible) 44.dp else 112.dp, heroAnimSpec, label = "logo-size")
    val logoGap by animateDpAsState(if (imeVisible) 4.dp else 12.dp, heroAnimSpec, label = "logo-gap")
    val peekHeight by animateDpAsState(if (imeVisible) 8.dp else 14.dp, heroAnimSpec, label = "peek-height")
    val sheetVertPad by animateDpAsState(if (imeVisible) 18.dp else 28.dp, heroAnimSpec, label = "sheet-vpad")

    var nim by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // Registrasi mahasiswa hanya perlu NIM + nama + kata sandi. Email login dibuat
    // otomatis dari NIM agar mahasiswa tidak perlu mengarang alamat email.
    var manualEmail by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val autoEmail = if (nim.isNotBlank()) "${nim.trim()}@student.quranova.app" else ""
    val effectiveEmail = if (isRegister && !manualEmail) autoEmail else email.trim()
    // Mahasiswa cukup mengetik NIM saat masuk; email login dibuat otomatis.
    val isNimInput = !isRegister && !effectiveEmail.contains('@') && effectiveEmail.all { it.isDigit() }
    val loginEmail = if (isNimInput) "${effectiveEmail.trim()}@student.quranova.app" else effectiveEmail

    fun submit() {
        error = null
        val cleanEmail = effectiveEmail.trim()
        if (cleanEmail.isBlank() || password.isBlank()) {
            error = if (isRegister && !manualEmail) {
                "NIM dan kata sandi wajib diisi."
            } else {
                "Email dan kata sandi wajib diisi."
            }
            return
        }
        if (isRegister) {
            if (nim.isBlank() || name.isBlank()) {
                error = "NIM dan nama lengkap wajib diisi."
                return
            }
            if (manualEmail && (!cleanEmail.contains('@') || !cleanEmail.substringAfter('@').contains('.'))) {
                error = "Format email tidak valid. Contoh: nama@pnup.ac.id"
                return
            }
            if (password.length < 6) {
                error = "Kata sandi minimal 6 karakter."
                return
            }
        } else {
            if (!isNimInput && (!cleanEmail.contains('@') || !cleanEmail.substringAfter('@').contains('.'))) {
                error = "Masukkan NIM atau email yang valid. Contoh: 48124101 atau nama@pnup.ac.id"
                return
            }
        }
        busy = true
        scope.launch {
            val result = if (isRegister) {
                AuthRepository.signUpStudent(nim, name, cleanEmail, password)
            } else {
                AuthRepository.signIn(loginEmail, password)
            }
            busy = false
            result.onSuccess(onSignedIn).onFailure {
                error = it.friendlyMessage(
                    if (isRegister) "Pendaftaran gagal. Silakan periksa data Anda."
                    else "Email atau kata sandi salah. Silakan coba lagi.",
                )
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        AuthHeroCanvasBackground(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
        ) {
            // Top bar di atas gradien Navy-Slate: "<" di kiri + "Belum punya akun? [Daftar]" di kanan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Kembali",
                        tint = HeroOnDarkPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (isRegister) "Sudah punya akun?" else "Belum punya akun?",
                    style = MaterialTheme.typography.bodySmall,
                    color = HeroOnDarkSecondary.copy(alpha = 0.78f),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isRegister) "Masuk" else "Daftar",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                    ),
                    color = HeroOnDarkPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            error = null
                            onSwitchMode()
                        }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                )
            }

            // Brand logo transparan putih/abu tipis di tengah + teks QURANOVA di bawahnya (menciut halus saat keyboard naik)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = heroTopPad, bottom = heroBottomPad),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_quranova_white),
                    contentDescription = "Logo QURANOVA",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(logoSize),
                )
                Spacer(Modifier.height(logoGap))
                Text(
                    text = "QURANOVA",
                    style = (if (imeVisible) MaterialTheme.typography.titleSmall else MaterialTheme.typography.headlineSmall).copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (imeVisible) 2.sp else 2.6.sp,
                    ),
                    color = HeroOnDarkPrimary,
                )
            }

            // Sheet putih melengkung berisi form Login / Daftar dengan transisi geser kiri-kanan yang mulus
            LayeredSheetContainer(
                modifier = Modifier.weight(1f),
                peekHeight = peekHeight,
            ) {
                AnimatedContent(
                    targetState = isRegister,
                    transitionSpec = {
                        val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(320, easing = FastOutSlowInEasing)
                        val fadeInSpec = tween<Float>(260, delayMillis = 40, easing = FastOutSlowInEasing)
                        val fadeOutSpec = tween<Float>(200, easing = FastOutSlowInEasing)
                        if (targetState) {
                            // Masuk -> Daftar: geser ke kiri (Daftar masuk dari kanan, Masuk keluar ke kiri)
                            (slideInHorizontally(slideSpec) { it } + fadeIn(fadeInSpec)) togetherWith
                                (slideOutHorizontally(slideSpec) { -it } + fadeOut(fadeOutSpec))
                        } else {
                            // Daftar -> Masuk: geser ke kanan (Masuk masuk dari kiri, Daftar keluar ke kanan)
                            (slideInHorizontally(slideSpec) { -it } + fadeIn(fadeInSpec)) togetherWith
                                (slideOutHorizontally(slideSpec) { it } + fadeOut(fadeOutSpec))
                        }
                    },
                    label = "login-register-slide",
                ) { registerMode ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = sheetVertPad),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (registerMode) "Daftar Akun Mahasiswa" else "Selamat Datang",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (registerMode) {
                                "Masukkan NIM yang telah di-whitelist Dosen"
                            } else {
                                "Masukkan NIM/email dan kata sandi akun Anda"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(24.dp))

                        if (registerMode) {
                            AuthField(
                                label = "NIM",
                                value = nim,
                                onChange = { nim = it },
                                placeholder = "Contoh: 47124001",
                                keyboard = KeyboardType.Number,
                                leadingIcon = Icons.Rounded.Person,
                            )
                            Spacer(Modifier.height(14.dp))
                            AuthField(
                                label = "Nama lengkap",
                                value = name,
                                onChange = { name = it },
                                placeholder = "Sesuai data akademik",
                                leadingIcon = Icons.Rounded.Person,
                            )
                            Spacer(Modifier.height(14.dp))
                        }

                        if (registerMode && !manualEmail) {
                            // Email dibuat otomatis dari NIM; tampilkan pratinjau sebagai info.
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cs.surfaceVariant.copy(alpha = 0.6f))
                                    .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Column {
                                    Text(
                                        "Email login dibuat otomatis",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        autoEmail.ifBlank { "Isi NIM untuk melihat email" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (autoEmail.isBlank()) cs.onSurfaceVariant else cs.onSurface,
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                                TextButton(
                                    onClick = { manualEmail = true; email = "" },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pakai email sendiri", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        } else {
                            AuthField(
                                label = if (registerMode) "Email" else "NIM atau email",
                                value = email,
                                onChange = { email = it.trim() },
                                placeholder = if (registerMode) "nama@pnup.ac.id" else "48124101 atau nama@pnup.ac.id",
                                keyboard = if (registerMode) KeyboardType.Email else KeyboardType.Text,
                                leadingIcon = if (registerMode) Icons.Rounded.Email else Icons.Rounded.Person,
                            )
                            if (registerMode) {
                                Spacer(Modifier.height(4.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                                    TextButton(
                                        onClick = { manualEmail = false; email = "" },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                    ) {
                                        Text("Kembali ke email otomatis dari NIM", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }

                        AuthField(
                            label = "Kata sandi",
                            value = password,
                            onChange = { password = it },
                            placeholder = "Minimal 6 karakter",
                            keyboard = KeyboardType.Password,
                            leadingIcon = Icons.Rounded.Lock,
                            password = true,
                            passwordVisible = passwordVisible,
                            onTogglePassword = { passwordVisible = !passwordVisible },
                        )

                        if (registerMode && password.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            PasswordStrengthRow(password)
                        }

                        if (error != null) {
                            Spacer(Modifier.height(14.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(ext.statusRejected.container)
                                    .border(1.dp, ext.statusRejected.onContainer.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = error!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.statusRejected.onContainer,
                                )
                            }
                        }

                        Spacer(Modifier.height(24.dp))
                        GradientAuthButton(
                            text = when {
                                busy -> "Memproses..."
                                registerMode -> "Daftar Sekarang"
                                else -> "Masuk"
                            },
                            enabled = !busy,
                            onClick = { if (!busy) submit() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GradientAuthButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(QBrush.hero)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (enabled) HeroOnDarkPrimary else HeroOnDarkPrimary.copy(alpha = 0.6f),
            maxLines = 1,
        )
    }
}

@Composable
private fun PasswordStrengthRow(password: String) {
    val ext = LocalExtendedColors.current
    val cs = MaterialTheme.colorScheme
    val level = when {
        password.length >= 8 && password.any { it.isDigit() } && password.any { it.isUpperCase() } -> 3
        password.length >= 6 -> 2
        else -> 1
    }
    val (label, color) = when (level) {
        3 -> "Kuat" to ext.statusVerified.onContainer
        2 -> "Cukup" to ext.statusPending.onContainer
        else -> "Lemah" to ext.statusRejected.onContainer
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(3) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (i < level) color else cs.surfaceVariant),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
        )
    }
}

@Composable
private fun AuthField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    keyboard: KeyboardType = KeyboardType.Text,
    leadingIcon: ImageVector? = null,
    password: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = cs.onSurfaceVariant.copy(alpha = 0.7f)) },
        leadingIcon = leadingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        trailingIcon = if (password && onTogglePassword != null) {
            {
                TextButton(onClick = onTogglePassword) {
                    Text(
                        text = if (passwordVisible) "Tutup" else "Lihat",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary,
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        visualTransformation = if (password && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = cs.surface,
            unfocusedContainerColor = cs.surface,
            focusedBorderColor = cs.primary,
            unfocusedBorderColor = cs.outlineVariant,
            focusedLabelColor = cs.primary,
            unfocusedLabelColor = cs.onSurfaceVariant,
            cursorColor = cs.primary,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    QTheme {
        LoginScreen(onSignedIn = {})
    }
}
