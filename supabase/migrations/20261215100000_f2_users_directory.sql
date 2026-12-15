-- =====================================================================
-- QURANOVA · F2 (opsional): view direktori pengguna tanpa email/NIM
-- Jalankan di Supabase Dashboard > SQL Editor (satu kali). Aman diulang.
--
-- Latar:
--   Tabel public.users dibaca aplikasi untuk daftar nama/telepon staf dan
--   anggota kelompok. Policy can_view_user() sudah membatasi baris, tetapi
--   kolom email/nim_nip ikut terbaca untuk peran non-staf.
--
-- Perubahan:
--   * View public.users_directory: baris tetap mengikuti can_view_user(),
--     kolom email dan nim_nip dikosongkan bagi penonton non-staf
--     (MAHASISWA/PJ) kecuali barisnya sendiri.
--   * Staf (ADMIN/DOSEN/PEMENTOR) dan pemilik baris tetap melihat nilai penuh.
--   * phone_number tetap terlihat agar PJ/Dosen dapat menghubungi Pementor.
--   * anon tidak diberi akses; tabel public.users dan policy-nya TIDAK diubah.
-- =====================================================================

begin;

create or replace function public.is_staff_viewer() returns boolean
language sql stable security definer set search_path = public as $$
  select coalesce(public.current_role_text() in ('ADMIN', 'DOSEN', 'PEMENTOR'), false)
$$;

create or replace view public.users_directory
with (security_invoker = false, security_barrier = true) as
select
  u.id,
  case when public.is_staff_viewer() or u.id = public.current_app_user_id()
       then u.nim_nip else null end as nim_nip,
  u.full_name,
  case when public.is_staff_viewer() or u.id = public.current_app_user_id()
       then u.email else '' end as email,
  u.phone_number,
  u.role,
  u.gender,
  u.is_active
from public.users u
where public.can_view_user(u.id);

revoke all on public.users_directory from public, anon, authenticated;
grant select on public.users_directory to authenticated;

commit;

-- =====================================================================
-- VERIFIKASI (kirim hasilnya)
-- =====================================================================

-- A. Kolom view harus tanpa password_hash / auth_user_id.
select column_name
from information_schema.columns
where table_schema = 'public' and table_name = 'users_directory'
order by ordinal_position;

-- B. Hak akses: authenticated hanya SELECT, anon tidak punya apa-apa.
select grantee, privilege_type
from information_schema.role_table_grants
where table_schema = 'public' and table_name = 'users_directory'
  and grantee in ('anon', 'authenticated')
order by grantee, privilege_type;
