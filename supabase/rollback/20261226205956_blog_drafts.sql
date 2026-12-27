-- WARNING: makes every draft public. Delete or publish drafts first, and run this only if no
-- released app uses the published column.
begin;

drop policy "Read published or own" on public.mind_blogs;
create policy "Allow all select" on public.mind_blogs for select using (true);
alter table public.mind_blogs drop column published;

notify pgrst, 'reload schema';

commit;
