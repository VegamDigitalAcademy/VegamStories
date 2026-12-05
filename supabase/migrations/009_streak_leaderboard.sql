-- Vegam Stories: the reading-streak leaderboard (🔥). Needs 008_profiles.sql first.
--
-- Each profile's daily reading streak, as the phone counts it (a day = 3 pages read or a story
-- finished). Only profiles appear, by username and avatar; nothing else about them is shown.
--
-- The app never touches the table directly (RLS on, no policies). It calls:
--   save_streak(device, current, best, last_read_day) → store this device's streak
--   streak_leaderboard(device, limit)                  → the top streaks, and this device's place
--
-- Run once in Supabase → SQL Editor. Safe to run again.

begin;

-- 1. One row per profile. last_read_day is the phone's own date of its last reading day.
create table if not exists profile_streaks (
  profile_id     uuid        primary key references profiles (id) on delete cascade,
  current_streak integer     not null check (current_streak between 0 and 3650),
  best_streak    integer     not null check (best_streak between 0 and 3650),
  last_read_day  date,
  updated_at     timestamptz not null default now()
);
alter table profile_streaks enable row level security;

-- 2. A streak still counts while its last reading day is today or yesterday. The phone's date
--    can be up to a day ahead of the server's (India is ahead of UTC), so "today" allows that.
create or replace function streak_alive(p_last_read_day date)
returns boolean
language sql
stable
as $$
  select p_last_read_day is not null and p_last_read_day >= current_date - 1;
$$;

-- 3. Store this device's streak. Does nothing without a profile.
--    p_last_read_day: days since 1 Jan 1970 (the phone's date), or null.
--    A streak can't grow faster than the days that have passed since it was last saved, so a
--    changed number can't jump to the top. Errors the app understands: 'streak_invalid'.
create or replace function save_streak(p_device_id uuid, p_current integer, p_best integer, p_last_read_day integer)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  pid      uuid;
  previous profile_streaks;
  last_day date := case when p_last_read_day is null then null else date '1970-01-01' + p_last_read_day end;
  allowed  integer;
begin
  if p_current < 0 or p_best < p_current or p_best > 3650
     or (last_day is not null and last_day > current_date + 1) then
    raise exception 'streak_invalid' using errcode = '22023';
  end if;

  select id into pid from profiles where device_id = p_device_id;
  if pid is null then
    return;
  end if;

  select * into previous from profile_streaks where profile_id = pid;
  if found then
    allowed := previous.current_streak + (current_date - previous.updated_at::date) + 1;
    if p_current > allowed then
      raise exception 'streak_invalid' using errcode = '22023';
    end if;
  end if;

  insert into profile_streaks (profile_id, current_streak, best_streak, last_read_day, updated_at)
  values (pid, p_current, p_best, last_day, now())
  on conflict (profile_id) do update
    set current_streak = excluded.current_streak,
        best_streak    = greatest(profile_streaks.best_streak, excluded.best_streak),
        last_read_day  = excluded.last_read_day,
        updated_at     = now();
end;
$$;

-- 4. The leaderboard: profiles by their live streak (then best streak, then who got there first),
--    the top p_limit, plus this device's own place even when it's further down.
--    Returns [{"rank": 1, "username": "...", "avatar": "...", "streak": 12, "best": 20, "me": false}, …]
create or replace function streak_leaderboard(p_device_id uuid, p_limit integer default 50)
returns json
language sql
stable
security definer
set search_path = public
as $$
  with ranked as (
    select p.device_id,
           p.username,
           p.avatar,
           case when streak_alive(s.last_read_day) then s.current_streak else 0 end as streak,
           s.best_streak as best,
           s.updated_at
    from profile_streaks s
    join profiles p on p.id = s.profile_id
  ),
  numbered as (
    select *, rank() over (order by streak desc, best desc) as place,
           row_number() over (order by streak desc, best desc, updated_at asc) as position
    from ranked
    where streak > 0
  )
  select coalesce(json_agg(json_build_object(
           'rank', place, 'username', username, 'avatar', avatar,
           'streak', streak, 'best', best, 'me', device_id = p_device_id
         ) order by position), '[]'::json)
  from numbered
  where position <= least(greatest(p_limit, 1), 100) or device_id = p_device_id;
$$;

revoke all on function save_streak(uuid, integer, integer, integer) from public;
revoke all on function streak_leaderboard(uuid, integer) from public;
grant execute on function save_streak(uuid, integer, integer, integer) to anon, authenticated;
grant execute on function streak_leaderboard(uuid, integer) to anon, authenticated;

commit;

-- Check: the top streaks.
select p.username, s.current_streak, s.best_streak, s.last_read_day, streak_alive(s.last_read_day) as alive
from profile_streaks s join profiles p on p.id = s.profile_id
order by s.current_streak desc limit 20;
