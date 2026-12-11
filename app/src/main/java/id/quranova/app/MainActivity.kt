package id.quranova.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import id.quranova.app.data.AuthRepository
import id.quranova.app.data.Cloud
import id.quranova.app.data.Live
import id.quranova.app.data.Profile
import id.quranova.app.data.Sync
import id.quranova.app.ui.QuranovaApp
import id.quranova.app.ui.screens.LoginScreen
import id.quranova.app.ui.screens.SplashScreen
import id.quranova.app.ui.theme.QTheme
import id.quranova.app.ui.theme.ThemePrefs
import kotlinx.coroutines.launch

private enum class RootStage { SPLASH, APP, AUTH }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemePrefs.init(applicationContext)
        Cloud.init(applicationContext)
        AuthRepository.init(applicationContext)

        setContent {
            val isDark = ThemePrefs.darkMode
            var profile by remember { mutableStateOf<Profile?>(AuthRepository.loadCachedProfile()) }
            var sessionChecked by remember { mutableStateOf(false) }
            var splashDone by remember { mutableStateOf(false) }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                )
            }

            // Pulihkan sesi tersimpan secara paralel selama splash animasi berjalan.
            LaunchedEffect(Unit) {
                val restored = AuthRepository.profileOrNull()
                profile = restored
                sessionChecked = true
            }

            LaunchedEffect(profile?.id) {
                profile?.let { Sync.refresh(it) }
            }

            // Sinkron ulang saat aplikasi kembali ke depan, agar perubahan dari
            // perangkat lain (multi-HP) langsung terlihat tanpa tarik manual.
            val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
            val resumeScope = androidx.compose.runtime.rememberCoroutineScope()
            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                        val p = Live.profile
                        if (p != null && !Live.syncing) {
                            resumeScope.launch { Sync.refresh(p) }
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val stage = when {
                !splashDone || !sessionChecked -> RootStage.SPLASH
                profile != null -> RootStage.APP
                else -> RootStage.AUTH
            }

            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    fadeIn(tween(420, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(300, easing = FastOutSlowInEasing))
                },
                label = "root-splash-transition",
            ) { current ->
                when (current) {
                    RootStage.SPLASH -> QTheme {
                        SplashScreen(onFinished = { splashDone = true })
                    }
                    RootStage.APP -> {
                        val signedIn = profile
                        if (signedIn != null) {
                            QuranovaApp(
                                startRole = signedIn.role.name,
                                onSignedOut = { profile = null },
                            )
                            val newRole = Live.roleChange
                            if (newRole != null) {
                                QTheme {
                                    AlertDialog(
                                        onDismissRequest = {},
                                        title = { Text("Kamu sekarang ${newRole.label}") },
                                        text = {
                                            Text(
                                                "Dosen menetapkan kamu sebagai ${newRole.label}. " +
                                                    "Masuk ulang agar tab dan fitur barunya muncul.",
                                            )
                                        },
                                        confirmButton = {
                                            TextButton(onClick = {
                                                Live.roleChange = null
                                                resumeScope.launch {
                                                    AuthRepository.signOut()
                                                    Live.reset()
                                                    profile = null
                                                }
                                            }) { Text("Masuk ulang") }
                                        },
                                    )
                                }
                            }
                        }
                    }
                    RootStage.AUTH -> LoginScreen(
                        onSignedIn = {
                            ThemePrefs.markOnboardingSeen(applicationContext)
                            profile = it
                        },
                    )
                }
            }
        }
    }
}
