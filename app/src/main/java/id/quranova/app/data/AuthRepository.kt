package id.quranova.app.data

import android.content.Context
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private data class UserRow(
    val id: Long,
    @SerialName("full_name") val fullName: String,
    @SerialName("nim_nip") val nimNip: String? = null,
    val email: String,
    @SerialName("phone_number") val phone: String? = null,
    val role: String,
    val gender: String? = null,
)

@Serializable
private data class CachedProfile(
    val id: Long,
    val name: String,
    val email: String,
    val nim: String? = null,
    val phone: String? = null,
    val role: String,
    val gender: String? = null,
)

data class Profile(
    val id: Long,
    val name: String,
    val email: String,
    val nim: String?,
    val phone: String?,
    val role: Role,
    val gender: Gender?,
)

object AuthRepository {
    private const val PREFS_NAME = "quranova_auth_cache"
    private const val KEY_PROFILE = "cached_profile"

    private var appContext: Context? = null
    private val json = Json { ignoreUnknownKeys = true }

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private fun saveCachedProfile(p: Profile) {
        val ctx = appContext ?: return
        runCatching {
            val dto = CachedProfile(
                id = p.id,
                name = p.name,
                email = p.email,
                nim = p.nim,
                phone = p.phone,
                role = p.role.name,
                gender = p.gender?.name,
            )
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PROFILE, json.encodeToString(dto))
                .commit()
        }
    }

    fun loadCachedProfile(): Profile? {
        val ctx = appContext ?: return null
        return runCatching {
            val raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PROFILE, null) ?: return null
            val dto = json.decodeFromString<CachedProfile>(raw)
            Profile(
                id = dto.id,
                name = dto.name,
                email = dto.email,
                nim = dto.nim,
                phone = dto.phone,
                role = Role.entries.firstOrNull { it.name == dto.role } ?: Role.MAHASISWA,
                gender = Gender.entries.firstOrNull { it.name == dto.gender },
            )
        }.getOrNull()
    }

    private fun clearCachedProfile() {
        val ctx = appContext ?: return
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PROFILE)
            .commit()
    }

    suspend fun hasSession(): Boolean = runCatching {
        Cloud.client.auth.awaitInitialization()
        Cloud.client.auth.currentSessionOrNull() != null
    }.getOrDefault(false)

    suspend fun signIn(email: String, password: String): Result<Profile> = runCatching {
        Cloud.client.auth.awaitInitialization()
        Cloud.client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        requireProfile().also { saveCachedProfile(it) }
    }.mapFriendlyError("Gagal masuk. Periksa email dan kata sandi Anda.")

    suspend fun signUpStudent(
        nim: String,
        name: String,
        email: String,
        password: String,
    ): Result<Profile> = runCatching {
        Cloud.client.auth.awaitInitialization()
        // Akun dibuat server-side lewat RPC (langsung terkonfirmasi) agar tidak
        // bergantung pada pengiriman email konfirmasi Supabase yang ber-rate-limit.
        val createdEmail = Cloud.client.postgrest.rpc(
            "register_student_whitelist",
            buildJsonObject {
                put("p_nim", nim.trim())
                put("p_full_name", name.trim())
                put("p_password", password)
            },
        ).decodeAs<String>()
        // Setelah akun dibuat, langsung masuk memakai email + kata sandi tersebut.
        Cloud.client.auth.signInWith(Email) {
            this.email = createdEmail.ifBlank { email.trim() }
            this.password = password
        }
        requireProfile().also { saveCachedProfile(it) }
    }.mapFriendlyError("Pendaftaran gagal. Pastikan NIM terdaftar di whitelist Dosen.")

    /**
     * Memulihkan sesi tersimpan dari cache perangkat agar pengguna tidak perlu login berulang kali.
     * Jika token kedaluwarsa, otomatis diperbarui menggunakan refresh token Supabase.
     */
    suspend fun profileOrNull(): Profile? {
        runCatching { Cloud.client.auth.awaitInitialization() }
        var session = runCatching { Cloud.client.auth.currentSessionOrNull() }.getOrNull()
        if (session == null) {
            val savedRt = Cloud.savedRefreshToken()
            if (!savedRt.isNullOrBlank()) {
                runCatching { Cloud.client.auth.refreshSession(savedRt) }
                session = runCatching { Cloud.client.auth.currentSessionOrNull() }.getOrNull()
            }
        }
        if (session == null) {
            clearCachedProfile()
            return null
        }
        // Coba ambil profil terbaru dari server; bila token butuh refresh, segarkan otomatis.
        val fresh = runCatching { requireProfile() }.getOrElse {
            runCatching {
                Cloud.client.auth.refreshCurrentSession()
                requireProfile()
            }.getOrNull()
        }
        if (fresh != null) {
            saveCachedProfile(fresh)
            return fresh
        }
        // Fallback ke profil cache bila sedang offline sementara (selama sesi lokal masih ada).
        return loadCachedProfile()
    }

    suspend fun signOut() {
        clearCachedProfile()
        runCatching { Cloud.client.auth.signOut() }
    }

    private suspend fun requireProfile(): Profile {
        val uid = Cloud.client.auth.currentUserOrNull()?.id
            ?: error("Sesi berakhir. Silakan masuk kembali.")
        val row = Cloud.client.from("users")
            .select { filter { eq("auth_user_id", uid) } }
            .decodeSingleOrNull<UserRow>()
            ?: error("Akun ini belum terdaftar sebagai pengguna QURANOVA.")
        return Profile(
            id = row.id,
            name = row.fullName,
            email = row.email,
            nim = row.nimNip,
            phone = row.phone,
            role = Role.entries.firstOrNull { it.name == row.role } ?: Role.MAHASISWA,
            gender = Gender.entries.firstOrNull { it.name == row.gender },
        )
    }
}
