-- Run on a throwaway database after local_stub.sql and all migrations.
\set ON_ERROR_STOP on
insert into public.users (id, display_name, email, bio) values
    ('00000000-0000-0000-0000-00000000000a', 'a', 'a@example.test', 'bio a'),
    ('00000000-0000-0000-0000-00000000000b', 'b', 'b@example.test', 'bio b');
insert into public.mind_blogs (id, author_id, title) values
    ('10000000-0000-0000-0000-00000000000a', '00000000-0000-0000-0000-00000000000a', 'blog a');
insert into public.mind_fragments (id, user_id, title) values
    ('20000000-0000-0000-0000-00000000000a', '00000000-0000-0000-0000-00000000000a', 'fragment a');

create function pg_temp.denied(stmt text) returns void language plpgsql as $$
begin
    execute stmt;
    raise exception 'allowed but should be denied: %', stmt;
exception when insufficient_privilege then null;
end $$;
create function pg_temp.check_that(ok boolean, label text) returns void language plpgsql as $$
begin
    if ok is not true then raise exception 'FAILED: %', label; end if;
    raise notice 'ok: %', label;
end $$;

set role anon;
select pg_temp.denied('select email from public.users');
select pg_temp.denied('select * from public.mind_fragments');
select pg_temp.denied('update public.public_profiles set display_name = ''x''');
select pg_temp.denied('delete from public.public_profiles');
select pg_temp.check_that((select count(*) = 2 from public.public_profiles), 'anon reads public profiles');
select pg_temp.check_that((select count(*) = 1 from public.mind_blogs), 'anon reads blogs');
reset role;

set role authenticated;
set request.jwt.claim.sub = '00000000-0000-0000-0000-00000000000a';
select pg_temp.check_that((select array_agg(email)::text = '{a@example.test}' from public.users), 'A reads only its own private row');
select pg_temp.check_that((select count(*) = 1 from public.mind_fragments), 'A reads its fragment');

set request.jwt.claim.sub = '00000000-0000-0000-0000-00000000000b';
select pg_temp.check_that((select count(*) = 0 from public.users where display_name = 'a'), 'B cannot read A private row');
select pg_temp.check_that((select bio = 'bio a' from public.public_profiles where display_name = 'a'), 'B reads A public profile');
select pg_temp.check_that((select count(*) = 0 from public.mind_fragments), 'B cannot read A fragment');
update public.mind_fragments set title = 'x';
delete from public.mind_fragments;
update public.mind_blogs set title = 'x';
delete from public.mind_blogs;
update public.users set display_name = 'x' where id = '00000000-0000-0000-0000-00000000000a';
select pg_temp.denied('update public.public_profiles set display_name = ''x''');
reset role;

select pg_temp.check_that((select title = 'fragment a' from public.mind_fragments), 'B cannot change A fragment');
select pg_temp.check_that((select title = 'blog a' from public.mind_blogs), 'B cannot change A blog');
select pg_temp.check_that((select count(*) = 1 from public.users where display_name = 'a'), 'B cannot change A profile');
