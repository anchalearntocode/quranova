-- QURANOVA 0015: sisihkan baris nilai yatim (tanpa tugas & kuis, sisa uji lama).
-- Baris seperti ini menumpang unique index (coalesce(assignment_id,0), coalesce(quiz_id,0), student_id)
-- sehingga bisa menutupi simpan nilai tugas/kuis baru untuk mahasiswa yang sama.
begin;

delete from public.assignment_submissions
where assignment_id is null and quiz_id is null;

notify pgrst, 'reload schema';

commit;
