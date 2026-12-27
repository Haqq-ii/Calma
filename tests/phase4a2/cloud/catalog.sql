-- Run only through the checked calma-test connection in README.md.
-- Metadata only. An absent URL hint does not prove identity. The client must
-- pin TLS host, port and (for the session pooler) the user suffix before login.
begin read only;
set local search_path = pg_catalog;
set local statement_timeout = '15s';

do $guard$
declare
  hint text := nullif(current_setting('app.settings.api_url',true),'');
begin
  if hint is not null and rtrim(hint,'/') <> 'https://cgsjvybwtfngxdjgzaij.supabase.co' then
    raise exception 'Unexpected project API origin. Stop.';
  end if;
end
$guard$;

select current_database() as db, current_setting('server_version') as pg_version,
       current_setting('server_version_num')::int >= 150000 as pg15_plus,
       to_regclass('auth.users') as auth_users,
       exists(select from pg_attribute where attrelid=to_regclass('auth.users')
              and attname='id' and atttypid='uuid'::regtype and not attisdropped) as auth_uuid,
       to_regnamespace('calma_private') as private_schema,
       to_regclass('supabase_migrations.schema_migrations') as history;
select rolname, rolbypassrls from pg_roles
where rolname in ('anon','authenticated','service_role') order by rolname;

-- Before installation the expected names should be missing. After installation
-- every expected name must exist with RLS and zero policies. Inspect extras.
with expected(name) as (
  select unnest(array[
    'profiles','consents','care_cases','case_members',
    'instrument_versions','assessment_facts','rule_versions','rule_tests',
    'inference_runs','rule_firings','recommendations','assignments',
    'assessments','answers','results','daily_checkins',
    'diary_entries','safety_events','diagnoses','education_content_versions',
    'care_plans','care_plan_items','conversations','messages',
    'community_aliases','community_posts','community_comments','community_reports',
    'community_blocks','appointments','notifications','access_audit',
    'role_permission_grants','professional_verifications','operational_decisions','service_settings',
    'safety_resources'
  ])
), actual as (
  select c.oid,c.relname::text as name,c.relrowsecurity as rls
  from pg_class c where c.relnamespace='public'::regnamespace and c.relkind in ('r','p')
)
select name, e.name is not null as expected_table, a.oid is not null as present,
       a.rls,(select count(*) from pg_policy p where p.polrelid=a.oid) as policies
from expected e full join actual a using(name) order by name;

-- No effective relation or column privileges for any of these roles.
select r.rolname, c.relname from pg_roles r cross join pg_class c
where r.rolname in ('anon','authenticated','service_role')
  and c.relnamespace='public'::regnamespace and c.relkind in ('r','p')
  and (has_table_privilege(r.oid,c.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER')
       or has_any_column_privilege(r.oid,c.oid,'SELECT,INSERT,UPDATE,REFERENCES'));

select r.rolname, p.proname, p.prosecdef from pg_roles r cross join pg_proc p
where r.rolname in ('anon','authenticated','service_role')
  and p.pronamespace=to_regnamespace('calma_private')
  and (p.prosecdef or has_schema_privilege(r.oid,p.pronamespace,'USAGE')
       or has_function_privilege(r.oid,p.oid,'EXECUTE'));

select conrelid::regclass as relation, conname, contype, convalidated
from pg_constraint where connamespace='public'::regnamespace
  and contype in ('p','f','u','c') order by 1,2;
select tgrelid::regclass as relation, tgname, tgenabled, tgfoid::regprocedure as handler
from pg_trigger where not tgisinternal and tgrelid in
  (select oid from pg_class where relnamespace='public'::regnamespace)
order by 1,2;

-- The history schema may be absent on a fresh project. Do not create it.
do $versions$
declare
  versions text[];
begin
  if to_regclass('supabase_migrations.schema_migrations') is null then
    raise notice 'No visible migration history table. Confirm with the operator.';
  else
    select array_agg(version::text order by version) into versions
      from supabase_migrations.schema_migrations;
    raise notice 'Recorded versions: %', coalesce(versions,'{}'::text[]);
  end if;
end
$versions$;
commit;
