package id.quranova.app.data

/**
 * Mengubah pesan error teknis dari Supabase Auth, PostgREST, Storage, atau jaringan
 * menjadi bahasa Indonesia yang ramah pengguna dan bebas dari URL / Header / detail teknis.
 */
fun Throwable.friendlyMessage(fallback: String = "Terjadi kesalahan. Silakan coba lagi."): String =
    friendlyError(this.message, fallback)

fun friendlyError(raw: String?, fallback: String = "Terjadi kesalahan. Silakan coba lagi."): String {
    if (raw.isNullOrBlank()) return fallback

    // Ambil baris pertama saja sebelum rincian teknis Supabase ("URL:", "Headers:", "Details:")
    val cleaned = raw
        .substringBefore("\nURL:")
        .substringBefore(" URL:")
        .substringBefore("\nHeaders:")
        .substringBefore(" Headers:")
        .substringBefore("\nDetails:")
        .substringBefore("\nHint:")
        .trim()

    val lower = raw.lowercase()

    return when {
        // --- Autentikasi (Login & Daftar) ---
        "invalid_credentials" in lower || "invalid login credentials" in lower ->
            "Email atau kata sandi salah. Silakan coba lagi."
        "email_not_confirmed" in lower || "email not confirmed" in lower ->
            "Email belum diverifikasi. Periksa kotak masuk email Anda."
        "user_already_exists" in lower || "user already registered" in lower || "email_exists" in lower ->
            "Email ini sudah terdaftar. Silakan masuk dengan akun Anda."
        "email_address_invalid" in lower || "unable to validate email" in lower ||
            ("invalid" in lower && "email" in lower) ->
            "Format email tidak valid. Contoh: nama@pnup.ac.id"
        "weak_password" in lower || "password should be at least" in lower || "short_password" in lower ->
            "Kata sandi terlalu lemah. Gunakan minimal 6 karakter."
        "signup_disabled" in lower || "signups not allowed" in lower ->
            "Pendaftaran akun baru sedang dinonaktifkan sementara."
        "over_request_rate_limit" in lower || "rate limit" in lower ||
            "too many requests" in lower || "429" in lower ->
            "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi."
        "jwt expired" in lower || "token is expired" in lower || "invalid_grant" in lower ||
            "refresh_token_not_found" in lower || "session_not_found" in lower ->
            "Sesi login telah berakhir. Silakan masuk kembali."

        // --- Jaringan & Koneksi ---
        "unknownhostexception" in lower || "unable to resolve host" in lower ||
            "no address associated" in lower || "failed to connect" in lower ||
            "connectexception" in lower || "network is unreachable" in lower ->
            "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
        "sockettimeout" in lower || "timeout" in lower || "timed out" in lower ->
            "Koneksi terlalu lambat. Silakan coba beberapa saat lagi."
        "ssl" in lower || "handshake" in lower ->
            "Koneksi aman ke server gagal. Periksa tanggal & jaringan perangkat Anda."

        // --- Izin & Database (Postgres / RLS) ---
        "row-level security" in lower || "42501" in lower || "permission denied" in lower ->
            extractIndonesianOr(cleaned, "Anda tidak memiliki izin untuk melakukan tindakan ini.")
        "23505" in lower || "duplicate key" in lower || "unique constraint" in lower ->
            extractIndonesianOr(cleaned, "Data yang sama sudah tercatat sebelumnya.")
        "23503" in lower || "foreign key" in lower ->
            "Data terkait tidak ditemukan. Tarik ke bawah untuk menyegarkan lalu coba lagi."
        "23514" in lower || "check constraint" in lower ->
            "Nilai yang dimasukkan belum sesuai ketentuan."
        "23502" in lower || "not-null" in lower ->
            "Ada kolom wajib yang belum diisi."

        // --- Penyimpanan Berkas (Storage) ---
        "payload too large" in lower || "413" in lower || "exceeded the maximum allowed size" in lower ->
            "Ukuran berkas terlalu besar. Pilih berkas yang lebih kecil."
        "mime type" in lower && "not supported" in lower ->
            "Format berkas tidak didukung."
        "bucket not found" in lower || "object not found" in lower ->
            "Berkas tidak ditemukan di server."

        // --- Pesan domain Bahasa Indonesia dari server / RPC sendiri ---
        isCleanIndonesian(cleaned) -> cleaned

        // --- Fallback aman (jangan pernah tampilkan URL / stack trace / bahasa teknis) ---
        else -> fallback
    }
}

private fun extractIndonesianOr(cleaned: String, fallback: String): String =
    if (isCleanIndonesian(cleaned)) cleaned else fallback

private fun isCleanIndonesian(text: String): Boolean {
    if (text.isBlank() || text.length > 160) return false
    val lower = text.lowercase()
    val technicalTokens = listOf(
        "http://", "https://", "supabase", "postgrest", "ktor", "exception",
        "headers:", "bearer", "authorization", "json", "serialization",
        "pgrst", "sqlstate", "violates", "invalid_", "error code", "null pointer",
        "unexpected token", "failed to ", "unable to ", "cannot ", "bad request",
        "unauthorized", "forbidden", "internal server", "not found",
    )
    if (technicalTokens.any { it in lower }) return false
    // Pastikan mengandung kata umum bahasa Indonesia agar pesan Inggris mentah tidak lolos
    val indonesianHints = listOf(
        "tidak", "gagal", "sudah", "belum", "wajib", "hanya", "silakan",
        "harus", "bukan", "akun", "sesi", "kelompok", "kelas", "nilai",
        "nim", "slot", "booking", "berkas", "sandi", "email", "pementor", "dosen", "admin",
    )
    return indonesianHints.any { it in lower }
}

inline fun <T> Result<T>.mapFriendlyError(
    fallback: String = "Terjadi kesalahan. Silakan coba lagi.",
): Result<T> = fold(
    onSuccess = { Result.success(it) },
    onFailure = { e -> Result.failure(IllegalStateException(e.friendlyMessage(fallback), e)) },
)
