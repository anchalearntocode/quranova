-- QURANOVA 0015: registrasi mahasiswa tanpa email konfirmasi.
-- Supabase GoTrue menolak signUp dengan over_email_send_rate_limit karena mencoba
-- mengirim email konfirmasi. Untuk sistem whitelist kampus, akun mahasiswa dibuat
-- langsung terkonfirmasi lewat RPC ini (email login otomatis: NIM@student.quranova.app),
-- lalu aplikasi sign-in memakai email + kata sandi tersebut.
begin;

create or replace function public.register_student_whitelist(
  p_nim text,
  p_full_name text,
  p_password text
) returns text
language plpgsql security definer set search_path = public, auth, extensions as $$
declare
  v_w public.nim_whitelists;
  v_uid uuid := gen_random_uuid();
  v_email text;
  v_hash text;
  v_crypt_sch text;
  v_user bigint;
begin
  if length(coalesce(p_password, '')) < 6 then
    raise exception 'Kata sandi minimal 6 karakter.';
  end if;
  if coalesce(btrim(p_full_name), '') = '' then
    raise exception 'Nama lengkap wajib diisi.';
  end if;

  select * into v_w from public.nim_whitelists where nim = btrim(p_nim);
  if v_w.nim is null then
    raise exception 'NIM % tidak terdaftar pada whitelist dosen.', p_nim using errcode = '42501';
  end if;
  if v_w.is_registered and v_w.registered_user_id is not null then
    raise exception 'NIM % sudah dipakai akun lain.', p_nim using errcode = '42501';
  end if;

  v_email := btrim(p_nim) || '@student.quranova.app';

  -- Bersihkan sisa auth user tanpa profil (mis. percobaan signUp yang gagal).
  delete from auth.users au
  where au.email = v_email
    and not exists (select 1 from public.users pu where pu.auth_user_id = au.id);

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
    v_email, v_hash, now(),
    '{"provider":"email","providers":["email"]}'::jsonb, '{}'::jsonb, now(), now()
  );

  -- GoTrue memindai kolom teks non-pointer sebagai string. Kolom phone dikecualikan
  -- karena UNIQUE constraint; cukup kolom token yang diisi string kosong.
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

  declare
    c record;
  begin
    for c in
      select column_name, data_type from information_schema.columns
      where table_schema = 'auth' and table_name = 'users'
        and is_generated = 'NEVER'
        and column_name not in ('id','instance_id','aud','role','email',
                                'encrypted_password','email_confirmed_at',
                                'raw_app_meta_data','raw_user_meta_data',
                                'created_at','updated_at','phone')
    loop
      if c.data_type like 'character%' or c.data_type = 'text' then
        execute format('update auth.users set %I = '''' where id = $1 and %I is null', c.column_name, c.column_name) using v_uid;
      elsif c.data_type in ('smallint','integer','bigint','numeric','real','double precision') then
        execute format('update auth.users set %I = 0 where id = $1 and %I is null', c.column_name, c.column_name) using v_uid;
      elsif c.data_type = 'boolean' then
        execute format('update auth.users set %I = false where id = $1 and %I is null', c.column_name, c.column_name) using v_uid;
      elsif c.data_type in ('jsonb','json') then
        execute format('update auth.users set %I = ''{}''::%s where id = $1 and %I is null', c.column_name, c.data_type, c.column_name) using v_uid;
      end if;
    end loop;
  end;

  insert into auth.identities (user_id, provider_id, identity_data, provider, last_sign_in_at, created_at, updated_at)
  values (
    v_uid, v_uid::text,
    jsonb_build_object('sub', v_uid::text, 'email', v_email, 'email_verified', true),
    'email', now(), now(), now()
  );

  insert into public.users (auth_user_id, nim_nip, full_name, email, role, gender)
  values (v_uid, btrim(p_nim), btrim(p_full_name), v_email, 'MAHASISWA', v_w.gender)
  returning id into v_user;

  update public.nim_whitelists
  set is_registered = true,
      registered_user_id = v_user,
      registered_at = now()
  where nim = v_w.nim;

  return v_email;
end $$;

revoke all on function public.register_student_whitelist(text, text, text) from public;
grant execute on function public.register_student_whitelist(text, text, text) to anon, authenticated;

commit;
