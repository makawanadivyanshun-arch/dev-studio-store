-- Dev Studio Store public catalog schema. Apply in Supabase SQL editor.
create extension if not exists pgcrypto;

create table if not exists public.apps (
  id text primary key,
  name text not null check (char_length(trim(name)) between 1 and 120),
  package_name text not null default '',
  logo_url text,
  description text not null default '',
  version text not null default '',
  download_url text not null check (download_url ~ '^https://'),
  source_type text not null default 'Supabase' check (source_type in ('GitHub','F-Droid','Supabase')),
  category text not null default 'Tools',
  author text not null default 'Unknown',
  views bigint not null default 0 check (views >= 0),
  downloads bigint not null default 0 check (downloads >= 0),
  rating numeric(3,2) not null default 0 check (rating between 0 and 5),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.reviews (
  id uuid primary key default gen_random_uuid(),
  app_id text not null references public.apps(id) on delete cascade,
  author text not null check (char_length(trim(author)) between 2 and 40),
  rating integer not null check (rating between 1 and 5),
  comment text not null check (char_length(trim(comment)) between 5 and 500),
  created_at timestamptz not null default now(),
  constraint reviews_no_links check (comment !~* '(https?://|www\.)'),
  constraint reviews_no_repeated_chars check (comment !~ '(.)\1{7,}')
);
create or replace function public.refresh_app_rating() returns trigger
language plpgsql security definer set search_path = public as $$
declare target_app_id text;
begin
  if tg_op = 'DELETE' then target_app_id := old.app_id; else target_app_id := new.app_id; end if;
  update public.apps set rating = coalesce((select round(avg(r.rating)::numeric, 2) from public.reviews r where r.app_id = target_app_id), 0), updated_at = now()
  where id = target_app_id;
  if tg_op = 'DELETE' then return old; else return new; end if;
end; $$;
drop trigger if exists reviews_refresh_rating on public.reviews;
create trigger reviews_refresh_rating after insert or update or delete on public.reviews
for each row execute function public.refresh_app_rating();

create index if not exists apps_category_idx on public.apps(category);
create index if not exists apps_package_idx on public.apps(lower(package_name));
create index if not exists reviews_app_created_idx on public.reviews(app_id, created_at desc);
create unique index if not exists reviews_duplicate_guard_idx on public.reviews(app_id, lower(author), md5(lower(trim(comment))));

alter table public.apps enable row level security;
alter table public.reviews enable row level security;
drop policy if exists apps_public_read on public.apps;
create policy apps_public_read on public.apps for select to anon, authenticated using (true);
drop policy if exists reviews_public_read on public.reviews;
create policy reviews_public_read on public.reviews for select to anon, authenticated using (true);
drop policy if exists reviews_public_insert on public.reviews;
create policy reviews_public_insert on public.reviews for insert to anon, authenticated with check (
  char_length(trim(author)) between 2 and 40 and rating between 1 and 5 and
  char_length(trim(comment)) between 5 and 500 and comment !~* '(https?://|www\.)'
);
grant select on public.apps, public.reviews to anon, authenticated;
grant insert on public.reviews to anon, authenticated;

create or replace function public.increment_app_views(p_app_id text) returns bigint
language plpgsql security definer set search_path = public as $$
declare current_views bigint;
begin
  if p_app_id is null or char_length(trim(p_app_id)) not between 1 and 180 then raise exception 'invalid app id'; end if;
  update public.apps set views = views + 1, updated_at = now() where id = p_app_id returning views into current_views;
  if current_views is null then raise exception 'app not found'; end if;
  return current_views;
end; $$;

create or replace function public.increment_app_downloads(p_app_id text) returns bigint
language plpgsql security definer set search_path = public as $$
declare current_downloads bigint;
begin
  if p_app_id is null or char_length(trim(p_app_id)) not between 1 and 180 then raise exception 'invalid app id'; end if;
  update public.apps set downloads = downloads + 1, updated_at = now() where id = p_app_id returning downloads into current_downloads;
  if current_downloads is null then raise exception 'app not found'; end if;
  return current_downloads;
end; $$;
revoke all on function public.increment_app_views(text) from public;
revoke all on function public.increment_app_downloads(text) from public;
grant execute on function public.increment_app_views(text) to anon, authenticated;
grant execute on function public.increment_app_downloads(text) to anon, authenticated;

-- RLS note: anonymous clients can read catalog/reviews and submit constrained reviews only.
-- Do not expose service_role keys in Android. Use Edge Functions/rate limiting for stronger anti-abuse.
