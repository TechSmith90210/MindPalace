-- Additive: app versions already installed keep working, and what they create stays public.
-- Blogs that exist now stay public. Unpublished blogs can be read only by their author.
begin;

alter table public.mind_blogs add column published boolean not null default true;

drop policy "Allow all select" on public.mind_blogs;
create policy "Read published or own" on public.mind_blogs
    for select using (published or (select auth.uid()) = author_id);

notify pgrst, 'reload schema';

commit;
