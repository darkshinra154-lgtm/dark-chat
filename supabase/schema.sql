-- ============================================================================
-- DARK CHAT — SUPABASE POSTGRESQL SCHEMA & ZERO-TRUST RLS POLICIES
-- Run this script inside Supabase Dashboard -> SQL Editor
-- ============================================================================

create extension if not exists "pgcrypto";

-- 1. Admins Registry (server-managed ONLY; clients cannot insert/update/delete)
create table if not exists public.admins (
  user_id uuid primary key references auth.users(id) on delete cascade,
  role text not null default 'admin' check (role in ('super_admin','admin','moderator','support')),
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
  select exists (select 1 from public.admins where user_id = auth.uid())
      or lower(coalesce(auth.jwt() ->> 'email', '')) = 'darkshinra154@gmail.com';
$$;

create policy "admins_read_self_or_admin" on public.admins
  for select to authenticated
  using (user_id = auth.uid() or public.is_admin());

-- 2. Profiles (private fields + public discoverable columns)
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null check (char_length(display_name) between 1 and 60),
  username text not null unique check (char_length(username) between 3 and 30),
  bio text not null default '' check (char_length(bio) <= 200),
  email text not null default '' check (char_length(email) <= 120),
  photo_url text not null default '' check (char_length(photo_url) <= 500),
  avatar_color_hex text not null default '#00A884',
  account_status text not null default 'active' check (account_status in ('active','suspended','banned')),
  privacy_last_seen text not null default 'everyone' check (privacy_last_seen in ('everyone','contacts','nobody')),
  privacy_photo text not null default 'everyone' check (privacy_photo in ('everyone','contacts','nobody')),
  privacy_about text not null default 'everyone' check (privacy_about in ('everyone','contacts','nobody')),
  privacy_read_receipts boolean not null default true,
  privacy_groups text not null default 'everyone' check (privacy_groups in ('everyone','contacts','nobody')),
  silence_unknown_calls boolean not null default false,
  online_state text not null default 'online' check (online_state in ('online','away','offline')),
  discoverable boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
alter table public.profiles enable row level security;

create policy "profiles_select_self_or_admin" on public.profiles
  for select to authenticated
  using (id = auth.uid() or public.is_admin());

create policy "profiles_insert_self" on public.profiles
  for insert to authenticated
  with check (id = auth.uid() and account_status = 'active');

create policy "profiles_update_self" on public.profiles
  for update to authenticated
  using (id = auth.uid())
  with check (
    id = auth.uid()
    and account_status = (select p.account_status from public.profiles p where p.id = auth.uid())
  );

create policy "profiles_update_admin" on public.profiles
  for update to authenticated
  using (public.is_admin())
  with check (public.is_admin());

-- Non-PII public directory view/table
create table if not exists public.public_profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null,
  username text not null unique,
  bio text not null default '',
  avatar_color_hex text not null default '#00A884',
  online_state text not null default 'online',
  discoverable boolean not null default true,
  updated_at timestamptz not null default now()
);
alter table public.public_profiles enable row level security;

create policy "public_profiles_read_discoverable" on public.public_profiles
  for select to authenticated
  using (discoverable = true or id = auth.uid());

create policy "public_profiles_upsert_self" on public.public_profiles
  for insert to authenticated
  with check (id = auth.uid());

create policy "public_profiles_update_self" on public.public_profiles
  for update to authenticated
  using (id = auth.uid())
  with check (id = auth.uid());

-- 3. Blocked Users
create table if not exists public.blocked_users (
  owner_id uuid not null references auth.users(id) on delete cascade,
  blocked_uid text not null,
  display_name text not null check (char_length(display_name) between 1 and 60),
  created_at timestamptz not null default now(),
  primary key (owner_id, blocked_uid)
);
alter table public.blocked_users enable row level security;

create policy "blocked_users_owner_all" on public.blocked_users
  for all to authenticated
  using (owner_id = auth.uid())
  with check (owner_id = auth.uid());

-- 4. Linked Devices
create table if not exists public.linked_devices (
  id text primary key,
  owner_id uuid not null references auth.users(id) on delete cascade,
  device_name text not null check (char_length(device_name) between 1 and 80),
  platform text not null default 'Android',
  app_version text not null default '1.0',
  active_session boolean not null default true,
  created_at timestamptz not null default now(),
  last_active_at timestamptz not null default now()
);
alter table public.linked_devices enable row level security;

create policy "linked_devices_owner_all" on public.linked_devices
  for all to authenticated
  using (owner_id = auth.uid())
  with check (owner_id = auth.uid());

-- 5. Conversations & Messages
create table if not exists public.conversations (
  id uuid primary key default gen_random_uuid(),
  conversation_type text not null check (conversation_type in ('direct','group','announcement')),
  title text not null check (char_length(title) between 1 and 80),
  description text not null default '' check (char_length(description) <= 300),
  member_uids text[] not null,
  admin_uids text[] not null,
  creator_uid text not null,
  invite_code text,
  community_id uuid,
  last_message_text text not null default '',
  last_message_sender_uid text,
  last_message_kind text not null default 'text',
  pinned_flag boolean not null default false,
  muted_flag boolean not null default false,
  archived_flag boolean not null default false,
  favorite_flag boolean not null default false,
  unread_count int not null default 0 check (unread_count >= 0),
  only_admins_post boolean not null default false,
  disappearing_hours int not null default 0 check (disappearing_hours between 0 and 720),
  avatar_color_hex text not null default '#00A884',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists idx_conversations_members on public.conversations using gin(member_uids);
create index if not exists idx_conversations_updated on public.conversations(updated_at desc);
alter table public.conversations enable row level security;

create policy "conversations_member_select" on public.conversations
  for select to authenticated
  using (auth.uid()::text = any(member_uids) or public.is_admin());

create policy "conversations_creator_insert" on public.conversations
  for insert to authenticated
  with check (creator_uid = auth.uid()::text and auth.uid()::text = any(member_uids));

create policy "conversations_member_update" on public.conversations
  for update to authenticated
  using (auth.uid()::text = any(member_uids) or public.is_admin())
  with check (auth.uid()::text = any(member_uids) or public.is_admin());

create policy "conversations_creator_delete" on public.conversations
  for delete to authenticated
  using (creator_uid = auth.uid()::text or public.is_admin());

create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  sender_uid text not null,
  sender_name text not null,
  member_uids text[] not null,
  body text not null default '' check (char_length(body) <= 2000),
  kind text not null default 'text' check (kind in ('text','image','poll','link','contact','system')),
  media_uri text not null default '',
  reply_to_message_id text,
  reply_to_preview text,
  delivery_state text not null default 'sent' check (delivery_state in ('sending','sent','delivered','read')),
  edited_flag boolean not null default false,
  deleted_for_all boolean not null default false,
  pinned_flag boolean not null default false,
  reactions jsonb not null default '{}'::jsonb,
  poll_question text,
  poll_options text[] not null default '{}',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists idx_messages_conv_created on public.messages(conversation_id, created_at asc);
alter table public.messages enable row level security;

create policy "messages_member_select" on public.messages
  for select to authenticated
  using (auth.uid()::text = any(member_uids) or public.is_admin());

create policy "messages_member_insert" on public.messages
  for insert to authenticated
  with check (sender_uid = auth.uid()::text and auth.uid()::text = any(member_uids));

create policy "messages_member_update" on public.messages
  for update to authenticated
  using (auth.uid()::text = any(member_uids) or public.is_admin())
  with check (auth.uid()::text = any(member_uids) or public.is_admin());

create policy "messages_sender_delete" on public.messages
  for delete to authenticated
  using (sender_uid = auth.uid()::text or public.is_admin());

-- 6. Communities
create table if not exists public.communities (
  id uuid primary key default gen_random_uuid(),
  name text not null check (char_length(name) between 1 and 80),
  description text not null default '' check (char_length(description) <= 400),
  creator_uid text not null,
  admin_uids text[] not null,
  member_uids text[] not null,
  sub_group_ids text[] not null default '{}',
  invite_code text,
  avatar_color_hex text not null default '#2B7DE9',
  announcement_text text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
alter table public.communities enable row level security;

create policy "communities_select" on public.communities
  for select to authenticated
  using (auth.uid()::text = any(member_uids) or public.is_admin());

create policy "communities_insert" on public.communities
  for insert to authenticated
  with check (creator_uid = auth.uid()::text and auth.uid()::text = any(member_uids));

create policy "communities_update" on public.communities
  for update to authenticated
  using (auth.uid()::text = any(admin_uids) or auth.uid()::text = any(member_uids) or public.is_admin());

-- 7. Channels & Channel Posts
create table if not exists public.channels (
  id uuid primary key default gen_random_uuid(),
  name text not null check (char_length(name) between 1 and 80),
  description text not null default '' check (char_length(description) <= 400),
  creator_uid text not null,
  admin_uids text[] not null,
  follower_uids text[] not null default '{}',
  follower_count int not null default 0 check (follower_count >= 0),
  public_flag boolean not null default true,
  verified_flag boolean not null default false,
  category text not null default 'General',
  avatar_color_hex text not null default '#8B5CF6',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
alter table public.channels enable row level security;

create policy "channels_public_select" on public.channels
  for select to authenticated
  using (public_flag = true or auth.uid()::text = any(admin_uids) or public.is_admin());

create policy "channels_create" on public.channels
  for insert to authenticated
  with check (creator_uid = auth.uid()::text and verified_flag = false);

create policy "channels_follow_or_admin_update" on public.channels
  for update to authenticated
  using (public_flag = true or auth.uid()::text = any(admin_uids) or public.is_admin());

create table if not exists public.channel_posts (
  id uuid primary key default gen_random_uuid(),
  channel_id uuid not null references public.channels(id) on delete cascade,
  author_uid text not null,
  author_name text not null,
  body text not null check (char_length(body) between 1 and 2000),
  kind text not null default 'text' check (kind in ('text','poll','image')),
  media_uri text not null default '',
  pinned_flag boolean not null default false,
  reaction_count int not null default 0 check (reaction_count >= 0),
  public_flag boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
alter table public.channel_posts enable row level security;

create policy "channel_posts_select" on public.channel_posts
  for select to authenticated
  using (public_flag = true or public.is_admin());

create policy "channel_posts_admin_insert" on public.channel_posts
  for insert to authenticated
  with check (
    author_uid = auth.uid()::text
    and exists (
      select 1 from public.channels c
      where c.id = channel_id and auth.uid()::text = any(c.admin_uids)
    )
  );

create policy "channel_posts_react_update" on public.channel_posts
  for update to authenticated
  using (public_flag = true or public.is_admin());

-- 8. Statuses (24-hour expiry)
create table if not exists public.statuses (
  id uuid primary key default gen_random_uuid(),
  author_uid text not null,
  author_name text not null,
  caption text not null check (char_length(caption) between 1 and 400),
  bg_color_hex text not null default '#0B3F36',
  privacy text not null default 'everyone' check (privacy in ('everyone','contacts','selected')),
  viewer_uids text[] not null default '{}',
  reaction_count int not null default 0 check (reaction_count >= 0),
  active_flag boolean not null default true,
  expires_at_millis bigint not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
alter table public.statuses enable row level security;

create policy "statuses_select_active" on public.statuses
  for select to authenticated
  using (active_flag = true);

create policy "statuses_insert_self" on public.statuses
  for insert to authenticated
  with check (author_uid = auth.uid()::text and active_flag = true);

create policy "statuses_update_view_or_author" on public.statuses
  for update to authenticated
  using (active_flag = true or author_uid = auth.uid()::text or public.is_admin());

create policy "statuses_delete_author_or_admin" on public.statuses
  for delete to authenticated
  using (author_uid = auth.uid()::text or public.is_admin());

-- 9. Call Logs
create table if not exists public.calls (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  peer_name text not null check (char_length(peer_name) between 1 and 60),
  peer_uid text,
  call_type text not null check (call_type in ('voice','video')),
  direction text not null check (direction in ('outgoing','incoming','missed')),
  duration_seconds int not null default 0 check (duration_seconds >= 0),
  status_label text not null default 'WebRTC TURN Required',
  created_at timestamptz not null default now()
);
alter table public.calls enable row level security;

create policy "calls_owner_all" on public.calls
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

-- 10. Moderation Reports
create table if not exists public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_uid uuid not null references auth.users(id) on delete cascade,
  reporter_name text not null,
  target_type text not null check (target_type in ('user','message','group','channel')),
  target_id text not null,
  target_label text not null,
  reason text not null check (reason in ('spam','fraud','impersonation','abuse','illegal','harassment','fake')),
  details text not null default '',
  attached_snippet text,
  review_status text not null default 'open' check (review_status in ('open','reviewing','resolved','dismissed')),
  decision_note text,
  reviewer_uid text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
alter table public.reports enable row level security;

create policy "reports_select_reporter_or_admin" on public.reports
  for select to authenticated
  using (reporter_uid = auth.uid() or public.is_admin());

create policy "reports_insert_self" on public.reports
  for insert to authenticated
  with check (reporter_uid = auth.uid() and review_status = 'open');

create policy "reports_update_admin" on public.reports
  for update to authenticated
  using (public.is_admin())
  with check (public.is_admin());

-- 11. Immutable Admin Audit Logs
create table if not exists public.admin_logs (
  id uuid primary key default gen_random_uuid(),
  actor_uid uuid not null references auth.users(id) on delete cascade,
  actor_email text,
  action text not null,
  target_type text not null,
  target_id text not null,
  note text not null default '',
  created_at timestamptz not null default now()
);
alter table public.admin_logs enable row level security;

create policy "admin_logs_select_admin" on public.admin_logs
  for select to authenticated
  using (public.is_admin());

create policy "admin_logs_insert_admin" on public.admin_logs
  for insert to authenticated
  with check (public.is_admin() and actor_uid = auth.uid());

-- Atomic RPC helper for channel post reactions
create or replace function public.increment_channel_post_reaction(p_post_id uuid)
returns void language plpgsql security definer as $$
begin
  update public.channel_posts
  set reaction_count = reaction_count + 1, updated_at = now()
  where id = p_post_id and public_flag = true;
end;
$$;

-- Enable Realtime replication on key chat tables
alter publication supabase_realtime add table public.conversations;
alter publication supabase_realtime add table public.messages;
alter publication supabase_realtime add table public.channels;
alter publication supabase_realtime add table public.channel_posts;
alter publication supabase_realtime add table public.statuses;
