-- Run on a throwaway database after local_stub.sql and all migrations.
\set ON_ERROR_STOP on
create function pg_temp.check_that(ok boolean, label text) returns void language plpgsql as $$
begin
    if ok is not true then raise exception 'FAILED: %', label; end if;
    raise notice 'ok: %', label;
end $$;

insert into auth.users (id, email, created_at)
values ('00000000-0000-0000-0000-00000000000c', 'c@example.test', now());
select pg_temp.check_that(
    (select not onboarding_completed and display_name = '' from public.users
     where id = '00000000-0000-0000-0000-00000000000c'),
    'a new account gets an incomplete profile');

set role authenticated;
set request.jwt.claim.sub = '00000000-0000-0000-0000-00000000000c';
update public.users set onboarding_completed = true where id = auth.uid();
select pg_temp.check_that((select onboarding_completed from public.users), 'owner completes onboarding');
reset role;
