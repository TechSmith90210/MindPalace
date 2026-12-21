-- Additive: app versions already installed keep working.
-- Creates a profile for every new account and records whether onboarding is finished.
alter table public.users add column onboarding_completed boolean not null default false;

create function public.handle_new_user() returns trigger
    language plpgsql security definer set search_path = ''
as $$
begin
    insert into public.users (id, email, created_at, last_signed_in, display_name, avatar_id, bio)
    values (new.id, coalesce(new.email, ''), coalesce(new.created_at, now())::date,
            coalesce(new.last_sign_in_at, new.created_at, now())::date, '', '', '')
    on conflict (id) do nothing;
    return new;
end $$;

revoke all on function public.handle_new_user() from public, anon, authenticated;

create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- Backfill only accounts that have no profile. Existing rows keep their values.
insert into public.users (id, email, created_at, last_signed_in, display_name, avatar_id, bio)
select id, coalesce(email, ''), coalesce(created_at, now())::date,
       coalesce(last_sign_in_at, created_at, now())::date, '', '', ''
from auth.users
on conflict (id) do nothing;

update public.users set onboarding_completed = true
where coalesce(display_name, '') <> '' and coalesce(avatar_id, '') <> '';

notify pgrst, 'reload schema';
