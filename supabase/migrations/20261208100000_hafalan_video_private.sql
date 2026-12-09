-- QURANOVA 0015: video setoran hafalan hanya boleh ditonton Pementor.
-- 1) Bucket "hafalan" dijadikan privat (tidak lagi bisa diakses lewat public URL).
-- 2) Policy baca dibatasi hanya untuk PEMENTOR; Pementor memutar video lewat
--    signed URL berumur pendek yang dibuat aplikasi.
-- 3) Unggah oleh mahasiswa dan hapus oleh Pementor/Dosen/Admin tetap berlaku.
-- Aman diulang.
begin;

-- 1) Privatkan bucket.
update storage.buckets set public = false where id = 'hafalan';

-- 2) Baca hanya Pementor.
drop policy if exists hafalan_read on storage.objects;
create policy hafalan_read on storage.objects for select to authenticated
  using (bucket_id = 'hafalan' and public.current_role_text() = 'PEMENTOR');

-- 3) Unggah (mahasiswa pemilik) & hapus (Pementor/Dosen/Admin) dipertahankan.
drop policy if exists hafalan_write on storage.objects;
create policy hafalan_write on storage.objects for insert to authenticated
  with check (bucket_id = 'hafalan');

drop policy if exists hafalan_delete on storage.objects;
create policy hafalan_delete on storage.objects for delete to authenticated
  using (bucket_id = 'hafalan' and public.current_role_text() in ('PEMENTOR','DOSEN','ADMIN'));

commit;
