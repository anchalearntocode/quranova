-- QURANOVA 0015: mahasiswa mengumpulkan hasil tugas (berkas opsional + komentar).
-- Tugas tetap bisa diberi nilai tanpa pengumpulan; pengumpulan hanya bukti tambahan untuk Pementor.
-- Aman diulang.
begin;

alter table public.assignment_submissions
  add column if not exists submitted_by_user_id bigint references public.users (id);

-- Pastikan bucket submission menerima berkas tugas; URL publik cukup karena hanya
-- berkas hasil kerja mahasiswa yang diunggah.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'submissions', 'submissions', true, 52428800,
  array['application/pdf','image/png','image/jpeg','image/webp','text/plain',
        'application/msword',
        'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
        'application/vnd.ms-powerpoint',
        'application/vnd.openxmlformats-officedocument.presentationml.presentation',
        'application/vnd.ms-excel',
        'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
        'application/zip']
)
on conflict (id) do update
  set public = excluded.public,
      file_size_limit = excluded.file_size_limit,
      allowed_mime_types = excluded.allowed_mime_types;

-- Mahasiswa mengirim komentar + berkas opsional. Bila baris nilai sudah ada,
-- hanya kolom pengumpulan yang berubah; score/feedback/pelaku nilai tidak disentuh.
create or replace function public.student_save_submission(
  p_assignment_id bigint,
  p_summary text,
  p_file_url text default null
) returns void
language plpgsql security definer set search_path = public as $$
declare
  v_uid bigint := public.current_app_user_id();
  v_group bigint;
begin
  select a.class_group_id into v_group
  from public.assignments a
  where a.id = p_assignment_id and a.kind = 'TASK';
  if v_group is null then raise exception 'Tugas tidak ditemukan.' using errcode = 'P0002'; end if;
  if not public.is_group_member(v_group) then
    raise exception 'Anda bukan anggota kelompok tugas ini.' using errcode = '42501';
  end if;
  if coalesce(trim(p_summary), '') = '' and coalesce(trim(p_file_url), '') = '' then
    raise exception 'Isi komentar atau lampirkan berkas.';
  end if;

  insert into public.assignment_submissions (
    assignment_id, quiz_id, kind, student_id, version_no, is_latest,
    summary_text, file_storage_url, submitted_at, submitted_by_user_id
  ) values (
    p_assignment_id, null, 'TASK', v_uid, null, null,
    nullif(trim(coalesce(p_summary, '')), ''), nullif(trim(coalesce(p_file_url, '')), ''),
    now(), v_uid
  )
  on conflict (coalesce(assignment_id, 0), coalesce(quiz_id, 0), student_id) do update
  set summary_text = coalesce(nullif(trim(coalesce(excluded.summary_text, '')), ''),
                              public.assignment_submissions.summary_text),
      file_storage_url = coalesce(nullif(trim(coalesce(excluded.file_storage_url, '')), ''),
                                  public.assignment_submissions.file_storage_url),
      submitted_at = now(),
      submitted_by_user_id = v_uid;
end $$;

revoke execute on function public.student_save_submission(bigint, text, text) from public;
grant execute on function public.student_save_submission(bigint, text, text) to authenticated;

notify pgrst, 'reload schema';

commit;
