# DESIGN.md — QURANOVA Mobile LMS (Jetpack Compose Material 3)

> **Instruksi untuk AI Agent:** Baca dokumen ini sepenuhnya sebelum mengubah kode UI. Dokumen ini adalah *Single Source of Truth* untuk seluruh file di package `ui/theme/`, `ui/components/`, dan seluruh layar (*screens*).

---

## 1. Strict Guardrails (Aturan Mutlak)
- **DILARANG mengubah business logic & Supabase:** Jangan memodifikasi `supabase-kt` client, Repository (`Repo.kt`, `RepoWrite.kt`, `AuthRepository.kt`), DTO/Model (`Models.kt`), query PostgreSQL/RLS, `Sync.kt`, ViewModel/StateFlow, atau logika verifikasi Whitelist NIM.
- **DILARANG mengubah routing & role guard:** Pertahankan seluruh route navigasi dan pemisahan hak akses 5 role (`Admin`, `Dosen`, `Pementor`, `PJ Kelas`, `Mahasiswa`).
- **DILARANG hardcode warna & ukuran:** Semua warna wajib menggunakan `MaterialTheme.colorScheme` atau `LocalExtendedColors.current`. Dilarang menulis `Color(0xFF...)` langsung di file Screen/Component.
- **Pertahankan kontrak state:** Jangan mengubah parameter callback (`onClick`, `onSubmit`, `onBookSlot`) atau struktur `UiState` yang sudah ada di layer data.
- **Scope per sesi:** Hanya ubah file UI yang diminta secara eksplisit.

---

## 2. Visual Identity & Brand Architecture
- **Arah Gaya:** Academic Modern Islamic LMS — bersih, lapang, berwibawa, dan minimalis (terinspirasi dari brand identity logo baru Quranova & estetika editorial modern).
- **Framework:** Android Jetpack Compose dengan **Material 3 (`androidx.compose.material3`)**.
- **Proporsi Warna (60-30-10):**
  - **60% Dominan:** `#F2F5F7` (latar belakang canvas layar) & `#FFFFFF` (permukaan kartu / container).
  - **30% Struktur:** `#081A2E` (teks utama/judul/angka metrik) & `#6E8CA3` (border kartu/divider, ≥3:1) & `#5D788D` (border input, ≥4.5:1).
  - **10% Aksi & Aksen:** `#0E2A47` (Primary CTA) & `#1F4E6B` (Secondary aksen/progress/tab).
- **Struktur File Tema (`ui/theme/`):**
  - `Color.kt` — Definisi warna mentah dan data class `ExtendedColors`.
  - `Type.kt` — Skala `Typography` Material 3 (Latin) + Style Teks Arab Al-Qur'an.
  - `Shape.kt` — Definisi `Shapes` (radius sudut standar).
  - `Theme.kt` — `LightColorScheme`, `DarkColorScheme`, dan `CompositionLocalProvider(LocalExtendedColors provides ...)`.

---

## 3. Color System (Material 3 + Domain Semantic Tokens)

### A. Core Material 3 (`MaterialTheme.colorScheme`)

#### Light Mode (Utama)
| M3 Role | Hex | Kegunaan |
| :--- | :--- | :--- |
| `primary` | `#0E2A47` | Tombol CTA utama, tab aktif, indikator fokus, header brand |
| `onPrimary` | `#FFFFFF` | Teks & ikon di atas `primary` |
| `primaryContainer` | `#E3ECF2` | Highlight item terpilih, background badge utama, icon box |
| `onPrimaryContainer` | `#081A2E` | Teks di atas `primaryContainer` |
| `secondary` | `#1F4E6B` | Aksen sekunder, tombol aksi pendukung, progress bar |
| `onSecondary` | `#FFFFFF` | Teks di atas `secondary` |
| `secondaryContainer` | `#DCE8EF` | Chip aktif, tag kategori ringan, pill pertemuan |
| `onSecondaryContainer` | `#0E2A47` | Teks di atas `secondaryContainer` |
| `tertiary` | `#0A7348` | Aksen hafalan Al-Qur'an (Emerald), kelulusan surah & capaian |
| `onTertiary` | `#FFFFFF` | Teks di atas `tertiary` |
| `tertiaryContainer` | `#DCFCE7` | Container badge lulus hafalan & milestone Nilai A |
| `onTertiaryContainer` | `#14532D` | Teks di atas `tertiaryContainer` |
| `background` | `#F2F5F7` | Latar belakang utama `Scaffold` (cool off-white agar Card putih kontras) |
| `surface` | `#FFFFFF` | Latar belakang `Card`, `ModalBottomSheet`, `TopAppBar` |
| `surfaceVariant` | `#E7EEF2` | Background `OutlinedTextField`, chip pasif, track progress bar |
| `outline` | `#5D788D` | Border input field, ikon pasif, border chip (4.63:1) |
| `outlineVariant` | `#6E8CA3` | Border `1.5.dp` untuk `OutlinedCard` dan `HorizontalDivider` (3.53:1, lolos WCAG 1.4.11) |
| `onBackground` / `onSurface` | `#081A2E` | Teks utama, nama mahasiswa/dosen/mentor, angka metrik |
| `onSurfaceVariant` | `#4A6579` | Subjudul, NIM/NIP, metadata pertemuan, timestamp |
| `error` | `#DC2626` | Error validasi, status tolak/revisi hafalan, aksi hapus |

#### Dark Mode (Opsional)
| M3 Role | Hex | Kegunaan |
| :--- | :--- | :--- |
| `background` | `#081A2E` | Latar belakang utama `Scaffold` |
| `surface` | `#0E2A47` | Latar belakang `Card`, `ModalBottomSheet`, `TopAppBar` |
| `surfaceVariant` | `#163858` | Input field, track progress bar |
| `primary` | `#9FB8C9` | Tombol CTA utama & tab aktif |
| `onPrimary` | `#081A2E` | Teks di atas tombol `primary` |
| `secondary` | `#1F4E6B` | Aksen container & badge aktif |
| `outlineVariant` | `#4E7A99` | Border `1.5.dp` untuk Card (3.17:1) |
| `onBackground` / `onSurface` | `#F2F5F7` | Teks utama |
| `onSurfaceVariant` | `#9FB8C9` | Subjudul & metadata |

---

### B. Domain Semantic Tokens (`LocalExtendedColors.current`)
Didefinisikan dalam `data class ExtendedColors` di `Color.kt`:

| Kategori | Token | Container (Bg) | OnContainer (Teks/Ikon) | Kegunaan |
| :--- | :--- | :--- | :--- | :--- |
| **Status Verifikasi NIM** | `statusVerified` | `#DCFCE7` | `#166534` | NIM terverifikasi dosen / akun aktif |
| | `statusPending` | `#FEF3C7` | `#92400E` | Menunggu validasi dosen / review pementor |
| | `statusRejected` | `#FEE2E2` | `#991B1B` | NIM ditolak / pendaftaran tidak valid |
| **Status Hafalan Surah** | `hafalanLulus` | `#DCFCE7` | `#166534` | Surah dinyatakan Lulus oleh Pementor |
| | `hafalanReview` | `#FEF3C7` | `#92400E` | Video setoran diunggah, menunggu dinilai Pementor |
| | `hafalanRevisi` | `#FEE2E2` | `#991B1B` | Perlu perbaikan bacaan/tajwid |
| | `hafalanBelum` | `#E7EEF2` | `#4A6579` | Surah belum disetorkan |
| **War Booking Slot** | `slotAvailable` | `#ECFDF5` | `#065F46` | Slot jadwal pementor terbuka untuk dipesan PJ |
| | `slotBooked` | `#E3ECF2` | `#0E2A47` | Slot yang berhasil diamankan oleh PJ kelas |
| | `slotFull` | `#E7EEF2` | `#4A6579` | Kuota mentor penuh / sudah diambil kelas lain |
| | `slotUrgent` | `#FFEDD5` | `#9A3412` | Perebutan War Booking sedang berlangsung / slot terbatas |
| **Kelompok Gender** | `groupIkhwan` | `#DCE8EF` | `#1F4E6B` | Tag kelompok Ikhwan (Pria) |
| | `groupAkhwat` | `#FCE7F3` | `#9D174D` | Tag kelompok Akhwat (Wanita) |
| **Presensi & Media** | `presensiHadir` | `#DCFCE7` | `#166534` | Mahasiswa hadir bimbingan |
| | `presensiIzin` | `#FEF3C7` | `#92400E` | Mahasiswa izin / sakit |
| | `presensiAlpa` | `#FEE2E2` | `#991B1B` | Mahasiswa alpa (tanpa keterangan) |
| | `progressFill` | `#1F4E6B` | `#FFFFFF` | Bar progres aktif pada kartu setoran/materi |
| | `videoBadge` | `#EDE9FE` | `#5B21B6` | Indikator rekaman video setoran |
| **Milestone Nilai A** | `gradeAHighlight` | `#FEF9C3` | `#854D0E` | Highlight syarat Nilai A (>=20 surah lulus) |

---

## 4. Typography (`Type.kt`)
Gunakan **Plus Jakarta Sans** (atau font **Geist** yang sudah terpasang di `res/font/`).

| M3 Style | Size | Weight | Line Height | Kegunaan di LMS |
| :--- | :--- | :--- | :--- | :--- |
| `displaySmall` | `28.sp` | Bold (700) | `36.sp` | Persentase progres total, angka metrik dashboard |
| `headlineSmall` | `20.sp` | SemiBold (600) | `28.sp` | Judul layar di `TopAppBar`, sapaan header beranda |
| `titleMedium` | `16.sp` | SemiBold (600) | `22.sp` | Judul materi, nama pementor, nama surah Latin |
| `bodyMedium` | `14.sp` | Normal (400) | `20.sp` | Catatan feedback mentor, instruksi tugas, deskripsi |
| `labelLarge` | `14.sp` | Medium (500) | `20.sp` | Teks tombol CTA (*"Booking Slot"*, *"Setorkan Hafalan"*) |
| `labelSmall` | `11.sp` | Medium (500) | `16.sp` | Teks badge status, kuota slot, timestamp, NIM |

### Spesifikasi Teks Arab (Al-Qur'an)
- **Nama Surah Arab:** `titleLarge` / `22.sp`, Weight: `Medium`, Line Height: `32.sp` (wajib *line height* longgar agar harakat tidak bertumpuk).
- **Nomor Surah / Ayat:** `GeistMono` atau font monospaced `12.sp` untuk keterbacaan indeks angka yang konsisten.

---

## 5. Spacing, Shapes & Layout Rules
- **Grid Sistem:** Kelipatan ketat `4.dp` / `8.dp`.
- **Screen Margin:** `16.dp` horizontal.
- **LazyColumn:** Selalu gunakan `contentPadding = PaddingValues(16.dp)` dan `verticalArrangement = Arrangement.spacedBy(12.dp)`. Wajib memberikan padding bawah ekstra (`80.dp`) saat layar memiliki `NavigationBar`.
- **Insets:** Selalu pasangkan `Scaffold(contentWindowInsets = ...)` dan teruskan `innerPadding` ke root container layar agar aman dari *status bar* dan *navigation bar*.
- **Shapes (`Shape.kt`):**
  - `small = RoundedCornerShape(8.dp)` (Tag gender, badge status, chip)
  - `medium = RoundedCornerShape(12.dp)` (Button CTA, OutlinedTextField)
  - `large = RoundedCornerShape(16.dp)` (Card utama, Dialog)
  - `extraLarge = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)` (`ModalBottomSheet`)
- **Elevation:** Modern Flat + Border. Hindari bayangan pekat (`shadowElevation > 2.dp`). Gunakan `OutlinedCard` dengan `BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)` dan `containerColor = MaterialTheme.colorScheme.surface`.

---

## 6. Spesifikasi Komponen Inti LMS (`ui/components/`)

### A. Badge Status Verifikasi NIM (`VerificationStatusBadge`)
- Bentuk: `RoundedCornerShape(999.dp)` (pill), padding horizontal `10.dp`, vertikal `4.dp`.
- Isi: Ikon `14.dp` + teks `labelSmall` (contoh: *"Terverifikasi"*, *"Menunggu"*, *"Ditolak"*).
- Warna: Wajib mengambil dari `LocalExtendedColors.current` (`statusVerified` / `statusPending` / `statusRejected`).

### B. Kartu Surah Hafalan Wajib (`SurahCard`)
- Container: `OutlinedCard` (`surface`, radius `16.dp`, padding `14.dp`).
- Struktur:
  1. **Kiri:** Lingkaran nomor surah (`36.dp`, background `surfaceVariant`) + Nama Latin surah (`titleMedium`) + teks ayat (`labelSmall` warna `onSurfaceVariant`).
  2. **Tengah:** Teks nama surah aksara Arab (`20.sp`, warna `onSurface`, line height `30.sp`).
  3. **Kanan:** Badge status hafalan (`hafalanLulus` / `hafalanReview` / `hafalanRevisi` / `hafalanBelum`).
  4. **Ekspansi (Feedback Mentor):** Jika ada revisi, tampilkan box catatan mentor dengan background `hafalanRevisi.copy(alpha=0.15f)`.

### C. Kartu Progres Tugas Rangkuman (`SubmissionProgressCard`)
- Container: `OutlinedCard` (`surface`, radius `16.dp`, padding `16.dp`).
- Struktur:
  1. **Header:** Judul materi/tugas (`titleMedium`, max 1 baris + `TextOverflow.Ellipsis`) di kiri, `VerificationStatusBadge` di kanan.
  2. **Progres:** `LinearProgressIndicator` tinggi `8.dp` dengan `strokeCap = StrokeCap.Round`, track `surfaceVariant`, indikator `progressFill`. Sertakan rasio di kanan (misal `4/6 Selesai`).
  3. **Footer:** Metadata di kiri (badge *"Video"* warna `videoBadge` + tenggat waktu) dan chevron aksi di kanan.

### D. Kartu War Booking Slot Pementor (`MentorSlotCard`)
- Container: `OutlinedCard` (`surface`, radius `16.dp`, padding `16.dp`). Jika sudah di-booking oleh kelompok, gunakan border `1.5.dp` warna `primary`.
- Struktur:
  1. **Header:** Nama Pementor (`titleMedium`) + tag kelompok (`groupIkhwan`/`groupAkhwat`) di kiri; badge sisa kuota di kanan (`slotAvailable` / `slotUrgent` / `slotFull`).
  2. **Jadwal:** Ikon jam (`16.dp`, `Icons.Rounded.Schedule`) + jadwal sesi (`bodyMedium`, warna `onSurfaceVariant`) + metode (Online/Offline).
  3. **Aksi (Untuk PJ Kelas):**
     - Jika tersedia: Tombol `Button` (`primary`, tinggi `48.dp`) bertuliskan *"Booking Slot"*.
     - Jika sudah di-booking: `OutlinedButton` atau badge konfirmasi *"Terdaftar"*.
     - Jika penuh: `Button` disabled bertuliskan *"Slot Penuh"*.

### E. Tombol & Input Field
- **Button:** Tinggi minimal `48.dp`, radius `12.dp`, text `labelLarge`.
- **TextField:** Gunakan `OutlinedTextField`, radius `12.dp`, border tidak fokus `outline`, fokus `primary`. Label selalu eksplisit.

---

## 7. Iconography System (`Icons.Rounded.*`)
Gunakan **`Icons.Rounded.*`** secara seragam untuk kesan akademik yang modern, ramah, dan bersih:

| Kategori | Konteks | Compose Icon (`Icons.Rounded.*`) |
| :--- | :--- | :--- |
| **Navigasi Utama** | Dashboard / Beranda | `Icons.Rounded.Home` atau `Icons.Rounded.Dashboard` |
| | Materi & Tugas Belajar | `Icons.Rounded.MenuBook` |
| | Hafalan 25 Surah | `Icons.Rounded.AutoStories` atau `Icons.Rounded.Star` |
| | Rekap Nilai & SIAKAD | `Icons.Rounded.FactCheck` atau `Icons.Rounded.BarChart` |
| | War Booking Mentor | `Icons.Rounded.CalendarMonth` atau `Icons.Rounded.FlashOn` |
| | Profil & Pengaturan | `Icons.Rounded.Person` |
| **Identitas & Role** | Mahasiswa | `Icons.Rounded.School` |
| | Dosen Pengampu | `Icons.Rounded.AccountBalance` |
| | Pementor | `Icons.Rounded.RecordVoiceOver` |
| | PJ Kelas | `Icons.Rounded.Badge` |
| | Admin Sistem | `Icons.Rounded.AdminPanelSettings` |
| **Kelompok Gender** | Ikhwan (Pria) | `Icons.Rounded.Male` atau `Icons.Rounded.Group` |
| | Akhwat (Wanita) | `Icons.Rounded.Female` atau `Icons.Rounded.Groups` |
| **Status Hafalan** | Lulus Surah | `Icons.Rounded.CheckCircle` |
| | Menunggu Review | `Icons.Rounded.HourglassTop` |
| | Perlu Revisi | `Icons.Rounded.ErrorOutline` |
| | Rekaman Video | `Icons.Rounded.Videocam` atau `Icons.Rounded.PlayCircle` |

### Aturan Pemakaian Ikon:
- Maksimal **1 ikon per baris metadata** atau **1 ikon di sisi kiri judul section**.
- **Tinted Icon Box:** Untuk statistik dashboard, bungkus ikon `20.dp` di dalam `Box` `40.dp` dengan `RoundedCornerShape(10.dp)`, background `primaryContainer` (`#E3ECF2`), dan tint `primary` (`#0E2A47`).

---

## 8. Anti-Patterns (Dilarang)
- ❌ Menumpuk `Card` di dalam `Card` (*nested cards*).
- ❌ Menggunakan `shadowElevation` tebal (`> 4.dp`) pada kartu daftar.
- ❌ Membiarkan teks nama mahasiswa/materi meluber tanpa `maxLines` dan `TextOverflow.Ellipsis`.
- ❌ Menggabungkan komponen `Icons.Filled` dan `Icons.Outlined` secara acak dalam satu layar.
- ❌ Mengubah query Supabase, auth session, atau data flow saat memperbarui UI.

---

## 9. Checklist Verifikasi UI Agent
- [ ] Logika database Supabase, Whitelist NIM, dan Repository tetap utuh.
- [ ] Tidak ada kode warna hex `Color(0xFF...)` di file layar/screen.
- [ ] Semua status verifikasi, slot booking, hafalan, dan presensi menggunakan `LocalExtendedColors`.
- [ ] Semua ikon menggunakan keluarga `Icons.Rounded.*` secara konsisten.
- [ ] Semua layar aman dari *system bars* (`Scaffold` padding / `WindowInsets`).
- [ ] Semua elemen klik memenuhi ukuran minimal `48.dp` (`minimumInteractiveComponentSize()` untuk aksi teks).
- [ ] Kontras teks ≥ 4.5:1 dan border/ikon ≥ 3:1 di Light & Dark Mode (WCAG 1.4.3 & 1.4.11).
- [ ] Status yang dibedakan warna punya isyarat kedua (ikon/pola/teks), bukan warna saja.
- [ ] Ikon dekoratif memakai `contentDescription = null`; grafik progres memakai `progressBarRangeInfo`.
