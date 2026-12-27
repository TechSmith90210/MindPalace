-- Run on a throwaway database after local_stub.sql and all migrations.
\set ON_ERROR_STOP on
create function pg_temp.check_that(ok boolean, label text) returns void language plpgsql as $$
begin
    if ok is not true then raise exception 'FAILED: %', label; end if;
    raise notice 'ok: %', label;
end $$;

insert into public.users (id, display_name) values
    ('00000000-0000-0000-0000-00000000000a', 'a'),
    ('00000000-0000-0000-0000-00000000000b', 'b');

set role authenticated;
set request.jwt.claim.sub = '00000000-0000-0000-0000-00000000000a';
insert into public.mind_blogs (id, author_id, title) values
    ('10000000-0000-0000-0000-000000000001', auth.uid(), 'from an older app');
insert into public.mind_blogs (id, author_id, title, published) values
    ('10000000-0000-0000-0000-000000000002', auth.uid(), 'draft', false);
select pg_temp.check_that((select count(*) = 2 from public.mind_blogs), 'the author reads both');
update public.mind_blogs set title = 'draft 2' where title = 'draft';
select pg_temp.check_that((select count(*) = 1 from public.mind_blogs where title = 'draft 2' and not published), 'editing keeps a draft private');

set request.jwt.claim.sub = '00000000-0000-0000-0000-00000000000b';
select pg_temp.check_that((select array_agg(title)::text = '{"from an older app"}' from public.mind_blogs), 'others read only the published blog');
update public.mind_blogs set published = true;
delete from public.mind_blogs;
reset role;
reset request.jwt.claim.sub;
select pg_temp.check_that((select count(*) = 1 from public.mind_blogs where not published), 'others cannot publish or delete a draft');

set role anon;
select pg_temp.check_that((select count(*) = 1 from public.mind_blogs), 'signed-out readers do not see the draft');
reset role;

set role authenticated;
set request.jwt.claim.sub = '00000000-0000-0000-0000-00000000000a';
update public.mind_blogs set published = true where title = 'draft 2';
set request.jwt.claim.sub = '00000000-0000-0000-0000-00000000000b';
select pg_temp.check_that((select count(*) = 2 from public.mind_blogs), 'everyone reads it once published');
reset role;
