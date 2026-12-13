-- QURANOVA: War Booking hanya oleh PJ kelompok, dan hanya jika kelompok belum
-- memiliki Pementor aktif. Penetapan Pementor oleh Dosen dihapus.
begin;

-- 1) Booking: wajib PJ kelompok, atas namanya sendiri, dan kelompok belum punya
--    Pementor aktif.
create or replace function public.trg_booking_guard() returns trigger
language plpgsql security definer set search_path = public as $$
declare
  v_slot public.mentor_slots;
  v_group public.class_groups;
  v_has_avail boolean;
  v_ok boolean;
  v_uid bigint;
begin
  v_uid := public.current_app_user_id();
  if v_uid is null then
    raise exception 'Sesi pengguna tidak dikenali.';
  end if;
  if not public.is_group_pj(new.class_group_id) then
    raise exception 'Hanya PJ kelompok yang boleh memesan slot Pementor.';
  end if;
  if new.booked_by_pj_id <> v_uid then
    raise exception 'Booking harus dicatat atas nama PJ yang sedang masuk.';
  end if;

  select * into v_slot from public.mentor_slots where id = new.slot_id for update;
  if v_slot.id is null then raise exception 'Slot tidak ditemukan.'; end if;
  if v_slot.status <> 'AVAILABLE' then raise exception 'Slot sudah dipesan kelas lain.'; end if;
  if v_slot.schedule_date < current_date then
    raise exception 'Slot sudah lewat dan tidak dapat dipesan.';
  end if;

  select * into v_group from public.class_groups where id = new.class_group_id;
  if v_group.id is null then raise exception 'Kelompok tidak ditemukan.'; end if;
  if v_group.active_mentor_id is not null then
    raise exception 'Kelompok ini sudah memiliki Pementor. Batalkan booking lama terlebih dahulu.';
  end if;
  if v_slot.gender <> v_group.gender then
    raise exception 'Slot ini untuk kelompok % dan tidak sesuai kelompokmu.', v_slot.gender;
  end if;

  select exists (select 1 from public.class_availability a where a.class_group_id = v_group.id)
    into v_has_avail;
  if v_has_avail then
    select exists (
      select 1 from public.class_availability a
      where a.class_group_id = v_group.id
        and a.day_of_week = extract(isodow from v_slot.schedule_date)::smallint
        and v_slot.start_time >= a.start_time
        and v_slot.end_time <= a.end_time
    ) into v_ok;
    if not v_ok then
      raise exception 'Slot bentrok dengan jadwal kelas. Perbarui waktu kosong atau pilih slot lain.';
    end if;
  end if;

  perform set_config('quranova.allow_mentor_change', 'on', true);
  update public.mentor_slots set status = 'BOOKED', updated_at = now() where id = new.slot_id;
  update public.class_groups set active_mentor_id = v_slot.mentor_id, updated_at = now()
    where id = v_group.id;
  perform set_config('quranova.allow_mentor_change', 'off', true);
  return new;
end $$;

drop trigger if exists trg_booking_guard on public.war_bookings;
create trigger trg_booking_guard before insert on public.war_bookings
  for each row execute function public.trg_booking_guard();

-- 2) Pembatalan tetap melepas slot + Pementor, dengan izin khusus yang sama.
create or replace function public.trg_booking_release() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if new.booking_status = 'CANCELLED' and old.booking_status <> 'CANCELLED' then
    perform set_config('quranova.allow_mentor_change', 'on', true);
    update public.mentor_slots s set status = 'AVAILABLE', updated_at = now()
      where s.id = new.slot_id
        and not exists (
          select 1 from public.war_bookings b
          where b.slot_id = new.slot_id and b.booking_status = 'ACTIVE'
        );
    update public.class_groups g set active_mentor_id = null, updated_at = now()
      where g.id = new.class_group_id
        and not exists (
          select 1 from public.war_bookings b
          where b.class_group_id = new.class_group_id and b.booking_status = 'ACTIVE'
        );
    perform set_config('quranova.allow_mentor_change', 'off', true);
  end if;
  return new;
end $$;

drop trigger if exists trg_booking_release on public.war_bookings;
create trigger trg_booking_release after update on public.war_bookings
  for each row execute function public.trg_booking_release();

-- 3) Kunci Pementor kelompok: hanya boleh berubah lewat trigger booking di atas.
--    Dosen/Pementor/Admin tidak bisa menetapkan atau melepas Pementor langsung.
create or replace function public.trg_group_mentor_guard() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if new.active_mentor_id is distinct from old.active_mentor_id
     and coalesce(current_setting('quranova.allow_mentor_change', true), 'off') <> 'on' then
    raise exception 'Pementor kelompok hanya ditetapkan lewat War Booking oleh PJ.';
  end if;
  return new;
end $$;

drop trigger if exists trg_group_mentor_guard on public.class_groups;
create trigger trg_group_mentor_guard before update on public.class_groups
  for each row execute function public.trg_group_mentor_guard();

-- 4) RLS insert booking: hanya PJ kelompok, atas namanya sendiri.
drop policy if exists bookings_insert on public.war_bookings;
create policy bookings_insert on public.war_bookings for insert to authenticated
  with check (
    public.is_group_pj(class_group_id)
    and booked_by_pj_id = public.current_app_user_id()
  );

-- 5) Bersihkan RPC penetapan Pementor lama bila ada.
drop function if exists public.dosen_set_mentor(bigint, bigint);

commit;
