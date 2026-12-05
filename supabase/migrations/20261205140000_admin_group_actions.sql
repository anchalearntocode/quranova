-- QURANOVA: aksi Admin mengubah dan menghapus kelompok bimbingan.
-- Semua FK turunan class_groups bersifat NO ACTION, sehingga penghapusan
-- dilakukan berurutan di dalam satu RPC security definer.
-- Gender kelompok tidak diubah lewat edit untuk menjaga konsistensi whitelist.
begin;

-- 1) Ubah nama, target pertemuan, dan status gabungan sebuah kelompok.
create or replace function public.admin_update_group(
  p_group_id bigint,
  p_group_name text,
  p_target_meetings integer,
  p_combined boolean
) returns void
language plpgsql security definer set search_path = public as $$
declare
  v_group public.class_groups;
begin
  if not public.is_admin() then
    raise exception 'Hanya Admin yang dapat mengubah kelompok.' using errcode = '42501';
  end if;

  select * into v_group from public.class_groups where id = p_group_id;
  if v_group.id is null then
    raise exception 'Kelompok tidak ditemukan.';
  end if;
  if p_group_name is null or btrim(p_group_name) = '' then
    raise exception 'Nama kelompok wajib diisi.';
  end if;
  if p_target_meetings is null or p_target_meetings <= 0 then
    raise exception 'Target pertemuan harus lebih dari 0.';
  end if;

  update public.class_groups
  set group_name = btrim(p_group_name),
      target_meetings = p_target_meetings,
      is_combined_group = coalesce(p_combined, false),
      updated_at = now()
  where id = p_group_id;
exception
  when unique_violation then
    raise exception 'Nama kelompok bentrok dengan data lain.';
end $$;

-- 2) Hapus satu kelompok beserta data turunannya.
--    Mahasiswa pada whitelist kelompok ini dilepas (assigned_group_id = null)
--    sehingga tetap terdaftar di kelas tetapi perlu ditugaskan ulang.
create or replace function public.admin_delete_group(p_group_id bigint)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_group public.class_groups;
begin
  if not public.is_admin() then
    raise exception 'Hanya Admin yang dapat menghapus kelompok.' using errcode = '42501';
  end if;

  select * into v_group from public.class_groups where id = p_group_id;
  if v_group.id is null then
    raise exception 'Kelompok tidak ditemukan.';
  end if;

  delete from public.war_bookings where class_group_id = p_group_id;
  delete from public.attendance_records
    where session_id in (
      select id from public.attendance_sessions where class_group_id = p_group_id
    );
  delete from public.attendance_sessions where class_group_id = p_group_id;
  delete from public.quiz_attempts
    where quiz_id in (select id from public.quizzes where class_group_id = p_group_id);
  delete from public.quizzes where class_group_id = p_group_id;
  delete from public.assignment_submissions
    where assignment_id in (select id from public.assignments where class_group_id = p_group_id);
  delete from public.assignments where class_group_id = p_group_id;
  delete from public.learning_materials where class_group_id = p_group_id;
  delete from public.memorization_checklists where class_group_id = p_group_id;
  delete from public.class_availability where class_group_id = p_group_id;
  delete from public.student_final_grades where class_group_id = p_group_id;

  update public.nim_whitelists
  set assigned_group_id = null,
      is_pj_designated = false
  where assigned_group_id = p_group_id;

  delete from public.class_groups where id = p_group_id;
end $$;

revoke execute on function public.admin_update_group(bigint, text, integer, boolean) from anon;
revoke execute on function public.admin_delete_group(bigint) from anon;
grant execute on function public.admin_update_group(bigint, text, integer, boolean) to authenticated;
grant execute on function public.admin_delete_group(bigint) to authenticated;

commit;
