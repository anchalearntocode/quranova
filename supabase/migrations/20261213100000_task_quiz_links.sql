-- QURANOVA 0013: tugas & kuis berbasis tautan, nilai diisi Pementor.
-- Tugas: dari Pementor, berisi tautan (mis. GForm/bahan), tanpa pengumpulan rangkuman.
-- Kuis: tautan GForm; mahasiswa mengerjakan di luar aplikasi.
-- Nilai tugas & kuis diisi manual oleh Pementor per mahasiswa, lalu Pementor melihat nilai rupa-rupanya.
-- Aman diulang. Data bank soal lama dibiarkan (tidak dipakai lagi).
begin;

-- ---------------------------------------------------------------------------
-- 1) Skema: tugas & kuis dengan tautan dan tenggat.
-- ---------------------------------------------------------------------------
alter table public.assignments
  add column if not exists kind text not null default 'TASK';
alter table public.assignments
  alter column instructions drop not null;
alter table public.assignments
  add constraint assignments_kind_chk check (kind in ('TASK', 'QUIZ')) not valid;
alter table public.assignments validate constraint assignments_kind_chk;

-- Kuis kini tinggal baris di assignments berisi tautan. Kolom waktu lama jadi opsional.
alter table public.quizzes alter column duration_minutes drop not null;
alter table public.quizzes alter column start_time drop not null;
alter table public.quizzes alter column end_time drop not null;

-- Baris nilai per mahasiswa untuk tugas maupun kuis; tanpa pengumpulan.
alter table public.assignment_submissions alter column assignment_id drop not null;
alter table public.assignment_submissions
  alter column version_no drop not null;
alter table public.assignment_submissions alter column version_no drop default;
alter table public.assignment_submissions alter column is_latest drop not null;
alter table public.assignment_submissions alter column is_latest drop default;
alter table public.assignment_submissions
  add column if not exists kind text not null default 'TASK';
alter table public.assignment_submissions
  add column if not exists quiz_id bigint references public.quizzes (id) on delete cascade;
alter table public.assignment_submissions
  drop constraint if exists assignment_submissions_assignment_id_student_id_version_no_key;
create unique index if not exists uniq_grade_submission
  on public.assignment_submissions ((coalesce(assignment_id, 0)), (coalesce(quiz_id, 0)), student_id);

create index if not exists idx_submissions_quiz on public.assignment_submissions (quiz_id, student_id);

-- ---------------------------------------------------------------------------
-- 2) Nilai akhir: skor tugas & kuis manual + Pementor yang mengisi.
-- ---------------------------------------------------------------------------
alter table public.student_final_grades
  add column if not exists assignment_score numeric check (assignment_score between 0 and 100);
alter table public.student_final_grades
  add column if not exists quiz_score numeric check (quiz_score between 0 and 100);
alter table public.student_final_grades
  add column if not exists task_scored_by bigint references public.users (id);
alter table public.student_final_grades
  add column if not exists task_scored_at timestamptz;

create or replace function public.trg_task_score_guard() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    if coalesce(new.assignment_score, new.quiz_score) is not null and new.approval_status <> 'APPROVED' then
      new.task_scored_by := coalesce(new.task_scored_by, public.current_app_user_id());
      new.task_scored_at := coalesce(new.task_scored_at, now());
    end if;
    return new;
  end if;

  if new.assignment_score is distinct from old.assignment_score
     or new.quiz_score is distinct from old.quiz_score then
    if old.approval_status = 'APPROVED' then
      raise exception 'Nilai tugas & kuis sudah disahkan Dosen dan tidak dapat diubah.';
    end if;
    new.task_scored_by := coalesce(public.current_app_user_id(), old.task_scored_by);
    new.task_scored_at := now();
  end if;
  return new;
end $$;

drop trigger if exists trg_task_score_guard on public.student_final_grades;
create trigger trg_task_score_guard before insert or update on public.student_final_grades
  for each row execute function public.trg_task_score_guard();

-- ---------------------------------------------------------------------------
-- 3) Baca: daftar tugas/kuis + nilai per mahasiswa untuk satu kelompok.
-- ---------------------------------------------------------------------------
create or replace function public.list_group_tasks(p_group_id bigint)
returns table (
  kind text,
  id bigint,
  title text,
  description text,
  due_date timestamptz,
  links jsonb,
  meeting smallint,
  created_at timestamptz
)
language plpgsql security definer set search_path = public as $$
begin
  if not public.can_read_group(p_group_id) then
    raise exception 'Tidak punya akses ke kelompok ini.' using errcode = '42501';
  end if;

  return query
  select 'TASK'::text, a.id, a.title::text, coalesce(a.instructions, '')::text, a.due_date,
         coalesce(a.links, '[]'::jsonb), null::smallint, a.created_at
  from public.assignments a
  where a.class_group_id = p_group_id and a.kind = 'TASK'
  union all
  select 'QUIZ'::text, q.id, q.title::text, coalesce(q.description, '')::text,
         nullif(q.end_time, now()), '[]'::jsonb::jsonb, null::smallint, q.created_at
  from public.quizzes q
  where q.class_group_id = p_group_id and q.is_published
  order by created_at desc;
end $$;

create or replace function public.list_task_grades(p_group_id bigint, p_kind text)
returns table (
  student_id bigint,
  task_id bigint,
  score numeric,
  feedback text,
  graded_at timestamptz
)
language plpgsql security definer set search_path = public as $$
begin
  if not public.can_read_group(p_group_id) then
    raise exception 'Tidak punya akses ke kelompok ini.' using errcode = '42501';
  end if;

  return query
  select s.student_id,
         coalesce(s.assignment_id, s.quiz_id) as task_id,
         s.score, s.mentor_feedback, s.graded_at
  from public.assignment_submissions s
  left join public.assignments a on a.id = s.assignment_id
  left join public.quizzes q on q.id = s.quiz_id
  where s.kind = p_kind
    and (a.class_group_id = p_group_id or q.class_group_id = p_group_id);
end $$;

-- ---------------------------------------------------------------------------
-- 4) Tulis: Pementor membuat/menilai/memperbarui tugas & kuis.
-- ---------------------------------------------------------------------------
create or replace function public.is_group_student(p_group_id bigint, p_student_id bigint)
returns boolean
language sql stable security definer set search_path = public as $$
  select exists (
    select 1 from public.nim_whitelists w
    where w.registered_user_id = p_student_id
      and w.assigned_group_id = p_group_id
  )
$$;
create or replace function public.mentor_save_task(
  p_group_id bigint,
  p_title text,
  p_description text,
  p_links jsonb,
  p_due_date timestamptz,
  p_task_id bigint default null
) returns bigint
language plpgsql security definer set search_path = public as $$
declare
  v_uid bigint := public.current_app_user_id();
  v_id bigint;
begin
  if not public.can_manage_group(p_group_id) then
    raise exception 'Hanya Pementor kelompok ini yang dapat membuat tugas.' using errcode = '42501';
  end if;
  if coalesce(trim(p_title), '') = '' then raise exception 'Judul tugas wajib diisi.'; end if;

  if p_task_id is null then
    insert into public.assignments (
      class_group_id, mentor_id, title, instructions, submission_type, due_date, links, kind
    ) values (
      p_group_id, v_uid, trim(p_title), coalesce(p_description, ''), 'BOTH',
      p_due_date, coalesce(p_links, '[]'::jsonb), 'TASK'
    ) returning id into v_id;
  else
    update public.assignments
    set title = trim(p_title),
        instructions = coalesce(p_description, ''),
        due_date = p_due_date,
        links = coalesce(p_links, '[]'::jsonb)
    where id = p_task_id and class_group_id = p_group_id and kind = 'TASK'
    returning id into v_id;
    if v_id is null then raise exception 'Tugas tidak ditemukan.'; end if;
  end if;
  return v_id;
end $$;

create or replace function public.mentor_save_quiz(
  p_group_id bigint,
  p_title text,
  p_description text,
  p_link text,
  p_due_date timestamptz,
  p_quiz_id bigint default null
) returns bigint
language plpgsql security definer set search_path = public as $$
declare
  v_uid bigint := public.current_app_user_id();
  v_id bigint;
begin
  if not public.can_manage_group(p_group_id) then
    raise exception 'Hanya Pementor kelompok ini yang dapat membuat kuis.' using errcode = '42501';
  end if;
  if coalesce(trim(p_title), '') = '' then raise exception 'Judul kuis wajib diisi.'; end if;
  if coalesce(trim(p_link), '') = '' then raise exception 'Tautan kuis (Google Form) wajib diisi.'; end if;

  if p_quiz_id is null then
    insert into public.quizzes (
      class_group_id, created_by_user_id, title, description, duration_minutes, start_time, end_time, is_published
    ) values (
      p_group_id, v_uid, trim(p_title), trim(p_link), 1, coalesce(p_due_date, now()), coalesce(p_due_date, now()), true
    ) returning id into v_id;
  else
    update public.quizzes
    set title = trim(p_title),
        description = trim(p_link),
        end_time = coalesce(p_due_date, end_time)
    where id = p_quiz_id and class_group_id = p_group_id
    returning id into v_id;
    if v_id is null then raise exception 'Kuis tidak ditemukan.'; end if;
  end if;
  return v_id;
end $$;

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

  -- Simpan rata-rata tugas & kuis terbaru ke nilai akhir (ditahan bila sudah disahkan).
  insert into public.student_final_grades (student_id, class_id, class_group_id, assignment_score, quiz_score)
  select s.student_id,
         g.class_id,
         p_group_id,
         avg(case when s.kind = 'TASK' then s.score end),
         avg(case when s.kind = 'QUIZ' then s.score end)
  from public.assignment_submissions s
  join public.class_groups g on g.id = p_group_id
  join public.nim_whitelists w on w.registered_user_id = s.student_id and w.assigned_group_id = p_group_id
  left join public.assignments a on a.id = s.assignment_id
  left join public.quizzes q on q.id = s.quiz_id
  where s.student_id = p_student_id
    and s.score is not null
    and (a.class_group_id = p_group_id or q.class_group_id = p_group_id)
  group by s.student_id, g.class_id
  on conflict (student_id) do update
  set assignment_score = excluded.assignment_score,
      quiz_score = excluded.quiz_score,
      updated_at = now()
  where public.student_final_grades.approval_status <> 'APPROVED';
end $$;

revoke execute on function public.list_group_tasks(bigint) from public;
revoke execute on function public.list_task_grades(bigint, text) from public;
revoke execute on function public.mentor_save_task(bigint, text, text, jsonb, timestamptz, bigint) from public;
revoke execute on function public.mentor_save_quiz(bigint, text, text, text, timestamptz, bigint) from public;
revoke execute on function public.mentor_save_task_grade(bigint, text, bigint, bigint, numeric, text) from public;

grant execute on function public.list_group_tasks(bigint) to authenticated;
grant execute on function public.list_task_grades(bigint, text) to authenticated;
grant execute on function public.mentor_save_task(bigint, text, text, jsonb, timestamptz, bigint) to authenticated;
grant execute on function public.mentor_save_quiz(bigint, text, text, text, timestamptz, bigint) to authenticated;
grant execute on function public.mentor_save_task_grade(bigint, text, bigint, bigint, numeric, text) to authenticated;

notify pgrst, 'reload schema';

commit;
