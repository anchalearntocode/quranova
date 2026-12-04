-- QURANOVA 0014: perbaikan pembuatan akun & penyederhanaan kelas.
-- 1) admin_create_account gagal pada akun kedua karena kolom legacy auth.users.phone
--    terisi '' (bukan NULL) dan bertabrakan dengan unique constraint users_phone_key.
--    Perbaikan: isi kolom phone/phone_change dengan NULL (bukan ''), dan set
--    phone_change_token dengan string kosong (aman, bukan unik).
-- 2) admin_create_class: kolom "nama mata kuliah" dihapus dari form; nama kelas
--    kini dibuat dari kode (dipakai di DB hanya bila RPC lama masih dipanggil).
begin;

-- 1) Perbaiki RPC pembuatan akun.
create or replace function public.admin_create_account(
  p_email text,
  p_password text,
  p_full_name text,
  p_role text,
  p_nim_nip text default null,
  p_phone text default null,
  p_gender text default null
) returns bigint
language plpgsql security definer set search_path = public, auth, extensions as $$
declare
  v_uid uuid := gen_random_uuid();
  v_id bigint;
  v_role public.role_enum := p_role::public.role_enum;
  v_gender public.gender_enum := nullif(p_gender, '')::public.gender_enum;
  v_hash text;
  v_crypt_sch text;
begin
  if not public.is_admin() then
    raise exception 'Hanya Admin yang dapat membuat akun.' using errcode = '42501';
  end if;
  if p_email is null or position('@' in p_email) = 0 then
    raise exception 'Email tidak valid.';
  end if;
  if length(coalesce(p_password, '')) < 6 then
    raise exception 'Kata sandi minimal 6 karakter.';
  end if;
  if exists (select 1 from auth.users where lower(email) = lower(p_email)) then
    raise exception 'Email % sudah terpakai.', p_email;
  end if;

  -- Resolusi skema pgcrypto (biasanya "extensions" di Supabase).
  select n.nspname into v_crypt_sch
  from pg_extension e join pg_namespace n on n.oid = e.extnamespace
  where e.extname = 'pgcrypto';
  if v_crypt_sch is null then
    raise exception 'Ekstensi pgcrypto belum aktif.';
  end if;
  execute format('select %I.crypt($1, %I.gen_salt(''bf''))', v_crypt_sch, v_crypt_sch)
    into v_hash using p_password;

  insert into auth.users (
    instance_id, id, aud, role, email, encrypted_password, email_confirmed_at,
    raw_app_meta_data, raw_user_meta_data, created_at, updated_at
  ) values (
    '00000000-0000-0000-0000-000000000000', v_uid, 'authenticated', 'authenticated',
    lower(p_email), v_hash, now(),
    '{"provider":"email","providers":["email"]}'::jsonb, '{}'::jsonb, now(), now()
  );

  -- GoTrue memindai kolom teks non-pointer sebagai string; NULL membuat login 500.
  -- Token standar diisi string kosong (artinya "tidak ada token tertunda").
  -- PENTING: kolom phone sengaja dibiarkan NULL karena memiliki UNIQUE constraint
  -- (users_phone_key); string '' untuk lebih dari satu baris akan melanggar.
  update auth.users
  set confirmation_token = coalesce(confirmation_token, ''),
      recovery_token = coalesce(recovery_token, ''),
      email_change_token_new = coalesce(email_change_token_new, ''),
      email_change_token_current = coalesce(email_change_token_current, ''),
      email_change = coalesce(email_change, ''),
      phone_change = coalesce(phone_change, ''),
      phone_change_token = coalesce(phone_change_token, ''),
      reauthentication_token = coalesce(reauthentication_token, '')
  where id = v_uid;

  -- Sisa kolom lain yang masih NULL (versi GoTrue berbeda-beda) diisi nilai netral.
  -- Hanya kolom phone yang dikecualikan agar tetap NULL (unique constraint).
  declare
    c record;
  begin
    for c in
      select column_name, data_type from information_schema.columns
      where table_schema = 'auth' and table_name = 'users'
        and is_generated = 'NEVER'
        and column_name not in ('id', 'instance_id', 'aud', 'role', 'email',
                                'encrypted_password', 'email_confirmed_at',
                                'raw_app_meta_data', 'raw_user_meta_data',
                                'created_at', 'updated_at', 'phone')
    loop
      if c.data_type like 'character%' or c.data_type = 'text' then
        execute format('update auth.users set %I = '''' where id = $1 and %I is null', c.column_name, c.column_name) using v_uid;
      elsif c.data_type in ('smallint', 'integer', 'bigint', 'numeric', 'real', 'double precision') then
        execute format('update auth.users set %I = 0 where id = $1 and %I is null', c.column_name, c.column_name) using v_uid;
      elsif c.data_type = 'boolean' then
        execute format('update auth.users set %I = false where id = $1 and %I is null', c.column_name, c.column_name) using v_uid;
      elsif c.data_type in ('jsonb', 'json') then
        execute format('update auth.users set %I = ''{}''::%s where id = $1 and %I is null', c.column_name, c.data_type, c.column_name) using v_uid;
      end if;
    end loop;
  end;

  insert into auth.identities (user_id, provider_id, identity_data, provider, last_sign_in_at, created_at, updated_at)
  values (
    v_uid, v_uid::text,
    jsonb_build_object('sub', v_uid::text, 'email', lower(p_email), 'email_verified', true),
    'email', now(), now(), now()
  );

  insert into public.users (auth_user_id, nim_nip, full_name, email, phone_number, role, gender)
  values (v_uid, nullif(p_nim_nip, ''), p_full_name, lower(p_email), nullif(p_phone, ''), v_role, v_gender)
  returning id into v_id;

  return v_id;
end $$;

revoke execute on function public.admin_create_account(text, text, text, text, text, text, text) from anon;
grant execute on function public.admin_create_account(text, text, text, text, text, text, text) to authenticated;

-- 2) Nama kelas otomatis dari kode (aplikasi hanya untuk mentoring Al-Qur'an).
create or replace function public.admin_create_class(
  p_code text,
  p_name text,
  p_department text,
  p_year text,
  p_dosen_id bigint,
  p_combined boolean default false
) returns bigint
language plpgsql security definer set search_path = public as $$
declare
  v_id bigint;
  v_name text;
begin
  if not public.is_admin() then
    raise exception 'Hanya Admin yang dapat menambah kelas.' using errcode = '42501';
  end if;
  if exists (select 1 from public.classes where class_code = p_code) then
    raise exception 'Kode kelas % sudah dipakai.', p_code;
  end if;

  -- Abaikan nama mata kuliah dari klien; produk ini satu mata kuliah mentoring.
  v_name := 'Agama Islam · ' || p_code;

  insert into public.classes (class_code, class_name, department_name, academic_year, dosen_id)
  values (p_code, v_name, nullif(p_department, ''), p_year, p_dosen_id)
  returning id into v_id;

  insert into public.class_groups (class_id, gender, group_name, is_combined_group)
  values
    (v_id, 'IKHWAN', p_code || ' · Ikhwan', p_combined),
    (v_id, 'AKHWAT', p_code || ' · Akhwat', p_combined);

  return v_id;
end $$;

revoke execute on function public.admin_create_class(text, text, text, text, bigint, boolean) from anon;
grant execute on function public.admin_create_class(text, text, text, text, bigint, boolean) to authenticated;

commit;
