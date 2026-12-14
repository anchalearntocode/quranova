-- =====================================================================
-- QURANOVA · Perbaikan F5: bucket "submissions" publik -> privat
-- Jalankan di Supabase Dashboard > SQL Editor (satu kali).
-- Aman diulang (idempoten).
--
-- Temuan: bucket "submissions" publik; anon bisa list bucket dan mengunduh
-- berkas hasil tugas tanpa login (mis. PDF 570 KB terbukti 200 tanpa token).
-- Perbaikan: bucket privat + baca hanya untuk pemilik berkas, Pementor
-- pembimbing kelompoknya, PJ kelompoknya, Dosen kelasnya, dan Admin.
-- Policy tulis/hapus tidak diubah.
--
-- Pola path yang ditangani:
--   u<student_id>/...            (unggahan baru)
--   a<assignment_id>/u<student_id>-... (unggahan lama)
-- Akibat: URL publik lama berhenti bekerja. Aplikasi versi baru memakai
-- signed URL (sudah dipasang di kode), jadi "Buka berkas" tetap berfungsi.
-- =====================================================================

begin;

-- 1) Bucket menjadi privat.
update storage.buckets
set public = false
where id = 'submissions';

-- 2) Hapus policy baca publik lama (tanpa syarat login).
drop policy if exists submissions_read on storage.objects;

-- 3) Policy baca baru berbasis kepemilikan/kelompok.
drop policy if exists submissions_read_scoped on storage.objects;
create policy submissions_read_scoped on storage.objects
  for select to authenticated
  using (
    bucket_id = 'submissions'
    and public.can_view_user(
      coalesce(
        substring(name from '^u([0-9]+)/'),
        substring(name from '^a[0-9]+/u([0-9]+)-')
      )::bigint
    )
  );

commit;

-- =====================================================================
-- VERIFIKASI (kirim hasilnya)
-- =====================================================================

-- A. Bucket harus public = false.
select id, public
from storage.buckets
where id = 'submissions';

-- B. Policy baca submissions harus tinggal satu: submissions_read_scoped.
select policyname, cmd, roles
from pg_policies
where schemaname = 'storage' and tablename = 'objects'
  and policyname like 'submissions%'
order by policyname;
