package id.quranova.app.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = PureWhite,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = NavyInk,
    secondary = SlateSecondary,
    onSecondary = PureWhite,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = NavyPrimary,
    tertiary = EmeraldTertiary,
    onTertiary = PureWhite,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    background = CoolOffWhite,
    onBackground = NavyInk,
    surface = PureWhite,
    onSurface = NavyInk,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = SlateMuted,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    scrim = Color(0x66081A2E),
)

val DarkColorScheme = darkColorScheme(
    primary = OutlineSoft,
    onPrimary = NavyInk,
    primaryContainer = SlateSecondary,
    onPrimaryContainer = CoolOffWhite,
    secondary = DarkSecondary,
    onSecondary = NavyInk,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = CoolOffWhite,
    tertiary = DarkEmeraldTertiary,
    onTertiary = NavyInk,
    tertiaryContainer = OnTertiaryContainerLight,
    onTertiaryContainer = TertiaryContainerLight,
    background = NavyInk,
    onBackground = CoolOffWhite,
    surface = NavyPrimary,
    onSurface = CoolOffWhite,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = OutlineSoft,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    scrim = Color(0x88000000),
)

/**
 * Pengaturan tema aplikasi (default: Light Mode).
 * Pilihan pengguna disimpan di SharedPreferences agar bertahan saat aplikasi dibuka ulang.
 */
object ThemePrefs {
    private const val PREFS_NAME = "quranova_ui_prefs"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_ONBOARDING_SEEN = "onboarding_seen"

    var darkMode by mutableStateOf(false)
        private set

    var onboardingSeen by mutableStateOf(false)
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        darkMode = prefs.getBoolean(KEY_DARK_MODE, false)
        onboardingSeen = prefs.getBoolean(KEY_ONBOARDING_SEEN, false)
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        darkMode = enabled
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_MODE, enabled)
            .apply()
    }

    fun markOnboardingSeen(context: Context) {
        onboardingSeen = true
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ONBOARDING_SEEN, true)
            .apply()
    }
}

@Composable
fun QTheme(
    darkTheme: Boolean = ThemePrefs.darkMode,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QTypography,
            shapes = QShapes,
            content = content,
        )
    }
}

object QuranovaTheme {
    val extendedColors: ExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}
