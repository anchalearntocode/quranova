package id.quranova.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import id.quranova.app.R
import id.quranova.app.ui.theme.HeroOnDarkPrimary
import id.quranova.app.ui.theme.QBrush
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Splash screen minimalis beranimasi:
 * - Latar gradien biru Navy–Slate (QBrush.hero)
 * - Sentuhan garis putih abstrak tipis yang menggambar halus
 * - Logo QURANOVA transparan putih+abu di tengah dengan animasi masuk & riak cincin halus
 */
@Composable
fun SplashScreen(onFinished: () -> Unit = {}) {
    val lineProgress = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.80f) }
    val logoOffsetY = remember { Animatable(24f) }
    val ringProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Garis putih abstrak mulai melukis halus di latar belakang
        launch {
            lineProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            )
        }
        // Logo putih+abu muncul halus (fade + scale + naik ringan)
        launch {
            delay(100)
            launch {
                logoAlpha.animateTo(1f, tween(durationMillis = 650, easing = LinearOutSlowInEasing))
            }
            launch {
                logoScale.animateTo(1f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
            }
            launch {
                logoOffsetY.animateTo(0f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
            }
        }
        // Riak cincin garis putih halus di sekitar logo
        launch {
            delay(360)
            ringProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 900, easing = LinearOutSlowInEasing),
            )
        }
        delay(1500)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QBrush.hero),
        contentAlignment = Alignment.Center,
    ) {
        // Sentuhan garis putih abstrak tipis yang menggambar halus (selaras Login Page & Curved Header)
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val thin = 1.35.dp.toPx()
            val hair = 0.95.dp.toPx()
            val progress = lineProgress.value

            fun drawPartial(fullPath: Path, alpha: Float, strokeWidth: Float) {
                if (progress <= 0f) return
                val measure = PathMeasure().apply { setPath(fullPath, false) }
                val segment = Path()
                measure.getSegment(0f, measure.length * progress, segment, true)
                drawPath(
                    path = segment,
                    color = HeroOnDarkPrimary.copy(alpha = alpha),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }

            // Gelombang kanan atas menyapu lembut
            val topWave1 = Path().apply {
                moveTo(w * 0.24f, -h * 0.02f)
                cubicTo(w * 0.46f, h * 0.20f, w * 0.74f, h * 0.10f, w * 1.06f, h * 0.30f)
            }
            drawPartial(topWave1, alpha = 0.13f, strokeWidth = thin)

            val topWave2 = Path().apply {
                moveTo(w * 0.38f, -h * 0.04f)
                cubicTo(w * 0.60f, h * 0.25f, w * 0.84f, h * 0.17f, w * 1.08f, h * 0.36f)
            }
            drawPartial(topWave2, alpha = 0.08f, strokeWidth = hair)

            // Gelombang bawah kiri menyapu lembut ke kanan bawah
            val bottomWave1 = Path().apply {
                moveTo(-w * 0.06f, h * 0.72f)
                cubicTo(w * 0.22f, h * 0.64f, w * 0.48f, h * 0.84f, w * 0.82f, h * 1.04f)
            }
            drawPartial(bottomWave1, alpha = 0.12f, strokeWidth = thin)

            val bottomWave2 = Path().apply {
                moveTo(-w * 0.08f, h * 0.79f)
                cubicTo(w * 0.18f, h * 0.73f, w * 0.42f, h * 0.90f, w * 0.68f, h * 1.05f)
            }
            drawPartial(bottomWave2, alpha = 0.07f, strokeWidth = hair)

            // Cincin riak garis putih ultra-halus di belakang logo
            val r = ringProgress.value
            if (r > 0f && r < 1f) {
                val baseRadius = 72.dp.toPx()
                val maxExpand = 64.dp.toPx()
                val currentRadius = baseRadius + maxExpand * r
                val ringAlpha = (1f - r) * 0.22f
                drawCircle(
                    color = HeroOnDarkPrimary.copy(alpha = ringAlpha),
                    radius = currentRadius,
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }
        }

        // Logo QURANOVA transparan putih + abu-abu tipis di tengah
        Image(
            painter = painterResource(id = R.drawable.logo_quranova_white),
            contentDescription = "Logo QURANOVA",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(148.dp)
                .graphicsLayer {
                    alpha = logoAlpha.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    translationY = logoOffsetY.value
                },
        )
    }
}
