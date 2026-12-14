-- =====================================================================
-- QURANOVA · Perbaikan F1: bucket "materials" publik -> privat
-- Jalankan di Supabase Dashboard > SQL Editor (satu kali).
-- Aman diulang (idempoten).
--
-- Akibat:
--   * URL publik lama (…/object/public/materials/…) berhenti bekerja.
--   * Aplikasi versi baru memakai signed URL (sudah dipasang di kode),
--     jadi tombol "Buka berkas" tetap berfungsi.
--   * Berkas hanya bisa dibaca anggota kelompok pemilik folder g<id>/.
--   * Policy tulis/ubah/hapus staf (PEMENTOR/DOSEN/ADMIN) tidak diubah.
-- =====================================================================

begin;

-- 1) Bucket menjadi privat (tidak lagi bisa diunduh tanpa autentikasi).
update storage.buckets
set public = false
where id = 'materials';

-- 2) Hapus policy baca publik lama (tanpa syarat login).
drop policy if exists materials_read_all on storage.objects;

-- 3) Policy baca baru: hanya pengguna terautentikasi yang berhak atas
--    kelompok pemilik folder "g<group_id>/...".
--    can_read_group() mencakup: anggota kelompok, PJ, Pementor pembimbing,
--    Dosen kelas, dan Admin.
drop policy if exists materials_read_group on storage.objects;
create policy materials_read_group on storage.objects
  for select to authenticated
  using (
    bucket_id = 'materials'
    and public.can_read_group(
      nullif(regexp_replace(split_part(name, '/', 1), '\D', '', 'g'), '')::bigint
    )
  );

commit;

-- =====================================================================
-- VERIFIKASI (jalankan otomatis setelah commit; kirim hasilnya)
-- =====================================================================

-- A. Bucket harus public = false.
select id, public
from storage.buckets
where id = 'materials';

-- B. Policy baca materials harus tinggal satu: materials_read_group (SELECT).
select policyname, cmd, roles
from pg_policies
where schemaname = 'storage' and tablename = 'objects'
  and policyname like 'materials%'
order by policyname;
