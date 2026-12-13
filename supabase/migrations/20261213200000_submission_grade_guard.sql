-- QURANOVA 0014: tutup celah nilai tugas & kuis.
-- Mahasiswa hanya boleh menulis kolom pengumpulan (rangkuman/berkas/status), bukan score/feedback/pelaku nilai.
-- Nilai final selalu diisi Pementor lewat RPC mentor_save_task_grade (security definer).
begin;

create or replace function public.group_of_task(p_kind text, p_assignment bigint, p_quiz bigint)
returns bigint language sql stable security definer set search_path = public as $$
  select case when p_kind = 'QUIZ' then q.class_group_id else a.class_group_id end
  from (select 1) x
  left join public.assignments a on a.id = p_assignment
  left join public.quizzes q on q.id = p_quiz
$$;

drop policy if exists submissions_select on public.assignment_submissions;
create policy submissions_select on public.assignment_submissions
  for select to authenticated
  using (
    student_id = public.current_app_user_id()
    or public.can_manage_group(public.group_of_task(kind, assignment_id, quiz_id))
  );

drop policy if exists submissions_insert on public.assignment_submissions;
create policy submissions_insert on public.assignment_submissions
  for insert to authenticated
  with check (
    student_id = public.current_app_user_id()
    and public.is_group_member(public.group_of_task(kind, assignment_id, quiz_id))
    and score is null
    and mentor_feedback is null
    and graded_by_mentor_id is null
    and graded_at is null
  );

drop policy if exists submissions_update on public.assignment_submissions;
create policy submissions_update on public.assignment_submissions
  for update to authenticated
  using (
    public.can_manage_group(public.group_of_task(kind, assignment_id, quiz_id))
    or (
      student_id = public.current_app_user_id()
      and public.is_group_member(public.group_of_task(kind, assignment_id, quiz_id))
    )
  )
  with check (
    public.can_manage_group(public.group_of_task(kind, assignment_id, quiz_id))
    or (
      student_id = public.current_app_user_id()
      and public.is_group_member(public.group_of_task(kind, assignment_id, quiz_id))
      and score is null
      and mentor_feedback is null
      and graded_by_mentor_id is null
      and graded_at is null
    )
  );

notify pgrst, 'reload schema';

commit;
