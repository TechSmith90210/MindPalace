-- Run only if no released app relies on onboarding_completed. Backfilled rows are kept.
drop trigger on_auth_user_created on auth.users;
drop function public.handle_new_user();
alter table public.users drop column onboarding_completed;
notify pgrst, 'reload schema';
