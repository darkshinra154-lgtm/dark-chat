-- Dark Chat — Complete Supabase PostgreSQL Schema & Row-Level Security (RLS)
-- Paste and run this once in Supabase Dashboard -> SQL Editor -> New query.

create extension if not exists "pgcrypto";

-- Helper: admin check (email owner or admins table)
create table if not exists public.admins (
  user_id uuid primary key references auth.users(id) on delete cascade,
  created_at timestamptz not null default now()
);

alter table public.admins enable row level security;

create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select auth.uid() is not null and (
    exists (select 1 from public.admins a where a.user_id = auth.uid())
    or lower(coalesce(auth.jwt() ->> 'email', '')) = 'darkshinra154@gmail.com'
  );
$$;

drop policy if exists "admins_read_own_or_admin" on public.admins;
create policy "admins_read_own_or_admin" on public.admins
  for select using (user_id = auth.uid() or public.is_admin());

-- User Profiles
create table if not exists public.profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default '',
  username text not null default '',
  bio text not null default '',
  email text not null default '',
  photo_url text not null default '',
  avatar_color_hex text not null default '#00A884',
  account_status text not null default 'active' check (account_status in ('active','suspended','banned')),
  privacy_last_seen text not null default 'everyone',
  privacy_photo text not null default 'everyone',
  privacy_about text not null default 'everyone',
  privacy_read_receipts boolean not null default true,
  privacy_groups text not null default 'everyone',
  silence_unknown_calls boolean not null default false,
  discoverable boolean not null default true,
  online_state text not null default 'online',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.profiles enable row level security;

drop policy if exists "profiles_select_self_admin_or_discoverable" on public.profiles;
create policy "profiles_select_self_admin_or_discoverable" on public.profiles
  for select using (
    auth.uid() is not null and (
      user_id = auth.uid()
      or public.is_admin()
      or discoverable = true
    )
  );

drop policy if exists "profiles_insert_own" on public.profiles;
create policy "profiles_insert_own" on public.profiles
  for insert with check (user_id = auth.uid() and account_status = 'active');

drop policy if exists "profiles_update_own_or_admin" on public.profiles;
create policy "profiles_update_own_or_admin" on public.profiles
  for update using (user_id = auth.uid() or public.is_admin())
  with check (
    public.is_admin()
    or (user_id = auth.uid() and account_status = (select p.account_status from public.profiles p where p.user_id = auth.uid()))
  );

-- Blocked Users
create table if not exists public.blocked_users (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references auth.users(id) on delete cascade,
  blocked_uid text not null,
  display_name text not null default '',
  created_at timestamptz not null default now(),
  unique (owner_id, blocked_uid)
);

alter table public.blocked_users enable row level security;
drop policy if exists "blocked_own_all" on public.blocked_users;
create policy "blocked_own_all" on public.blocked_users
  for all using (owner_id = auth.uid()) with check (owner_id = auth.uid());

-- Linked Devices
create table if not exists public.linked_devices (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  device_name text not null default '',
  platform text not null default 'Android',
  app_version text not null default '2.0',
  active_session boolean not null default true,
  created_at timestamptz not null default now(),
  last_active_at timestamptz not null default now()
);

alter table public.linked_devices enable row level security;
drop policy if exists "devices_own_all" on public.linked_devices;
create policy "devices_own_all" on public.linked_devices
  for all using (user_id = auth.uid()) with check (user_id = auth.uid());

-- Invite Codes
create table if not exists public.invite_codes (
  code text primary key,
  target_type text not null check (target_type in ('conversation','group','community')),
  target_id uuid not null,
  creator_uid uuid not null references auth.users(id) on delete cascade,
  active_flag boolean not null default true,
  created_at timestamptz not null default now()
);

alter table public.invite_codes enable row level security;
drop policy if exists "invite_select_auth" on public.invite_codes;
create policy "invite_select_auth" on public.invite_codes
  for select using (auth.uid() is not null);
drop policy if exists "invite_insert_creator" on public.invite_codes;
create policy "invite_insert_creator" on public.invite_codes
  for insert with check (creator_uid = auth.uid());
drop policy if exists "invite_modify_creator_or_admin" on public.invite_codes;
create policy "invite_modify_creator_or_admin" on public.invite_codes
  for update using (creator_uid = auth.uid() or public.is_admin());
drop policy if exists "invite_delete_creator_or_admin" on public.invite_codes;
create policy "invite_delete_creator_or_admin" on public.invite_codes
  for delete using (creator_uid = auth.uid() or public.is_admin());

-- Conversations
create table if not exists public.conversations (
  id uuid primary key default gen_random_uuid(),
  conversation_type text not null default 'direct',
  title text not null default '',
  description text not null default '',
  member_uids text[] not null default '{}',
  admin_uids text[] not null default '{}',
  creator_uid uuid not null references auth.users(id) on delete cascade,
  invite_code text not null default '',
  community_id text not null default '',
  last_message_text text not null default '',
  last_message_sender_uid text not null default '',
  last_message_kind text not null default 'text',
  pinned_flag boolean not null default false,
  muted_flag boolean not null default false,
  archived_flag boolean not null default false,
  favorite_flag boolean not null default false,
  unread_count bigint not null default 0,
  only_admins_post boolean not null default false,
  disappearing_hours bigint not null default 0,
  avatar_color_hex text not null default '#00A884',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.conversations enable row level security;
drop policy if exists "conv_select_member_or_admin" on public.conversations;
create policy "conv_select_member_or_admin" on public.conversations
  for select using (auth.uid()::text = any(member_uids) or public.is_admin());
drop policy if exists "conv_insert_creator" on public.conversations;
create policy "conv_insert_creator" on public.conversations
  for insert with check (creator_uid = auth.uid() and auth.uid()::text = any(member_uids));
drop policy if exists "conv_update_member_or_admin" on public.conversations;
create policy "conv_update_member_or_admin" on public.conversations
  for update using (auth.uid()::text = any(member_uids) or public.is_admin());
drop policy if exists "conv_delete_creator_or_admin" on public.conversations;
create policy "conv_delete_creator_or_admin" on public.conversations
  for delete using (creator_uid = auth.uid() or public.is_admin());

-- Messages
create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  sender_uid uuid not null references auth.users(id) on delete cascade,
  sender_name text not null default '',
  member_uids text[] not null default '{}',
  body text not null default '',
  kind text not null default 'text',
  media_uri text not null default '',
  reply_to_message_id text not null default '',
  reply_to_preview text not null default '',
  delivery_state text not null default 'sent',
  edited_flag boolean not null default false,
  deleted_for_all boolean not null default false,
  pinned_flag boolean not null default false,
  reactions jsonb not null default '{}'::jsonb,
  poll_question text not null default '',
  poll_options text[] not null default '{}',
  poll_voter_map jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.messages enable row level security;
drop policy if exists "msg_select_member_or_admin" on public.messages;
create policy "msg_select_member_or_admin" on public.messages
  for select using (auth.uid()::text = any(member_uids) or public.is_admin());
drop policy if exists "msg_insert_member" on public.messages;
create policy "msg_insert_member" on public.messages
  for insert with check (sender_uid = auth.uid() and auth.uid()::text = any(member_uids));
drop policy if exists "msg_update_member_or_admin" on public.messages;
create policy "msg_update_member_or_admin" on public.messages
  for update using (auth.uid()::text = any(member_uids) or public.is_admin());
drop policy if exists "msg_delete_sender_or_admin" on public.messages;
create policy "msg_delete_sender_or_admin" on public.messages
  for delete using (sender_uid = auth.uid() or public.is_admin());

-- Communities
create table if not exists public.communities (
  id uuid primary key default gen_random_uuid(),
  name text not null default '',
  description text not null default '',
  creator_uid uuid not null references auth.users(id) on delete cascade,
  admin_uids text[] not null default '{}',
  member_uids text[] not null default '{}',
  sub_group_ids text[] not null default '{}',
  invite_code text not null default '',
  avatar_color_hex text not null default '#2B7DE9',
  announcement_text text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.communities enable row level security;
drop policy if exists "comm_select_member_or_admin" on public.communities;
create policy "comm_select_member_or_admin" on public.communities
  for select using (auth.uid()::text = any(member_uids) or public.is_admin());
drop policy if exists "comm_insert_creator" on public.communities;
create policy "comm_insert_creator" on public.communities
  for insert with check (creator_uid = auth.uid() and auth.uid()::text = any(member_uids));
drop policy if exists "comm_update_member_or_admin" on public.communities;
create policy "comm_update_member_or_admin" on public.communities
  for update using (auth.uid()::text = any(member_uids) or public.is_admin());
drop policy if exists "comm_delete_creator_or_admin" on public.communities;
create policy "comm_delete_creator_or_admin" on public.communities
  for delete using (creator_uid = auth.uid() or public.is_admin());

-- Public Channels & Posts
create table if not exists public.channels (
  id uuid primary key default gen_random_uuid(),
  name text not null default '',
  description text not null default '',
  creator_uid uuid not null references auth.users(id) on delete cascade,
  admin_uids text[] not null default '{}',
  follower_uids text[] not null default '{}',
  follower_count bigint not null default 0,
  public_flag boolean not null default true,
  verified_flag boolean not null default false,
  category text not null default 'General',
  avatar_color_hex text not null default '#8B5CF6',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.channels enable row level security;
drop policy if exists "ch_select_auth" on public.channels;
create policy "ch_select_auth" on public.channels
  for select using (auth.uid() is not null and (public_flag = true or auth.uid()::text = any(admin_uids) or public.is_admin()));
drop policy if exists "ch_insert_creator" on public.channels;
create policy "ch_insert_creator" on public.channels
  for insert with check (creator_uid = auth.uid() and verified_flag = false);
drop policy if exists "ch_update_auth" on public.channels;
create policy "ch_update_auth" on public.channels
  for update using (auth.uid() is not null and (public_flag = true or auth.uid()::text = any(admin_uids) or public.is_admin()));
drop policy if exists "ch_delete_creator_or_admin" on public.channels;
create policy "ch_delete_creator_or_admin" on public.channels
  for delete using (creator_uid = auth.uid() or public.is_admin());

create table if not exists public.channel_posts (
  id uuid primary key default gen_random_uuid(),
  channel_id uuid not null references public.channels(id) on delete cascade,
  author_uid uuid not null references auth.users(id) on delete cascade,
  author_name text not null default '',
  body text not null default '',
  kind text not null default 'text',
  media_uri text not null default '',
  pinned_flag boolean not null default false,
  reaction_count bigint not null default 0,
  public_flag boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.channel_posts enable row level security;
drop policy if exists "post_select_auth" on public.channel_posts;
create policy "post_select_auth" on public.channel_posts
  for select using (auth.uid() is not null and (public_flag = true or public.is_admin()));
drop policy if exists "post_insert_admin" on public.channel_posts;
create policy "post_insert_admin" on public.channel_posts
  for insert with check (
    author_uid = auth.uid()
    and exists (select 1 from public.channels c where c.id = channel_id and auth.uid()::text = any(c.admin_uids))
  );
drop policy if exists "post_update_auth" on public.channel_posts;
create policy "post_update_auth" on public.channel_posts
  for update using (auth.uid() is not null and (public_flag = true or public.is_admin()));
drop policy if exists "post_delete_admin" on public.channel_posts;
create policy "post_delete_admin" on public.channel_posts
  for delete using (
    public.is_admin()
    or exists (select 1 from public.channels c where c.id = channel_id and auth.uid()::text = any(c.admin_uids))
  );

-- 24h Statuses
create table if not exists public.statuses (
  id uuid primary key default gen_random_uuid(),
  author_uid uuid not null references auth.users(id) on delete cascade,
  author_name text not null default '',
  caption text not null default '',
  bg_color_hex text not null default '#0B3F36',
  privacy text not null default 'everyone',
  viewer_uids text[] not null default '{}',
  reaction_count bigint not null default 0,
  active_flag boolean not null default true,
  expires_at_millis bigint not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.statuses enable row level security;
drop policy if exists "status_select_auth" on public.statuses;
create policy "status_select_auth" on public.statuses
  for select using (auth.uid() is not null and (active_flag = true or author_uid = auth.uid() or public.is_admin()));
drop policy if exists "status_insert_owner" on public.statuses;
create policy "status_insert_owner" on public.statuses
  for insert with check (author_uid = auth.uid() and active_flag = true);
drop policy if exists "status_update_auth" on public.statuses;
create policy "status_update_auth" on public.statuses
  for update using (auth.uid() is not null and (active_flag = true or author_uid = auth.uid() or public.is_admin()));
drop policy if exists "status_delete_owner_or_admin" on public.statuses;
create policy "status_delete_owner_or_admin" on public.statuses
  for delete using (author_uid = auth.uid() or public.is_admin());

-- Call Logs
create table if not exists public.calls (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  peer_name text not null default '',
  peer_uid text not null default '',
  call_type text not null default 'voice',
  direction text not null default 'outgoing',
  duration_seconds bigint not null default 0,
  status_label text not null default 'Ready',
  created_at timestamptz not null default now()
);

alter table public.calls enable row level security;
drop policy if exists "calls_own_or_admin" on public.calls;
create policy "calls_own_or_admin" on public.calls
  for all using (user_id = auth.uid() or public.is_admin())
  with check (user_id = auth.uid() or public.is_admin());

-- Moderation Reports
create table if not exists public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_uid uuid not null references auth.users(id) on delete cascade,
  reporter_name text not null default '',
  target_type text not null default 'user',
  target_id text not null default '',
  target_label text not null default '',
  reason text not null default 'spam',
  details text not null default '',
  attached_snippet text not null default '',
  review_status text not null default 'open',
  decision_note text not null default '',
  reviewer_uid text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.reports enable row level security;
drop policy if exists "reports_select_own_or_admin" on public.reports;
create policy "reports_select_own_or_admin" on public.reports
  for select using (reporter_uid = auth.uid() or public.is_admin());
drop policy if exists "reports_insert_own" on public.reports;
create policy "reports_insert_own" on public.reports
  for insert with check (reporter_uid = auth.uid() and review_status = 'open');
drop policy if exists "reports_update_admin" on public.reports;
create policy "reports_update_admin" on public.reports
  for update using (public.is_admin());

-- Admin Audit Logs (immutable)
create table if not exists public.admin_logs (
  id uuid primary key default gen_random_uuid(),
  actor_uid uuid not null references auth.users(id) on delete cascade,
  actor_email text not null default '',
  action text not null default '',
  target_type text not null default '',
  target_id text not null default '',
  note text not null default '',
  created_at timestamptz not null default now()
);

alter table public.admin_logs enable row level security;
drop policy if exists "admin_logs_select_admin" on public.admin_logs;
create policy "admin_logs_select_admin" on public.admin_logs
  for select using (public.is_admin());
drop policy if exists "admin_logs_insert_admin" on public.admin_logs;
create policy "admin_logs_insert_admin" on public.admin_logs
  for insert with check (public.is_admin() and actor_uid = auth.uid());

-- RPC: safe self-join using invite code (prevents non-members tampering with other fields)
create or replace function public.join_by_invite_code(raw_code text)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_code text := upper(trim(coalesce(raw_code, '')));
  v_inv record;
  v_uid text := auth.uid()::text;
begin
  if auth.uid() is null then
    raise exception 'Authentication required';
  end if;
  if length(v_code) < 4 then
    raise exception 'Invalid invite code';
  end if;
  select * into v_inv from public.invite_codes where code = v_code and active_flag = true limit 1;
  if not found then
    raise exception 'Invite code not found or inactive';
  end if;
  if v_inv.target_type = 'community' then
    update public.communities
      set member_uids = (select array_agg(distinct u) from unnest(member_uids || v_uid) as u),
          updated_at = now()
      where id = v_inv.target_id;
  else
    update public.conversations
      set member_uids = (select array_agg(distinct u) from unnest(member_uids || v_uid) as u),
          updated_at = now()
      where id = v_inv.target_id;
  end if;
  return jsonb_build_object('target_type', v_inv.target_type, 'target_id', v_inv.target_id::text);
end;
$$;

grant execute on function public.join_by_invite_code(text) to authenticated;

-- Enable Supabase Realtime on core messaging tables
do $$
declare
  tbl text;
begin
  foreach tbl in array array['conversations','messages','communities','channels','channel_posts','statuses','calls','reports','profiles'] loop
    begin
      execute format('alter publication supabase_realtime add table public.%I', tbl);
    exception when duplicate_object then null;
    end;
  end loop;
end $$;
