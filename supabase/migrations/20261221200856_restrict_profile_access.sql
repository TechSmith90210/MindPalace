-- Breaking for app versions that read other people's rows from public.users.
begin;

drop policy "Public read" on public.users;
create policy "Owner read" on public.users
    for select to authenticated using ((select auth.uid()) = id);

revoke all on public.users, public.mind_fragments from anon;
revoke insert, update, delete, truncate, references, trigger on public.mind_blogs from anon;
revoke delete, truncate, references, trigger on public.users from authenticated;
revoke truncate, references, trigger on public.mind_blogs, public.mind_fragments from authenticated;

commit;
