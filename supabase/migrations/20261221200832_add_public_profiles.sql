-- Additive: existing app versions are unaffected.
-- The view deliberately runs with its owner's rights so that it can expose these four
-- columns of every profile once public.users becomes owner-only.
begin;

create view public.public_profiles
    with (security_invoker = false, security_barrier = true)
    as select id, display_name, avatar_id, bio from public.users;

-- A simple view is updatable and would bypass row level security, so allow reads only.
revoke all on public.public_profiles from public, anon, authenticated;
grant select on public.public_profiles to anon, authenticated;

notify pgrst, 'reload schema';

commit;
