-- Minimal stand-in for Supabase roles and auth.uid(), for a throwaway local Postgres only.
create role anon nologin;
create role authenticated nologin;
create role service_role nologin bypassrls;
create schema auth;
create function auth.uid() returns uuid language sql stable
    as $$ select nullif(current_setting('request.jwt.claim.sub', true), '')::uuid $$;
grant usage on schema auth, public to anon, authenticated;
create table auth.users (
    id uuid primary key, email text, created_at timestamptz, last_sign_in_at timestamptz
);
