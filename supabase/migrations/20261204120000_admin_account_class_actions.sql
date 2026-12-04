-- QURANOVA: aksi Admin mengubah akun, menghapus akun, dan menghapus kelas.
-- Semua FK pada public.users / classes / class_groups bersifat NO ACTION,
-- sehingga penghapusan dilakukan berurutan di dalam satu RPC security definer.
begin;

-- 1) Ubah data akun pengelola. Email tidak diubah (terikat Supabase Auth).
create or replace function public.admin_update_account(
  p_user_id bigint,
  p_full_name text,
  p_nim_nip text,
  p_phone text,
  p_gender text,
  p_role text
) returns void
language plpgsql security definer set search_path = public as $$
declare
  v_old public.users;
  v_role public.role_enum := p_role::public.role_enum;
  v_gender public.gender_enum := nullif(p_gender, '')::public.gender_enum;
begin
  if not public.is_admin() then
    raise exception 'Hanya Admin yang dapat mengubah akun.' using errcode = '42501';
  end if;

  select * into v_old from public.users where id = p_user_id;
  if v_old.id is null then
    raise exception 'Akun tidak ditemukan.';
  end if;
  if v_old.role = 'MAHASISWA' then
    raise exception 'Akun mahasiswa dikelola lewat whitelist NIM, bukan di sini.';
  end if;
  if p_full_name is null or btrim(p_full_name) = '' then
    raise exception 'Nama lengkap wajib diisi.';
  end if;
  if v_role in ('PEMENTOR', 'PJ') and v_gender is null then
    raise exception 'Gender wajib dipilih untuk peran %.', v_role;
  end if;

  if v_role <> v_old.role and (
    exists (select 1 from public.classes where dosen_id = p_user_id)
    or exists (
      select 1 from public.class_groups
      where active_mentor_id = p_user_id or pj_user_id = p_user_id
    )
  ) then
    raise exception 'Peran tidak bisa diubah: akun masih terhubung sebagai Dosen/Pementor/PJ di kelas.';
  end if;

  update public.users
  set full_name = btrim(p_full_name),
      nim_nip = nullif(btrim(coalesce(p_nim_nip, '')), ''),
      phone_number = nullif(btrim(coalesce(p_phone, '')), ''),
      gender = v_gender,
      role = v_role,
      updated_at = now()
  where id = p_user_id;
exception
  when unique_violation then
    raise exception 'NIP/NIM sudah dipakai akun lain.';
end $$;

-- 2) Hapus akun pengelola beserta akun loginnya.
--    Akun mahasiswa: tautan whitelist dilepas (NIM tetap ada, kembali belum terdaftar).
--    Akun yang masih dipakai data lain ditolak dengan pesan ramah (23503).
create or replace function public.admin_delete_account(p_user_id bigint) returns void
language plpgsql security definer set search_path = public as $$
declare
  v_old public.users;
  v_uid uuid;
  v_admins integer;
begin
  if not public.is_admin() then
    raise exception 'Hanya Admin yang dapat menghapus akun.' using errcode = '42501';
  end if;

  select * into v_old from public.users where id = p_user_id;
  if v_old.id is null then
    raise exception 'Akun tidak ditemukan.';
  end if;
  if p_user_id = public.current_app_user_id() then
    raise exception 'Tidak bisa menghapus akun yang sedang dipakai.';
  end if;
  if v_old.role = 'ADMIN' then
    select count(*) into v_admins from public.users where role = 'ADMIN';
    if v_admins <= 1 then
      raise exception 'Minimal satu Admin harus tersisa.';
    end if;
  end if;

  v_uid := v_old.auth_user_id;

  if v_old.role = 'MAHASISWA' then
    update public.nim_whitelists
    set is_registered = false,
        registered_user_id = null,
        registered_at = null
    where registered_user_id = p_user_id;
  end if;

  delete from public.users where id = p_user_id;
  if v_uid is not null then
    delete from auth.users where id = v_uid;
  end if;
exception
  when foreign_key_violation then
    raise exception 'Akun masih terhubung dengan data lain (kelas, kelompok, nilai, atau whitelist). Lepaskan keterkaitannya dulu.';
end $$;

-- 3) Hapus kelas beserta seluruh data turunannya, termasuk whitelist NIM kelas itu.
--    p_confirm_code harus sama dengan class_code sebagai pengaman.
create or replace function public.admin_delete_class(p_class_id bigint, p_confirm_code text)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_code text;
  v_groups bigint[];
begin
  if not public.is_admin() then
    raise exception 'Hanya Admin yang dapat menghapus kelas.' using errcode = '42501';
  end if;

  select class_code into v_code from public.classes where id = p_class_id;
  if v_code is null then
    raise exception 'Kelas tidak ditemukan.';
  end if;
  if p_confirm_code is distinct from v_code then
    raise exception 'Kode konfirmasi kelas tidak cocok.';
  end if;

  select coalesce(array_agg(id), '{}'::bigint[]) into v_groups
  from public.class_groups where class_id = p_class_id;

  delete from public.war_bookings where class_group_id = any(v_groups);
  delete from public.attendance_records
    where session_id in (
      select id from public.attendance_sessions where class_group_id = any(v_groups)
    );
  delete from public.attendance_sessions where class_group_id = any(v_groups);
  delete from public.quiz_attempts
    where quiz_id in (select id from public.quizzes where class_group_id = any(v_groups));
  delete from public.quizzes where class_group_id = any(v_groups);
  delete from public.assignment_submissions
    where assignment_id in (select id from public.assignments where class_group_id = any(v_groups));
  delete from public.assignments where class_group_id = any(v_groups);
  delete from public.learning_materials where class_group_id = any(v_groups);
  delete from public.memorization_checklists where class_group_id = any(v_groups);
  delete from public.class_availability where class_group_id = any(v_groups);
  delete from public.student_final_grades
    where class_id = p_class_id or class_group_id = any(v_groups);
  delete from public.nim_whitelists where class_id = p_class_id;
  delete from public.class_groups where class_id = p_class_id;
  delete from public.classes where id = p_class_id;
end $$;

commit;
