-- Vegam Stories: profiles (a unique username + an avatar), and each profile's favorites and reads.
--
-- There is no sign-in yet. A profile belongs to the random per-install device id the app already
-- sends for likes (DeviceIdProvider). Later a mobile number can be added to the same profile row,
-- so people keep their username and history.
--
-- The app never touches these tables directly (RLS on, no policies). It calls the functions below:
--   username_available(name)                 → is the name free and allowed?
--   save_profile(device, name, avatar)       → create or change this device's profile
--   delete_profile(device)                   → delete the profile, its favorites and its reads
--   sync_profile_library(device, favs, reads) → replace the copy of this device's favorites/reads
--
-- Run once in Supabase → SQL Editor. Safe to run again.

begin;

-- 1. Profiles. "Ajay" and "ajay" are the same name: the unique index is on lower(username).
create table if not exists profiles (
  id         uuid        primary key default gen_random_uuid(),
  device_id  uuid        not null unique,
  username   text        not null check (username ~ '^[A-Za-z0-9_]{3,20}$'),
  avatar     text        not null check (avatar ~ '^[a-z0-9_]{1,30}$'),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create unique index if not exists profiles_username_lower on profiles (lower(username));
alter table profiles enable row level security;

-- 2. A profile's favorites (the star) and reading progress. A copy of what's on the phone.
create table if not exists profile_favorites (
  profile_id uuid        not null references profiles (id) on delete cascade,
  story_id   text        not null references stories (id) on delete cascade,
  added_at   timestamptz not null,
  primary key (profile_id, story_id)
);
alter table profile_favorites enable row level security;

create table if not exists profile_reads (
  profile_id   uuid        not null references profiles (id) on delete cascade,
  story_id     text        not null references stories (id) on delete cascade,
  completed    boolean     not null,
  last_page    integer     not null,
  total_pages  integer     not null,
  updated_at   timestamptz not null,
  primary key (profile_id, story_id)
);
alter table profile_reads enable row level security;

-- 3. Names nobody can take: look official, or rude. The app checks the same list (UsernameRules.kt).
create or replace function username_blocked(p_username text)
returns boolean
language sql
immutable
as $$
  select lower(p_username) in ('null', 'undefined', 'anonymous')
      or lower(p_username) ~ (
        '(admin|vegam|support|official|moderator|staff|system' ||
        '|fuck|shit|bitch|bastard|asshole|dick|pussy|slut|whore|porn|sex|nude|rape)'
      );
$$;

-- 4. Is the name free? (Also false for a badly formed or blocked name.)
--    p_device_id: this device may keep (or re-case) its own name.
create or replace function username_available(p_username text, p_device_id uuid default null)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select p_username ~ '^[A-Za-z0-9_]{3,20}$'
     and not username_blocked(p_username)
     and not exists (
       select 1 from profiles
       where lower(username) = lower(p_username)
         and (p_device_id is null or device_id <> p_device_id)
     );
$$;

-- 5. Create or change this device's profile. Errors the app understands (in the message):
--    'username_taken', 'username_invalid'.
create or replace function save_profile(p_device_id uuid, p_username text, p_avatar text)
returns json
language plpgsql
security definer
set search_path = public
as $$
declare
  saved profiles;
begin
  if p_username !~ '^[A-Za-z0-9_]{3,20}$' or username_blocked(p_username) then
    raise exception 'username_invalid' using errcode = '22023';
  end if;
  if not username_available(p_username, p_device_id) then
    raise exception 'username_taken' using errcode = '23505';
  end if;

  insert into profiles (device_id, username, avatar) values (p_device_id, p_username, p_avatar)
  on conflict (device_id) do update
    set username = excluded.username, avatar = excluded.avatar, updated_at = now()
  returning * into saved;

  return json_build_object('username', saved.username, 'avatar', saved.avatar);
exception
  -- Two devices taking the same name at the same moment: the unique index decides.
  when unique_violation then
    raise exception 'username_taken' using errcode = '23505';
end;
$$;

-- 6. Delete this device's profile; its favorites and reads go with it (on delete cascade).
create or replace function delete_profile(p_device_id uuid)
returns void
language sql
security definer
set search_path = public
as $$
  delete from profiles where device_id = p_device_id;
$$;

-- 7. Replace the server's copy of this device's favorites and reads with the phone's.
--    p_favorites: [{"story_id": "...", "added_at": <epoch ms>}]
--    p_reads:     [{"story_id": "...", "completed": true, "last_page": 4, "total_pages": 12, "updated_at": <epoch ms>}]
--    Stories the server doesn't have are skipped. Does nothing without a profile.
create or replace function sync_profile_library(p_device_id uuid, p_favorites jsonb, p_reads jsonb)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  pid uuid;
begin
  select id into pid from profiles where device_id = p_device_id;
  if pid is null then
    return;
  end if;

  delete from profile_favorites where profile_id = pid;
  insert into profile_favorites (profile_id, story_id, added_at)
  select pid, f.story_id, to_timestamp(f.added_at / 1000.0)
  from jsonb_to_recordset(coalesce(p_favorites, '[]'::jsonb)) as f(story_id text, added_at bigint)
  where exists (select 1 from stories s where s.id = f.story_id)
  on conflict do nothing;

  delete from profile_reads where profile_id = pid;
  insert into profile_reads (profile_id, story_id, completed, last_page, total_pages, updated_at)
  select pid, r.story_id, r.completed, r.last_page, r.total_pages, to_timestamp(r.updated_at / 1000.0)
  from jsonb_to_recordset(coalesce(p_reads, '[]'::jsonb))
    as r(story_id text, completed boolean, last_page integer, total_pages integer, updated_at bigint)
  where exists (select 1 from stories s where s.id = r.story_id)
  on conflict do nothing;
end;
$$;

revoke all on function username_available(text, uuid) from public;
revoke all on function save_profile(uuid, text, text) from public;
revoke all on function delete_profile(uuid) from public;
revoke all on function sync_profile_library(uuid, jsonb, jsonb) from public;
grant execute on function username_available(text, uuid) to anon, authenticated;
grant execute on function save_profile(uuid, text, text) to anon, authenticated;
grant execute on function delete_profile(uuid) to anon, authenticated;
grant execute on function sync_profile_library(uuid, jsonb, jsonb) to anon, authenticated;

commit;

-- Check: newest profiles with how many favorites and stories read.
select p.username, p.avatar, p.created_at,
       (select count(*) from profile_favorites f where f.profile_id = p.id) as favorites,
       (select count(*) from profile_reads r where r.profile_id = p.id and r.completed) as stories_read
from profiles p order by p.created_at desc limit 20;
