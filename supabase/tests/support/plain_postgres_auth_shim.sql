-- Main author(s): Caio (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: test code, whole file

-- Only for a disposable plain-Postgres container (not Supabase). Supabase already
-- provides these roles, auth.users and auth.uid(). Run this once before the migrations
-- so the SQL tests can run without the Supabase CLI.
create role anon nologin;
create role authenticated nologin;
create role service_role nologin bypassrls;

create schema auth;
-- is_anonymous and deleted_at exist on Supabase's auth.users; the achievements migration reads them.
create table auth.users (
    id uuid primary key,
    is_anonymous boolean not null default false,
    deleted_at timestamptz
);

-- Same lookup order as Supabase's auth.uid().
create function auth.uid() returns uuid
language sql stable
as $$
    select coalesce(
        nullif(current_setting('request.jwt.claim.sub', true), ''),
        (nullif(current_setting('request.jwt.claims', true), '')::jsonb ->> 'sub')
    )::uuid;
$$;

grant usage on schema auth to anon, authenticated;
-- Same lookup as Supabase's auth.jwt(): the request's JWT claims.
create function auth.jwt() returns jsonb
language sql stable
as $$
    select coalesce(
        nullif(current_setting('request.jwt.claims', true), '')::jsonb,
        jsonb_build_object('sub', nullif(current_setting('request.jwt.claim.sub', true), ''), 'is_anonymous', false)
    );
$$;

grant execute on function auth.uid() to anon, authenticated;
grant execute on function auth.jwt() to anon, authenticated;
grant usage on schema public to anon, authenticated;
