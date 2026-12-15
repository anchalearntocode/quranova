-- FIX: mahasiswa/PJ gagal unggah video hafalan ("Anda tidak memiliki izin...").
-- Penyebab: bucket hafalan privat; policy SELECT hanya untuk PEMENTOR, sehingga
-- INSERT ... RETURNING saat upload ditolak RLS (42501).
-- Perbaikan: pemilik (owner) boleh membaca objeknya sendiri. Policy PEMENTOR tetap utuh.
-- Aman diulang.
begin;

drop policy if exists hafalan_read_own on storage.objects;
create policy hafalan_read_own on storage.objects for select to authenticated
  using (bucket_id = 'hafalan' and owner = auth.uid());

commit;

-- Verifikasi: harus ada dua policy SELECT untuk hafalan (mentor + pemilik)
select policyname, cmd, qual
from pg_policies
where schemaname = 'storage' and tablename = 'objects' and policyname like 'hafalan%'
order by policyname;
