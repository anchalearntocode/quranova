-- QURANOVA TAHAP A: kolom tautan (Google Form, dll.) pada tugas.
-- Mendukung banyak link (0, 1, atau lebih) via jsonb.
-- Aman diulang (idempotent). Tidak menyentuh data lama.
-- attachment_url dan link_url (manual di Supabase) dibuat di sini agar repo cocok
-- dengan database berjalan; keduanya TIDAK diubah dan TIDAK diisi datanya.
begin;

alter table public.assignments
  add column if not exists links jsonb not null default '[]'::jsonb;

alter table public.assignments
  add column if not exists attachment_url text;

alter table public.assignments
  add column if not exists link_url text;

commit;

notify pgrst, 'reload schema';
