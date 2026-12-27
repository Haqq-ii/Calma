-- Metadata only. Run with psql -X -v ON_ERROR_STOP=1 through a pinned operator connection.
begin read only;
set local search_path=pg_catalog;
set local statement_timeout='15s';
with clients as (
 select oid,rolname from pg_roles where rolname in ('anon','authenticated','service_role')
), internal as (
 select oid,rolname,rolcanlogin,rolbypassrls,rolsuper from pg_roles
 where rolname in ('calma_identity','calma_executor')
)
select 'security='||
 (select count(*) from clients)||','||
 (select count(*) from internal where not (rolcanlogin or rolbypassrls or rolsuper))||','||
 (select count(*) from clients c cross join internal i where pg_has_role(c.oid,i.oid,'MEMBER'))||','||
 (select count(*) from clients c cross join pg_class t where
  t.relnamespace in ('public'::regnamespace,'calma_gateway'::regnamespace) and t.relkind in ('r','p')
  and (has_any_column_privilege(c.oid,t.oid,'SELECT,INSERT,UPDATE,REFERENCES')
   or has_table_privilege(c.oid,t.oid,'DELETE,TRUNCATE,TRIGGER')))||','||
 (select count(*) from clients c cross join pg_proc f where
   ((f.pronamespace in ('calma_private'::regnamespace,'calma_gateway'::regnamespace))
    or f.oid='public.calma_access(text,jsonb)'::regprocedure)
    and (has_schema_privilege(c.oid,f.pronamespace,'USAGE') and has_function_privilege(c.oid,f.oid,'EXECUTE'))
       is distinct from (c.rolname='authenticated' and f.oid in
       ('public.calma_access(text,jsonb)'::regprocedure,'calma_gateway.dispatch(text,jsonb)'::regprocedure)))||','||
 (select count(*) from pg_class where relnamespace='public'::regnamespace and relkind='r' and relrowsecurity)||','||
 (select count(*) from public.instrument_versions where status='active')||','||
 (select count(*) from public.rule_versions where status='active');
rollback;
