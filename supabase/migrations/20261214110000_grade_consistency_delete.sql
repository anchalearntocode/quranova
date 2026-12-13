-- QURANOVA 0016: satu sumber hitung nilai + hapus tugas/kuis yang menghitung ulang.
-- Menjawab QA-03 (hapus tugas/kuis tidak menghitung ulang) dan QA-04 (angka UI
-- berbeda dari tabel student_final_grades), serta QA-09 (RPC hapus belum ada di repo).
-- Formula di sini harus identik dengan Models.kt Progress.recommended():
--   attendance% * bobot + rata tugas * bobot + rata kuis * bobot
--   + (surah lulus / 25) * bobot + nilai mentoring * bobot, lalu kontribusi SIAKAD.
begin;

-- 1) Hitung ulang seluruh komponen nilai satu mahasiswa dari tabel sumber.
create or replace function public.recalc_student_grade(p_student_id bigint)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_group bigint;
  v_class bigint;
  v_w record;
  v_held int;
  v_hadir int;
  v_task_done int;
  v_avg_task numeric;
  v_quiz_done int;
  v_avg_quiz numeric;
  v_passed int;
  v_avg_mem numeric;
  v_total_surah int;
  v_att_pct numeric;
  v_mem_pct numeric;
  v_mentor numeric;
  v_system numeric;
  v_siakad numeric;
  v_eligible boolean;
begin
  select w.assigned_group_id, coalesce(w.class_id, g.class_id)
    into v_group, v_class
  from public.nim_whitelists w
  join public.class_groups g on g.id = w.assigned_group_id
  where w.registered_user_id = p_student_id
    and w.assigned_group_id is not null
  limit 1;
  if v_group is null then
    return;
  end if;

  select * into v_w
  from public.grade_weights
  where is_current
  order by config_version desc
  limit 1;
  if v_w is null then
    select * into v_w from public.grade_weights order by config_version desc limit 1;
  end if;

  -- Presensi: sama dengan UI (HADIR dibagi pertemuan yang sudah punya catatan).
  select count(*) filter (where r.status::text = 'HADIR'),
         count(*) filter (where r.status::text <> 'BELUM')
    into v_hadir, v_held
  from public.attendance_records r
  join public.attendance_sessions s on s.id = r.session_id
  where s.class_group_id = v_group
    and r.student_id = p_student_id;

  -- Tugas dan kuis dinilai Pementor (score tidak null).
  select count(*), avg(s.score)
    into v_task_done, v_avg_task
  from public.assignment_submissions s
  join public.assignments a on a.id = s.assignment_id
  where a.class_group_id = v_group
    and s.student_id = p_student_id
    and s.score is not null;

  select count(*), avg(s.score)
    into v_quiz_done, v_avg_quiz
  from public.assignment_submissions s
  join public.quizzes q on q.id = s.quiz_id
  where q.class_group_id = v_group
    and s.student_id = p_student_id
    and s.score is not null;

  -- Hafalan: jumlah surah LULUS dari total surah wajib (UI memakai 25).
  select count(*), avg(m.mentor_score)
    into v_passed, v_avg_mem
  from public.memorization_checklists m
  where m.class_group_id = v_group
    and m.student_id = p_student_id
    and m.is_passed;

  select greatest(count(*), 1) into v_total_surah
  from public.surah_catalog
  where is_mandatory_25;

  v_att_pct := case when coalesce(v_held, 0) = 0 then 0
                    else coalesce(v_hadir, 0) * 100.0 / v_held end;
  v_mem_pct := least(coalesce(v_passed, 0), v_total_surah) * 100.0 / v_total_surah;

  v_mentor := coalesce((
    select mentor_progress_score from public.student_final_grades
    where student_id = p_student_id
  ), 0);

  v_system := round((
      v_att_pct * v_w.weight_attendance / 100.0
    + coalesce(v_avg_task, 0) * v_w.weight_assignment / 100.0
    + coalesce(v_avg_quiz, 0) * v_w.weight_quiz / 100.0
    + v_mem_pct * v_w.weight_memorization / 100.0
    + v_mentor * v_w.weight_mentor_progress / 100.0
  )::numeric, 2);

  v_siakad := round(v_system * v_w.mentoring_siakad_percentage / 100.0, 2);
  v_eligible := coalesce(v_passed, 0) >= v_w.min_surah_for_grade_a
    and v_mentor >= 60
    and v_system >= 85;

  insert into public.student_final_grades (
    student_id, class_id, class_group_id,
    meetings_attended_count, attendance_pct,
    tasks_completed_count, avg_assignment_score,
    quizzes_completed_count, avg_quiz_score,
    mandatory_surah_completed, memorization_completion_pct, avg_memorization_score,
    mentor_progress_score, system_recommended_score, dosen_formula_score,
    siakad_20pct_contribution, is_eligible_for_grade_a, applied_weight_version,
    assignment_score, quiz_score
  ) values (
    p_student_id, v_class, v_group,
    least(coalesce(v_hadir, 0), 16), round(v_att_pct, 2),
    coalesce(v_task_done, 0), round(coalesce(v_avg_task, 0), 2),
    coalesce(v_quiz_done, 0), round(coalesce(v_avg_quiz, 0), 2),
    least(coalesce(v_passed, 0), 25), round(v_mem_pct, 2), round(coalesce(v_avg_mem, 0), 2),
    v_mentor, v_system, v_system,
    v_siakad, v_eligible, v_w.config_version,
    round(coalesce(v_avg_task, 0), 2), round(coalesce(v_avg_quiz, 0), 2)
  )
  on conflict (student_id) do update set
    class_id = excluded.class_id,
    class_group_id = excluded.class_group_id,
    meetings_attended_count = excluded.meetings_attended_count,
    attendance_pct = excluded.attendance_pct,
    tasks_completed_count = excluded.tasks_completed_count,
    avg_assignment_score = excluded.avg_assignment_score,
    quizzes_completed_count = excluded.quizzes_completed_count,
    avg_quiz_score = excluded.avg_quiz_score,
    mandatory_surah_completed = excluded.mandatory_surah_completed,
    memorization_completion_pct = excluded.memorization_completion_pct,
    avg_memorization_score = excluded.avg_memorization_score,
    system_recommended_score = excluded.system_recommended_score,
    dosen_formula_score = excluded.dosen_formula_score,
    siakad_20pct_contribution = excluded.siakad_20pct_contribution,
    is_eligible_for_grade_a = excluded.is_eligible_for_grade_a,
    applied_weight_version = excluded.applied_weight_version,
    assignment_score = excluded.assignment_score,
    quiz_score = excluded.quiz_score,
    updated_at = now()
  where public.student_final_grades.approval_status <> 'APPROVED';
end $$;

-- 2) Hitung ulang satu kelompok (semua mahasiswa terdaftar).
create or replace function public.recalc_group_grades_internal(p_group_id bigint)
returns void
language plpgsql security definer set search_path = public as $$
declare
  r record;
begin
  for r in
    select w.registered_user_id as sid
    from public.nim_whitelists w
    where w.assigned_group_id = p_group_id
      and w.registered_user_id is not null
  loop
    perform public.recalc_student_grade(r.sid);
  end loop;
end $$;

-- 3) Dipakai Pementor/Dosen/Admin untuk memaksa sinkron ulang satu kelompok.
create or replace function public.recalc_group_grades(p_group_id bigint)
returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.can_manage_group(p_group_id) then
    raise exception 'Hanya Pementor/Dosen kelompok ini yang dapat menghitung ulang nilai.'
      using errcode = '42501';
  end if;
  perform public.recalc_group_grades_internal(p_group_id);
end $$;

-- 4) Semua perubahan data sumber langsung memperbarui nilai resmi.
create or replace function public.trg_recalc_grade_row()
returns trigger
language plpgsql security definer set search_path = public as $$
declare
  v_student bigint;
begin
  if tg_op = 'DELETE' then
    v_student := old.student_id;
  else
    v_student := new.student_id;
  end if;
  perform public.recalc_student_grade(v_student);
  return null;
end $$;

drop trigger if exists trg_recalc_attendance on public.attendance_records;
create trigger trg_recalc_attendance
  after insert or update or delete on public.attendance_records
  for each row execute function public.trg_recalc_grade_row();

drop trigger if exists trg_recalc_submission on public.assignment_submissions;
create trigger trg_recalc_submission
  after insert or update or delete on public.assignment_submissions
  for each row execute function public.trg_recalc_grade_row();

drop trigger if exists trg_recalc_memorization on public.memorization_checklists;
create trigger trg_recalc_memorization
  after insert or update or delete on public.memorization_checklists
  for each row execute function public.trg_recalc_grade_row();

create or replace function public.trg_recalc_mentor_score()
returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    perform public.recalc_student_grade(new.student_id);
  elsif new.mentor_progress_score is distinct from old.mentor_progress_score then
    perform public.recalc_student_grade(new.student_id);
  end if;
  return null;
end $$;

drop trigger if exists trg_recalc_mentor_score on public.student_final_grades;
create trigger trg_recalc_mentor_score
  after insert or update on public.student_final_grades
  for each row execute function public.trg_recalc_mentor_score();

-- Bobot baru dari Admin langsung berlaku ke seluruh kelompok.
create or replace function public.trg_recalc_weights()
returns trigger
language plpgsql security definer set search_path = public as $$
declare
  g record;
begin
  if new.is_current then
    for g in select id from public.class_groups loop
      perform public.recalc_group_grades_internal(g.id);
    end loop;
  end if;
  return null;
end $$;

drop trigger if exists trg_recalc_weights on public.grade_weights;
create trigger trg_recalc_weights
  after insert on public.grade_weights
  for each row execute function public.trg_recalc_weights();

-- 5) Nilai tugas/kuis: pakai satu fungsi hitung yang sama.
create or replace function public.mentor_save_task_grade(
  p_group_id bigint,
  p_kind text,
  p_task_id bigint,
  p_student_id bigint,
  p_score numeric,
  p_feedback text default null
) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.can_manage_group(p_group_id) then
    raise exception 'Hanya Pementor kelompok ini yang dapat menilai.' using errcode = '42501';
  end if;
  if p_kind not in ('TASK', 'QUIZ') then raise exception 'Jenis tidak dikenal.'; end if;
  if not public.is_group_student(p_group_id, p_student_id) then
    raise exception 'Mahasiswa bukan anggota kelompok ini.';
  end if;

  insert into public.assignment_submissions (
    assignment_id, quiz_id, kind, student_id, version_no, is_latest, score, mentor_feedback,
    graded_by_mentor_id, graded_at
  ) values (
    case when p_kind = 'TASK' then p_task_id end,
    case when p_kind = 'QUIZ' then p_task_id end,
    p_kind, p_student_id, null, null, p_score, nullif(trim(coalesce(p_feedback, '')), ''),
    public.current_app_user_id(), now()
  )
  on conflict (coalesce(assignment_id, 0), coalesce(quiz_id, 0), student_id) do update
  set score = excluded.score,
      mentor_feedback = excluded.mentor_feedback,
      graded_by_mentor_id = public.current_app_user_id(),
      graded_at = now();

  perform public.recalc_student_grade(p_student_id);
end $$;

-- 6) RPC hapus tugas/kuis (sebelumnya hanya ada di DB live) + hitung ulang.
drop function if exists public.mentor_delete_task(bigint, bigint);
create function public.mentor_delete_task(p_group_id bigint, p_task_id bigint)
returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.can_manage_group(p_group_id) then
    raise exception 'Hanya Pementor kelompok ini yang dapat menghapus tugas.'
      using errcode = '42501';
  end if;

  delete from public.assignments
  where id = p_task_id
    and class_group_id = p_group_id
    and kind = 'TASK';
  if not found then
    raise exception 'Tugas tidak ditemukan pada kelompok ini.';
  end if;

  perform public.recalc_group_grades_internal(p_group_id);
end $$;

drop function if exists public.mentor_delete_quiz(bigint, bigint);
create function public.mentor_delete_quiz(p_group_id bigint, p_quiz_id bigint)
returns void
language plpgsql security definer set search_path = public as $$
begin
  if not public.can_manage_group(p_group_id) then
    raise exception 'Hanya Pementor kelompok ini yang dapat menghapus kuis.'
      using errcode = '42501';
  end if;

  delete from public.quizzes
  where id = p_quiz_id
    and class_group_id = p_group_id;
  if not found then
    raise exception 'Kuis tidak ditemukan pada kelompok ini.';
  end if;

  perform public.recalc_group_grades_internal(p_group_id);
end $$;

revoke execute on function public.recalc_student_grade(bigint) from public;
revoke execute on function public.recalc_group_grades_internal(bigint) from public;
revoke execute on function public.recalc_group_grades(bigint) from public;
revoke execute on function public.mentor_delete_task(bigint, bigint) from public;
revoke execute on function public.mentor_delete_quiz(bigint, bigint) from public;
grant execute on function public.recalc_group_grades(bigint) to authenticated;
grant execute on function public.mentor_delete_task(bigint, bigint) to authenticated;
grant execute on function public.mentor_delete_quiz(bigint, bigint) to authenticated;

-- 7) Backfill: isi ulang seluruh baris yang masih nol.
do $$
declare
  g record;
begin
  for g in select id from public.class_groups loop
    perform public.recalc_group_grades_internal(g.id);
  end loop;
end $$;

notify pgrst, 'reload schema';

commit;