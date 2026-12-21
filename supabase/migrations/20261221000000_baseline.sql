-- Baseline of the public schema as inspected on the live project on 22 December 2026,
-- reconstructed from the system catalogs. These objects already exist there:
-- record this migration as applied; do not run it against the live database.
-- No public triggers or functions existed at inspection time.

create table public.users (
    id uuid not null,
    display_name text,
    avatar_id character varying,
    email character varying,
    created_at date,
    last_signed_in date,
    bio text,
    constraint users_pkey primary key (id)
);

create table public.mind_blogs (
    id uuid not null,
    author_id uuid,
    title character varying,
    description character varying,
    content jsonb,
    publish_date timestamp without time zone,
    last_updated timestamp without time zone,
    constraint mind_blog_posts_pkey primary key (id),
    constraint mind_blog_posts_author_id_fkey foreign key (author_id) references public.users (id)
);

create table public.mind_fragments (
    id uuid not null,
    user_id uuid,
    title character varying,
    content jsonb,
    created_at timestamp without time zone,
    last_updated timestamp without time zone,
    last_opened_at timestamp without time zone,
    constraint mind_fragments_pkey primary key (id),
    constraint mind_fragments_user_id_fkey foreign key (user_id) references public.users (id)
);

alter table public.users enable row level security;
alter table public.mind_blogs enable row level security;
alter table public.mind_fragments enable row level security;

grant all on public.users, public.mind_blogs, public.mind_fragments to anon, authenticated, service_role;

create policy "Public read" on public.users for select using (true);
create policy "Users can insert their own profile" on public.users for insert with check (auth.uid() = id);
create policy "Self update" on public.users for update using (auth.uid() = id);

create policy "Allow all select" on public.mind_blogs for select using (true);
create policy "Allow inserts for authenticated users" on public.mind_blogs for insert with check (auth.uid() = author_id);
create policy "Allow update if author_id matches user" on public.mind_blogs for update using (auth.uid() = author_id) with check (auth.uid() = author_id);
create policy "Allow delete if author_id matches user" on public.mind_blogs for delete using (auth.uid() = author_id);

create policy "Users can read their fragments" on public.mind_fragments for select using (auth.uid() = user_id);
create policy "Users can insert their fragments" on public.mind_fragments for insert with check (auth.uid() = user_id);
create policy "Users can update their fragments" on public.mind_fragments for update using (auth.uid() = user_id);
create policy "Users can delete their fragments" on public.mind_fragments for delete using (auth.uid() = user_id);
