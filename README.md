# QURANOVA

Aplikasi Android mentoring Al-Qur'an kampus — dibangun dengan Jetpack Compose dan Supabase.

## Fitur

- **Autentikasi & peran**: Mahasiswa, PJ Kelas, Pementor, Dosen, Admin.
- **Pementor & relasi kelas**: Pementor membuka maksimal tiga jadwal tetap (hari + jam) per semester; PJ kelas memilih satu jadwal secara atomik. Relasi berlaku sampai akhir semester dan dapat dilepas dengan alasan; sesi bimbingan mingguan dibuat otomatis dari pola jadwal.
- **Setoran hafalan**: mahasiswa merekam atau mengunggah video bacaan untuk surah pilihan, Pementor menilai.
- **Materi & tugas**: Pementor mengunggah materi (Word/PDF/PPT), mahasiswa mengumpulkan berkas.
- **Presensi, bank soal, dan rekap nilai**.

## Struktur

```
app/                     aplikasi Android (Kotlin + Compose)
supabase/migrations/     skema database, RLS, seed, dan storage bucket
design-figma/            aset desain
```

## Menjalankan

1. Buat `local.properties` di root proyek:

```properties
sdk.dir=/path/ke/Android/Sdk
SUPABASE_URL=https://<project>.supabase.co
SUPABASE_ANON_KEY=<publishable-key>
```

2. Jalankan migrasi di `supabase/migrations/` berurutan lewat Supabase SQL Editor.
3. Build: `./gradlew :app:assembleDebug`

## Catatan keamanan

Hanya **publishable/anon key** yang dipakai di sisi klien. Jangan pernah menaruh
`service_role`/secret key di aplikasi. Keamanan data bergantung pada kebijakan RLS
di `supabase/migrations/`.
