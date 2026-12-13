-- QURANOVA 0021: relasi Pementor berkelanjutan.
-- Menggantikan model war booking per pekan dengan:
--   * tawaran jadwal tetap Pementor (maks 3 per semester),
--   * relasi kelas-Pementor yang berlaku sampai akhir semester,
--   * sesi pertemuan mingguan yang dibuat otomatis dari hari/jam relasi.
-- Data slot/booking lama direset sesuai keputusan pemilik produk (semuanya data simulasi).
-- Aman diulang.

begin;

-- Guard war booking lama pada class_groups menolak perubahan active_mentor_id
-- kecuali sesi ditandai. Relasi semester adalah penggantinya, jadi tandai sah.
set local quranova.allow_mentor_change = 'on';

-- ---------------------------------------------------------------------------
-- 1) Semester mentoring.
-- ---------------------------------------------------------------------------
create table if not exists public.mentoring_terms (
  id bigint generated always as identity primary key,
  name text not null,
  start_date date not null,
  end_date date not null,
  is_active boolean not null default false,
  created_at timestamptz not null default now(),
  constraint mentoring_terms_range check (end_date > start_date)
);

create unique index if not exists uniq_active_mentoring_term
  on public.mentoring_terms (is_active) where is_active;

-- ---------------------------------------------------------------------------
-- 2) Tawaran jadwal Pementor: pola berulang (hari + jam), bukan tanggal.
-- ---------------------------------------------------------------------------
create table if not exists public.mentor_offerings (
  id bigint generated always as identity primary key,
  term_id bigint not null references public.mentoring_terms (id) on delete cascade,
  mentor_id bigint not null references public.users (id) on delete cascade,
  gender public.gender_enum not null,
  day_of_week smallint not null check (day_of_week between 1 and 7),
  start_time time not null,
  end_time time not null,
  is_subuh_session boolean not null default false,
  status text not null default 'OPEN' check (status in ('OPEN', 'TAKEN', 'WITHDRAWN')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint mentor_offerings_range check (end_time > start_time)
);

-- Slot yang ditarik boleh dibuka lagi pada hari/jam yang sama.
create unique index if not exists uniq_offerings_slot
  on public.mentor_offerings (mentor_id, term_id, day_of_week, start_time)
  where status <> 'WITHDRAWN';

create or replace function public.trg_offering_limit() returns trigger
language plpgsql security definer set search_path = public as $$
declare
  v_count int;
begin
  if new.status in ('OPEN', 'TAKEN') then
    select count(*) into v_count
    from public.mentor_offerings
    where mentor_id = new.mentor_id
      and term_id = new.term_id
      and status in ('OPEN', 'TAKEN')
      and id <> coalesce(new.id, 0);
    if v_count >= 3 then
      raise exception 'Maksimal tiga tawaran jadwal aktif per Pementor setiap semester.';
    end if;
  end if;
  return new;
end $$;

drop trigger if exists trg_offering_limit on public.mentor_offerings;
create trigger trg_offering_limit before insert or update of status, mentor_id, term_id
  on public.mentor_offerings for each row execute function public.trg_offering_limit();

drop trigger if exists trg_touch_mentor_offerings on public.mentor_offerings;
create trigger trg_touch_mentor_offerings before update on public.mentor_offerings
  for each row execute function public.touch_updated_at();

-- ---------------------------------------------------------------------------
-- 3) Relasi kelas-Pementor.
-- ---------------------------------------------------------------------------
create table if not exists public.mentoring_assignments (
  id bigint generated always as identity primary key,
  term_id bigint not null references public.mentoring_terms (id),
  class_id bigint not null references public.classes (id),
  class_group_id bigint not null references public.class_groups (id) on delete cascade,
  offering_id bigint not null references public.mentor_offerings (id),
  mentor_id bigint not null references public.users (id),
  started_at date not null default current_date,
  ended_at date,
  status text not null default 'ACTIVE' check (status in ('ACTIVE', 'ENDED')),
  end_reason text,
  ended_by_user_id bigint references public.users (id),
  created_at timestamptz not null default now()
);

create unique index if not exists uniq_active_assignment_group
  on public.mentoring_assignments (class_group_id) where status = 'ACTIVE';
create unique index if not exists uniq_active_assignment_offering
  on public.mentoring_assignments (offering_id) where status = 'ACTIVE';
create index if not exists idx_assignments_mentor
  on public.mentoring_assignments (mentor_id, status);

-- ---------------------------------------------------------------------------
-- 4) RLS: baca saja. Semua penulisan lewat RPC security definer.
-- ---------------------------------------------------------------------------
alter table public.mentoring_terms enable row level security;
alter table public.mentor_offerings enable row level security;
alter table public.mentoring_assignments enable row level security;

revoke all on public.mentoring_terms from anon, authenticated;
revoke all on public.mentor_offerings from anon, authenticated;
revoke all on public.mentoring_assignments from anon, authenticated;

grant select on public.mentoring_terms to authenticated;
grant select on public.mentor_offerings to authenticated;
grant select on public.mentoring_assignments to authenticated;

drop policy if exists terms_select on public.mentoring_terms;
create policy terms_select on public.mentoring_terms for select to authenticated
  using (true);

drop policy if exists offerings_select on public.mentor_offerings;
create policy offerings_select on public.mentor_offerings for select to authenticated
  using (true);

drop policy if exists assignments_select on public.mentoring_assignments;
create policy assignments_select on public.mentoring_assignments for select to authenticated
  using (
    mentor_id = public.current_app_user_id()
    or public.can_read_group(class_group_id)
    or public.is_admin()
  );

-- ---------------------------------------------------------------------------
-- 5) Fungsi bantu.
-- ---------------------------------------------------------------------------
create or replace function public.close_expired_assignments() returns void
language plpgsql security definer set search_path = public as $$
begin
  perform set_config('quranova.allow_mentor_change', 'on', true);

  update public.mentoring_assignments a
     set status = 'ENDED',
         ended_at = t.end_date,
         end_reason = coalesce(a.end_reason, 'Akhir semester')
    from public.mentoring_terms t
   where a.term_id = t.id
     and a.status = 'ACTIVE'
     and t.end_date < current_date;

  update public.mentor_offerings o
     set status = 'OPEN', updated_at = now()
   where o.status = 'TAKEN'
     and not exists (
       select 1 from public.mentoring_assignments a
       where a.offering_id = o.id and a.status = 'ACTIVE'
     );

  update public.class_groups g
     set active_mentor_id = null, updated_at = now()
   where g.active_mentor_id is not null
     and exists (
       select 1 from public.mentoring_assignments a
       where a.class_group_id = g.id
     )
     and not exists (
       select 1 from public.mentoring_assignments a
       where a.class_group_id = g.id and a.status = 'ACTIVE'
     );
end $$;

create or replace function public.generate_sessions_for_assignment(p_assignment_id bigint)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_a public.mentoring_assignments;
  v_o public.mentor_offerings;
  v_t public.mentoring_terms;
  v_target int;
  v_next int;
  v_meeting int;
  v_date date;
begin
  select * into v_a from public.mentoring_assignments where id = p_assignment_id;
  if v_a.id is null then return; end if;
  select * into v_o from public.mentor_offerings where id = v_a.offering_id;
  select * into v_t from public.mentoring_terms where id = v_a.term_id;
  if v_o.id is null or v_t.id is null then return; end if;

  select coalesce(target_meetings, 16) into v_target
    from public.class_groups where id = v_a.class_group_id;
  v_target := least(coalesce(v_target, 16), 16);

  select coalesce(max(meeting_number), 0) into v_next
    from public.attendance_sessions
   where class_group_id = v_a.class_group_id;

  v_date := greatest(current_date, v_a.started_at);
  v_date := v_date + ((v_o.day_of_week - extract(isodow from v_date)::int + 7) % 7);

  v_meeting := v_next + 1;
  while v_meeting <= v_target and v_date <= v_t.end_date loop
    insert into public.attendance_sessions (
      class_group_id, mentor_id, meeting_number, session_date, topic
    ) values (
      v_a.class_group_id, v_a.mentor_id, v_meeting, v_date, 'Bimbingan rutin'
    )
    on conflict (class_group_id, meeting_number) do nothing;
    v_meeting := v_meeting + 1;
    v_date := v_date + 7;
  end loop;
end $$;

-- ---------------------------------------------------------------------------
-- 5b) Daftar bacaan. users RLS menyembunyikan Pementor lain, jadi nama
--     diambil lewat fungsi security definer dengan cakupan kolom aman.
-- ---------------------------------------------------------------------------
create or replace function public.list_mentor_offerings()
returns table (
  id bigint,
  term_id bigint,
  mentor_id bigint,
  mentor_full_name text,
  gender public.gender_enum,
  day_of_week smallint,
  start_time time,
  end_time time,
  is_subuh_session boolean,
  status text,
  taken_by_group_id bigint,
  taken_by_group_name text
)
language sql stable security definer set search_path = public as $$
  select
    o.id, o.term_id, o.mentor_id, u.full_name, o.gender,
    o.day_of_week, o.start_time, o.end_time, o.is_subuh_session, o.status,
    a.class_group_id,
    g.group_name
  from public.mentor_offerings o
  join public.users u on u.id = o.mentor_id
  left join public.mentoring_assignments a
    on a.offering_id = o.id and a.status = 'ACTIVE'
  left join public.class_groups g on g.id = a.class_group_id
  where o.status <> 'WITHDRAWN'
    and o.term_id = (select id from public.mentoring_terms where is_active limit 1)
  order by o.day_of_week, o.start_time, o.id
$$;

create or replace function public.list_mentoring_assignments()
returns table (
  id bigint,
  term_id bigint,
  class_id bigint,
  class_group_id bigint,
  offering_id bigint,
  mentor_id bigint,
  mentor_full_name text,
  day_of_week smallint,
  start_time time,
  end_time time,
  is_subuh_session boolean,
  group_name text,
  term_end date,
  started_at date,
  ended_at date,
  status text,
  end_reason text,
  ended_by_name text
)
language sql stable security definer set search_path = public as $$
  select
    a.id, a.term_id, a.class_id, a.class_group_id, a.offering_id, a.mentor_id,
    u.full_name,
    o.day_of_week, o.start_time, o.end_time, o.is_subuh_session,
    g.group_name,
    t.end_date,
    a.started_at, a.ended_at, a.status, a.end_reason,
    eu.full_name
  from public.mentoring_assignments a
  join public.users u on u.id = a.mentor_id
  join public.mentor_offerings o on o.id = a.offering_id
  join public.class_groups g on g.id = a.class_group_id
  join public.mentoring_terms t on t.id = a.term_id
  left join public.users eu on eu.id = a.ended_by_user_id
  where public.is_admin()
     or a.mentor_id = public.current_app_user_id()
     or public.can_read_group(a.class_group_id)
  order by a.started_at desc, a.id desc
$$;

-- ---------------------------------------------------------------------------
-- 6) RPC alur utama.
-- ---------------------------------------------------------------------------
create or replace function public.pj_claim_offering(p_offering_id bigint, p_group_id bigint)
returns bigint
language plpgsql security definer set search_path = public as $$
declare
  v_uid bigint := public.current_app_user_id();
  v_off public.mentor_offerings;
  v_group public.class_groups;
  v_term public.mentoring_terms;
  v_assignment_id bigint;
  v_has_avail boolean;
  v_ok boolean;
begin
  perform set_config('quranova.allow_mentor_change', 'on', true);

  if v_uid is null then
    raise exception 'Masuk sebagai PJ untuk memilih Pementor.';
  end if;
  if not public.is_admin() and not public.is_group_pj(p_group_id) then
    raise exception 'Hanya PJ kelas ini yang dapat memilih Pementor.' using errcode = '42501';
  end if;

  perform public.close_expired_assignments();

  select * into v_off from public.mentor_offerings where id = p_offering_id for update;
  if v_off.id is null then
    raise exception 'Jadwal Pementor tidak ditemukan.';
  end if;
  if v_off.status <> 'OPEN' then
    raise exception 'Jadwal ini sudah diambil kelas lain.';
  end if;

  select * into v_term from public.mentoring_terms where id = v_off.term_id;
  if v_term.id is null or not v_term.is_active then
    raise exception 'Semester untuk jadwal ini tidak aktif.';
  end if;
  if v_term.end_date < current_date then
    raise exception 'Semester untuk jadwal ini sudah selesai.';
  end if;

  select * into v_group from public.class_groups where id = p_group_id;
  if v_group.id is null then
    raise exception 'Kelompok tidak ditemukan.';
  end if;
  if v_group.class_id is null then
    raise exception 'Kelompok ini belum terhubung ke kelas. Hubungi Admin.';
  end if;
  if v_group.gender <> v_off.gender then
    raise exception 'Jadwal ini untuk kelompok % dan tidak sesuai kelompokmu.', v_off.gender;
  end if;
  if not exists (
    select 1 from public.users u
    where u.id = v_off.mentor_id and u.role = 'PEMENTOR' and u.is_active
  ) then
    raise exception 'Pementor jadwal ini sedang tidak aktif.';
  end if;
  if exists (
    select 1 from public.mentoring_assignments a
    where a.class_group_id = p_group_id and a.status = 'ACTIVE'
  ) then
    raise exception 'Kelas masih memiliki Pementor aktif. Lepas relasi lama terlebih dahulu.';
  end if;

  select exists (
    select 1 from public.class_availability a where a.class_group_id = p_group_id
  ) into v_has_avail;
  if v_has_avail then
    select exists (
      select 1 from public.class_availability a
      where a.class_group_id = p_group_id
        and a.day_of_week = v_off.day_of_week
        and v_off.start_time >= a.start_time
        and v_off.end_time <= a.end_time
    ) into v_ok;
    if not v_ok then
      raise exception 'Jadwal ini di luar waktu kosong kelas. Perbarui waktu kosong atau pilih jadwal lain.';
    end if;
  end if;

  insert into public.mentoring_assignments (
    term_id, class_id, class_group_id, offering_id, mentor_id, started_at, status
  ) values (
    v_off.term_id, v_group.class_id, p_group_id, p_offering_id, v_off.mentor_id, current_date, 'ACTIVE'
  ) returning id into v_assignment_id;

  update public.mentor_offerings
     set status = 'TAKEN', updated_at = now()
   where id = p_offering_id;

  update public.class_groups
     set active_mentor_id = v_off.mentor_id, updated_at = now()
   where id = p_group_id;

  perform public.generate_sessions_for_assignment(v_assignment_id);
  return v_assignment_id;
end $$;

create or replace function public.release_mentoring_assignment(p_assignment_id bigint, p_reason text)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_uid bigint := public.current_app_user_id();
  v_a public.mentoring_assignments;
begin
  perform set_config('quranova.allow_mentor_change', 'on', true);

  if v_uid is null then
    raise exception 'Tidak ada sesi pengguna.';
  end if;

  select * into v_a from public.mentoring_assignments where id = p_assignment_id for update;
  if v_a.id is null or v_a.status <> 'ACTIVE' then
    raise exception 'Relasi mentoring tidak aktif.';
  end if;
  if not (
    public.is_admin()
    or public.is_class_dosen(v_a.class_id)
    or public.is_group_pj(v_a.class_group_id)
  ) then
    raise exception 'Hanya PJ kelas, Dosen pengampu, atau Admin yang dapat melepas Pementor.'
      using errcode = '42501';
  end if;
  if p_reason is null or length(trim(p_reason)) < 3 then
    raise exception 'Alasan pelepasan wajib diisi.';
  end if;

  update public.mentoring_assignments
     set status = 'ENDED',
         ended_at = current_date,
         end_reason = trim(p_reason),
         ended_by_user_id = v_uid
   where id = p_assignment_id;

  update public.mentor_offerings
     set status = 'OPEN', updated_at = now()
   where id = v_a.offering_id
     and not exists (
       select 1 from public.mentoring_assignments a
       where a.offering_id = v_a.offering_id and a.status = 'ACTIVE'
     );

  update public.class_groups
     set active_mentor_id = null, updated_at = now()
   where id = v_a.class_group_id
     and not exists (
       select 1 from public.mentoring_assignments a
       where a.class_group_id = v_a.class_group_id and a.status = 'ACTIVE'
     );

  delete from public.attendance_sessions s
   where s.class_group_id = v_a.class_group_id
     and s.session_date > current_date
     and not exists (
       select 1 from public.attendance_records r where r.session_id = s.id
     );
end $$;

create or replace function public.mentor_save_offering(
  p_day integer,
  p_start time,
  p_end time,
  p_subuh boolean,
  p_id bigint default null
) returns bigint
language plpgsql security definer set search_path = public as $$
declare
  v_uid bigint := public.current_app_user_id();
  v_user public.users;
  v_term public.mentoring_terms;
  v_id bigint;
begin
  select * into v_user from public.users where id = v_uid;
  if v_user.id is null or v_user.role <> 'PEMENTOR' or not v_user.is_active then
    raise exception 'Hanya Pementor aktif yang dapat membuka jadwal.' using errcode = '42501';
  end if;
  if v_user.gender is null then
    raise exception 'Gender Pementor belum diisi.';
  end if;
  if p_day < 1 or p_day > 7 then
    raise exception 'Hari tidak valid.';
  end if;
  if p_end <= p_start then
    raise exception 'Jam selesai harus setelah jam mulai.';
  end if;

  select * into v_term from public.mentoring_terms where is_active limit 1;
  if v_term.id is null then
    raise exception 'Belum ada semester aktif.';
  end if;
  if v_term.end_date < current_date then
    raise exception 'Semester aktif sudah selesai.';
  end if;

  if exists (
    select 1 from public.mentor_offerings o
    where o.mentor_id = v_uid
      and o.term_id = v_term.id
      and o.day_of_week = p_day
      and o.start_time = p_start
      and o.status <> 'WITHDRAWN'
      and o.id <> coalesce(p_id, 0)
  ) then
    raise exception 'Jadwal dengan hari dan jam yang sama sudah dibuka.';
  end if;

  if exists (
    select 1 from public.mentor_offerings o
    where o.mentor_id = v_uid
      and o.term_id = v_term.id
      and o.day_of_week = p_day
      and o.status <> 'WITHDRAWN'
      and o.id <> coalesce(p_id, 0)
      and p_start < o.end_time
      and p_end > o.start_time
  ) then
    raise exception 'Jadwal bertabrakan dengan tawaran lain pada hari yang sama.';
  end if;

  if p_id is null then
    insert into public.mentor_offerings (
      term_id, mentor_id, gender, day_of_week, start_time, end_time, is_subuh_session
    ) values (
      v_term.id, v_uid, v_user.gender, p_day, p_start, p_end, coalesce(p_subuh, false)
    ) returning id into v_id;
  else
    update public.mentor_offerings
       set day_of_week = p_day,
           start_time = p_start,
           end_time = p_end,
           is_subuh_session = coalesce(p_subuh, false),
           updated_at = now()
     where id = p_id
       and mentor_id = v_uid
       and status = 'OPEN'
       and term_id = v_term.id
     returning id into v_id;
    if v_id is null then
      raise exception 'Tawaran tidak ditemukan atau sudah dipakai kelas.';
    end if;
  end if;
  return v_id;
end $$;

create or replace function public.mentor_withdraw_offering(p_id bigint)
returns void
language plpgsql security definer set search_path = public as $$
declare
  v_uid bigint := public.current_app_user_id();
begin
  update public.mentor_offerings
     set status = 'WITHDRAWN', updated_at = now()
   where id = p_id and mentor_id = v_uid and status = 'OPEN';
  if not found then
    raise exception 'Tawaran tidak ditemukan, sudah dipakai, atau bukan milikmu.';
  end if;
end $$;

create or replace function public.admin_save_term(p_name text, p_start date, p_end date)
returns bigint
language plpgsql security definer set search_path = public as $$
declare
  v_uid bigint := public.current_app_user_id();
  v_id bigint;
begin
  perform set_config('quranova.allow_mentor_change', 'on', true);

  if not public.is_admin() then
    raise exception 'Hanya Admin yang dapat membuka semester baru.' using errcode = '42501';
  end if;
  if p_name is null or length(trim(p_name)) < 3 then
    raise exception 'Nama semester wajib diisi.';
  end if;
  if p_start is null or p_end is null or p_end <= p_start then
    raise exception 'Rentang semester tidak valid.';
  end if;

  update public.mentoring_terms set is_active = false where is_active;

  update public.mentoring_assignments
     set status = 'ENDED',
         ended_at = current_date,
         end_reason = coalesce(end_reason, 'Akhir semester'),
         ended_by_user_id = v_uid
   where status = 'ACTIVE';

  update public.mentor_offerings
     set status = 'WITHDRAWN', updated_at = now()
   where status in ('OPEN', 'TAKEN');

  update public.class_groups g
     set active_mentor_id = null, updated_at = now()
   where g.active_mentor_id is not null
     and exists (select 1 from public.mentoring_assignments a where a.class_group_id = g.id);

  insert into public.mentoring_terms (name, start_date, end_date, is_active)
  values (trim(p_name), p_start, p_end, true)
  returning id into v_id;

  return v_id;
end $$;

-- ---------------------------------------------------------------------------
-- 7) Atribusi dan kunci nilai mentoring.
-- ---------------------------------------------------------------------------
alter table public.student_final_grades
  add column if not exists mentor_scored_by bigint references public.users (id),
  add column if not exists mentor_scored_at timestamptz;

create or replace function public.trg_mentor_score_guard() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if tg_op = 'INSERT' then
    if new.mentor_progress_score is not null and new.approval_status <> 'APPROVED' then
      new.mentor_scored_by := coalesce(new.mentor_scored_by, public.current_app_user_id());
      new.mentor_scored_at := coalesce(new.mentor_scored_at, now());
    end if;
    return new;
  end if;

  if new.mentor_progress_score is distinct from old.mentor_progress_score then
    if old.approval_status = 'APPROVED' then
      raise exception 'Nilai mentoring sudah disahkan Dosen dan tidak dapat diubah.';
    end if;
    new.mentor_scored_by := coalesce(public.current_app_user_id(), old.mentor_scored_by);
    new.mentor_scored_at := now();
  end if;
  return new;
end $$;

drop trigger if exists trg_mentor_score_guard on public.student_final_grades;
create trigger trg_mentor_score_guard before insert or update on public.student_final_grades
  for each row execute function public.trg_mentor_score_guard();

-- ---------------------------------------------------------------------------
-- 8) Hak eksekusi. Helper internal tidak diekspos ke klien.
-- ---------------------------------------------------------------------------
revoke execute on function public.generate_sessions_for_assignment(bigint) from public;
revoke execute on function public.close_expired_assignments() from public;
revoke execute on function public.list_mentor_offerings() from public;
revoke execute on function public.list_mentoring_assignments() from public;
revoke execute on function public.pj_claim_offering(bigint, bigint) from public;
revoke execute on function public.release_mentoring_assignment(bigint, text) from public;
revoke execute on function public.mentor_save_offering(integer, time, time, boolean, bigint) from public;
revoke execute on function public.mentor_withdraw_offering(bigint) from public;
revoke execute on function public.admin_save_term(text, date, date) from public;

grant execute on function public.close_expired_assignments() to authenticated;
grant execute on function public.list_mentor_offerings() to authenticated;
grant execute on function public.list_mentoring_assignments() to authenticated;
grant execute on function public.pj_claim_offering(bigint, bigint) to authenticated;
grant execute on function public.release_mentoring_assignment(bigint, text) to authenticated;
grant execute on function public.mentor_save_offering(integer, time, time, boolean, bigint) to authenticated;
grant execute on function public.mentor_withdraw_offering(bigint) to authenticated;
grant execute on function public.admin_save_term(text, date, date) to authenticated;

-- ---------------------------------------------------------------------------
-- 9) Reset data model lama + seed semester & tawaran simulasi.
-- ---------------------------------------------------------------------------
delete from public.war_bookings;
delete from public.mentor_slots;

update public.class_groups g
   set active_mentor_id = null
 where g.active_mentor_id is not null
   and not exists (
     select 1 from public.mentoring_assignments a
     where a.class_group_id = g.id and a.status = 'ACTIVE'
   );

insert into public.mentoring_terms (name, start_date, end_date, is_active)
select '2026/2027 Ganjil', date '2026-09-01', date '2027-01-31', true
where not exists (select 1 from public.mentoring_terms where is_active);

-- Tiga tawaran tetap per Pementor: Senin & Rabu 19.30-21.00, Jumat subuh 04.30-06.00.
insert into public.mentor_offerings (
  term_id, mentor_id, gender, day_of_week, start_time, end_time, is_subuh_session
)
select t.id, u.id, u.gender, v.dow, v.st::time, v.en::time, v.subuh
from public.users u
join public.mentoring_terms t on t.is_active
cross join (values
  (1, '19:30', '21:00', false),
  (3, '19:30', '21:00', false),
  (5, '04:30', '06:00', true)
) as v(dow, st, en, subuh)
where u.role = 'PEMENTOR'
  and u.is_active
  and u.gender is not null
  and not exists (
    select 1 from public.mentor_offerings o
    where o.mentor_id = u.id
      and o.term_id = t.id
      and o.day_of_week = v.dow
      and o.start_time = v.st::time
  );

-- Dua kelompok simulasi langsung berelasi agar alur bisa didemokan.
do $$
declare
  v_term public.mentoring_terms;
  v_off public.mentor_offerings;
  v_group public.class_groups;
  v_aid bigint;
  v_gender public.gender_enum;
begin
  select * into v_term from public.mentoring_terms where is_active limit 1;
  if v_term.id is null then return; end if;

  foreach v_gender in array array['IKHWAN', 'AKHWAT']::public.gender_enum[] loop
    v_group := null;

    select g.* into v_group
    from public.class_groups g
    where g.gender = v_gender
      and g.class_id is not null
      and g.active_mentor_id is null
      and exists (
        select 1 from public.class_availability a
        where a.class_group_id = g.id
          and a.day_of_week = 1
          and a.start_time <= time '19:30'
          and a.end_time >= time '21:00'
      )
      and not exists (
        select 1 from public.mentoring_assignments a
        where a.class_group_id = g.id and a.status = 'ACTIVE'
      )
    order by g.id
    limit 1;

    if v_group.id is null then
      select g.* into v_group
      from public.class_groups g
      where g.gender = v_gender
        and g.class_id is not null
        and g.active_mentor_id is null
        and not exists (
          select 1 from public.mentoring_assignments a
          where a.class_group_id = g.id and a.status = 'ACTIVE'
        )
      order by g.id
      limit 1;
    end if;

    if v_group.id is null then continue; end if;

    select o.* into v_off
    from public.mentor_offerings o
    where o.term_id = v_term.id
      and o.gender = v_gender
      and o.status = 'OPEN'
      and o.day_of_week = 1
    order by o.id
    limit 1;

    if v_off.id is null then continue; end if;

    insert into public.mentoring_assignments (
      term_id, class_id, class_group_id, offering_id, mentor_id, started_at, status
    ) values (
      v_term.id, v_group.class_id, v_group.id, v_off.id, v_off.mentor_id, current_date, 'ACTIVE'
    ) returning id into v_aid;

    update public.mentor_offerings set status = 'TAKEN', updated_at = now() where id = v_off.id;
    update public.class_groups set active_mentor_id = v_off.mentor_id, updated_at = now() where id = v_group.id;

    perform public.generate_sessions_for_assignment(v_aid);
  end loop;
end $$;

comment on table public.mentor_slots is
  'Legacy: slot per pekan, digantikan mentor_offerings sejak 2026-12-12.';
comment on table public.war_bookings is
  'Legacy: booking per sesi, digantikan mentoring_assignments sejak 2026-12-12.';

commit;