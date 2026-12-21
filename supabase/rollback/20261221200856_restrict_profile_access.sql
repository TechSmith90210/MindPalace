-- WARNING: makes email and sign-in dates publicly readable again. Use only as a last resort.
begin;

drop policy "Owner read" on public.users;
create policy "Public read" on public.users for select using (true);
grant all on public.users, public.mind_blogs, public.mind_fragments to anon, authenticated;

commit;
