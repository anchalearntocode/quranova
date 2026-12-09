-- QURANOVA 0016: mahasiswa bebas menyetor hafalan tanpa menunggu Pementor.
-- Sebelumnya trg_mem_guard menolak setoran jika class_groups.active_mentor_id kosong
-- (hanya terisi lewat War Booking PJ) dan menolak setoran baru selama masih ada satu
-- setoran menunggu review. Kedua syarat itu dihapus: mahasiswa boleh menyetor surah
-- mana pun kapan saja, dan tetap boleh menyetor surah lain setelah dinilai Pementor.
begin;

create or replace function public.trg_mem_guard() returns trigger
language plpgsql security definer set search_path = public as $$
declare
  v_group public.class_groups;
begin
  -- Hanya jalur mahasiswa pemilik yang dijaga; jalur Pementor/Dosen lewat apa adanya.
  if new.student_id is distinct from public.current_app_user_id() then
    return new;
  end if;

  if new.video_storage_path is null or new.video_storage_path = '' then
    raise exception 'Berkas video hafalan wajib diunggah.';
  end if;

  select g.* into v_group
  from public.nim_whitelists w
  join public.class_groups g on g.id = w.assigned_group_id
  where w.registered_user_id = new.student_id
  limit 1;

  if v_group.id is null then raise exception 'Kamu belum terdaftar pada kelompok mentoring.'; end if;

  if tg_op = 'UPDATE' and old.is_passed then raise exception 'Surah ini sudah lulus.'; end if;
  if exists (
    select 1 from public.memorization_checklists m
    where m.student_id = new.student_id and m.surah_id = new.surah_id and m.is_passed
  ) then
    raise exception 'Surah ini sudah lulus.';
  end if;

  new.class_group_id := v_group.id;
  new.status := 'MENUNGGU_REVIEW';
  new.is_passed := false;
  new.mentor_score := null;
  new.mentor_notes := null;
  new.verified_by_mentor_id := null;
  new.verified_at := null;
  new.reviewed_at := null;
  new.submitted_at := now();
  return new;
end $$;

commit;
