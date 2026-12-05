package id.quranova.app.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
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
    private const val PREFS_NAME = "quranova_profile_cache"

    @Volatile private var appContext: android.content.Context? = null
    @Volatile private var cachedProfile: Profile? = null

    /** Dipanggil sekali di Application/Activity agar profil terakhir bisa tampil instan saat startup. */
    fun init(context: android.content.Context) {
        appContext = context.applicationContext
        cachedProfile = readCachedProfile()
    }

    /** Profil cache terakhir (bisa null). Dipakai untuk render awal sebelum sesi diverifikasi. */
    fun loadCachedProfile(): Profile? = cachedProfile

    private fun readCachedProfile(): Profile? {
        val prefs = appContext
            ?.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            ?: return null
        val id = prefs.getLong("id", -1L)
        if (id <= 0L) return null
        val roleName = prefs.getString("role", null) ?: return null
        val role = Role.entries.firstOrNull { it.name == roleName } ?: return null
        val gender = prefs.getString("gender", null)
            ?.let { g -> Gender.entries.firstOrNull { it.name == g } }
        return Profile(
            id = id,
            name = prefs.getString("name", "").orEmpty(),
            email = prefs.getString("email", "").orEmpty(),
            nim = prefs.getString("nim", null),
            phone = prefs.getString("phone", null),
            role = role,
            gender = gender,
        )
    }

    private fun writeCachedProfile(profile: Profile?) {
        cachedProfile = profile
        val prefs = appContext
            ?.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            ?: return
        val editor = prefs.edit()
        if (profile == null) {
            editor.clear()
        } else {
            editor
                .putLong("id", profile.id)
                .putString("name", profile.name)
                .putString("email", profile.email)
                .putString("nim", profile.nim)
                .putString("phone", profile.phone)
                .putString("role", profile.role.name)
                .putString("gender", profile.gender?.name)
        }
        editor.apply()
    }

    suspend fun hasSession(): Boolean = runCatching {
        Cloud.client.auth.currentSessionOrNull() != null
    }.getOrDefault(false)

    suspend fun signIn(email: String, password: String): Result<Profile> = runCatching {
        Cloud.client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        requireProfile()
    }

    suspend fun signUpStudent(
        nim: String,
        name: String,
        email: String,
        password: String,
    ): Result<Profile> = runCatching {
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
        requireProfile()
    }

    suspend fun profileOrNull(): Profile? = runCatching { requireProfile() }.getOrNull()

    suspend fun signOut() {
        runCatching { Cloud.client.auth.signOut() }
        writeCachedProfile(null)
    }

    private suspend fun requireProfile(): Profile {
        val uid = Cloud.client.auth.currentUserOrNull()?.id
            ?: error("Sesi berakhir. Silakan masuk kembali.")
        val row = Cloud.client.from("users")
            .select { filter { eq("auth_user_id", uid) } }
            .decodeSingleOrNull<UserRow>()
            ?: error("Akun ini belum terdaftar sebagai pengguna QURANOVA.")
        val profile = Profile(
            id = row.id,
            name = row.fullName,
            email = row.email,
            nim = row.nimNip,
            phone = row.phone,
            role = Role.entries.firstOrNull { it.name == row.role } ?: Role.MAHASISWA,
            gender = Gender.entries.firstOrNull { it.name == row.gender },
        )
        writeCachedProfile(profile)
        return profile
    }
}
