@file:OptIn(kotlin.time.ExperimentalTime::class)

package id.quranova.app.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import id.quranova.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import kotlinx.serialization.json.Json

/**
 * Penyimpanan terenkripsi (Android Keystore). Token sesi dan profil tidak lagi
 * ditulis sebagai teks biasa; jika Keystore tidak tersedia, dipakai SharedPreferences
 * biasa sebagai cadangan agar aplikasi tetap berjalan.
 */
internal object SecurePrefs {
    private const val PLAIN_NAME = "quranova_auth_cache"
    private const val SECURE_NAME = "quranova_auth_cache_secure"
    private val MIGRATED_KEYS = listOf(
        "supabase_user_session",
        "supabase_access_token",
        "supabase_refresh_token",
        "supabase_expires_in",
        "supabase_token_type",
        "cached_profile",
    )

    @Volatile
    private var cached: SharedPreferences? = null

    fun get(context: Context): SharedPreferences {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val ctx = context.applicationContext
            val prefs = runCatching {
                val masterKey = MasterKey.Builder(ctx)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    ctx,
                    SECURE_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                )
            }.onFailure { e ->
                Log.e("QAuth", "Keystore tidak tersedia, memakai SharedPreferences biasa: ${e.message}")
            }.getOrElse { ctx.getSharedPreferences(PLAIN_NAME, Context.MODE_PRIVATE) }
            migratePlaintext(ctx, prefs)
            cached = prefs
            return prefs
        }
    }

    /** Pindahkan nilai lama dari file teks biasa lalu bersihkan agar tidak tertinggal. */
    private fun migratePlaintext(ctx: Context, target: SharedPreferences) {
        if (target === ctx.getSharedPreferences(PLAIN_NAME, Context.MODE_PRIVATE)) return
        val old = ctx.getSharedPreferences(PLAIN_NAME, Context.MODE_PRIVATE)
        val editor = target.edit()
        var moved = false
        for (key in MIGRATED_KEYS) {
            if (target.contains(key)) continue
            val value = old.all[key]
            when (value) {
                is String -> { editor.putString(key, value); moved = true }
                is Long -> { editor.putLong(key, value); moved = true }
            }
        }
        if (moved) editor.commit()
        old.edit().clear().commit()
    }
}

private class SharedPrefsSessionManager(context: Context) : SessionManager {
    private val prefs = SecurePrefs.get(context)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun saveSession(session: UserSession) {
        val editor = prefs.edit()
        runCatching {
            editor.putString(KEY_SESSION, json.encodeToString(UserSession.serializer(), session))
        }.onFailure { e ->
            Log.e("QAuth", "Gagal serialisasi UserSession penuh: ${e.message}")
        }
        editor.putString(KEY_ACCESS_TOKEN, session.accessToken)
        editor.putString(KEY_REFRESH_TOKEN, session.refreshToken)
        editor.putLong(KEY_EXPIRES_IN, session.expiresIn)
        editor.putString(KEY_TOKEN_TYPE, session.tokenType)
        editor.commit()
    }

    override suspend fun loadSession(): UserSession? {
        val raw = prefs.getString(KEY_SESSION, null)
        if (!raw.isNullOrBlank()) {
            val decoded = runCatching {
                json.decodeFromString(UserSession.serializer(), raw)
            }.onFailure { e ->
                Log.e("QAuth", "Gagal baca UserSession JSON: ${e.message}")
            }.getOrNull()
            if (decoded != null) return decoded
        }
        val at = prefs.getString(KEY_ACCESS_TOKEN, null)
        val rt = prefs.getString(KEY_REFRESH_TOKEN, null)
        if (!at.isNullOrBlank() && !rt.isNullOrBlank()) {
            return UserSession(
                accessToken = at,
                refreshToken = rt,
                expiresIn = prefs.getLong(KEY_EXPIRES_IN, 3600L),
                tokenType = prefs.getString(KEY_TOKEN_TYPE, "bearer") ?: "bearer",
                user = null,
            )
        }
        return null
    }

    override suspend fun deleteSession() {
        prefs.edit()
            .remove(KEY_SESSION)
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_IN)
            .remove(KEY_TOKEN_TYPE)
            .commit()
    }

    companion object {
        private const val KEY_SESSION = "supabase_user_session"
        const val KEY_ACCESS_TOKEN = "supabase_access_token"
        const val KEY_REFRESH_TOKEN = "supabase_refresh_token"
        private const val KEY_EXPIRES_IN = "supabase_expires_in"
        private const val KEY_TOKEN_TYPE = "supabase_token_type"
    }
}

object Cloud {
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun savedRefreshToken(): String? = appContext?.let { ctx ->
        SecurePrefs.get(ctx).getString(SharedPrefsSessionManager.KEY_REFRESH_TOKEN, null)
    }

    val configured: Boolean
        get() = BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY,
        ) {
            install(Auth) {
                appContext?.let { ctx ->
                    sessionManager = SharedPrefsSessionManager(ctx)
                }
                alwaysAutoRefresh = true
                autoLoadFromStorage = true
            }
            install(Postgrest)
            install(Storage)
        }
    }
}
