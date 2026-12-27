// Local PGlite only. No external database, platform keys or live accounts.
const { PGlite } = require('@electric-sql/pglite')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const db = new PGlite()
const read = file => fs.readFileSync(path.resolve(__dirname, '../..', file), 'utf8')
const sql = statement => db.exec(statement)
const uuid = n => "'00000000-0000-0000-0000-" + String(n).padStart(12, '0') + "'"
const [student, other, clinician, outsider, admin, first, second] = [1,2,3,4,5,11,12].map(uuid)
const legacy = [
  "supabase/migrations/20261227000100_calma_schema.sql",
  "supabase/migrations/20261227000200_calma_authorization.sql",
  "supabase/migrations/20261227000300_calma_integrity.sql"
]
const upgrade = read('supabase/migrations/20261227000400_calma_membership_consent.sql')
let checks = 0
let phase = 'setup'
async function check(label, predicate) {
  phase = label
  const { rows } = await db.query('select (' + predicate + ') as ok')
  assert.equal(rows[0].ok, true, label)
  checks++
}
async function reject(label, code, statement) {
  phase = label
  await sql('savepoint negative_case')
  try {
    await assert.rejects(sql(statement), {code}, label)
    checks++
  } finally {
    await sql('rollback to negative_case; release negative_case')
  }
}
const member = `insert into case_members(case_id,psychologist_id) values (${first},${clinician})`
const active = `case_id=${first} and psychologist_id=${clinician} and revoked_at is null`
const access = `calma_private.case_access(${clinician},${first},'care','v1')`
const period = `(select membership_id from case_members where ${active})`
const grant = (membership=period, scope='care', owner=student, actor=clinician) =>
  `insert into consents(subject_id,case_id,grantee_id,membership_id,scope,policy_version)
     values (${owner},${first},${actor},${membership},'${scope}','v1')`

async function run() {
  await sql(`
    create role anon;
    create role authenticated;
    create role service_role bypassrls;
    create schema auth;
    create table auth.users(id uuid primary key);
    grant usage on schema public to anon, authenticated, service_role;
    alter default privileges in schema public grant all on tables to anon, authenticated, service_role;
    alter default privileges grant execute on functions to anon, authenticated, service_role;
  `)
  for (const file of legacy) {
    phase = file
    await sql('begin')
    await sql(read(file))
    await sql('commit')
  }
  phase = 'empty upgrade and transaction rollback'
  await sql('begin')
  await sql(upgrade)
  await check('fresh schema upgrades', "select count(*)=37 from pg_tables where schemaname='public' and rowsecurity")
  await sql('rollback')
  await check('rollback restores pair PK', `select pg_get_constraintdef(oid)='PRIMARY KEY (case_id, psychologist_id)'
    from pg_constraint where conrelid='public.case_members'::regclass and contype='p'`)

  phase = 'legacy seed'
  await sql('begin')
  await sql(read('tests/phase4a1/fixture.sql'))
  await sql("set local calma.care_policy='v1'")
  await sql(`insert into consents(subject_id,case_id,grantee_id,scope,policy_version)
    values (${student},${first},${clinician},'care','v1')`)
  await sql(`insert into appointments(case_id,psychologist_id,starts_at,ends_at)
    values (${first},${clinician},now(),now()+interval '1 hour')`)
  await sql('commit')

  await sql('begin')
  await sql(`insert into consents(subject_id,case_id,grantee_id,scope,policy_version)
    values (${student},${first},${outsider},'care.results','v1')`)
  await reject('unmatched legacy grant stops upgrade','23514',upgrade)
  await sql('rollback')

  phase = 'upgrade populated legacy schema'
  await sql('begin')
  await sql(upgrade)
  await sql('commit')
  await sql('begin')
  await sql("set local calma.care_policy='v1'")
  await check('original access retained', access)
  await check('appointment retained', `select membership_id=${period} from appointments`)
  await check('history guard restored', `select count(*)=2 from pg_trigger where tgenabled='O'
    and (tgrelid='consents'::regclass and tgname='consent_history'
    or tgrelid='appointments'::regclass and tgname='clinician_write')`)
  await reject('one active membership','23505',member)
  await reject('cannot delete history','23514',`delete from case_members where ${active}`)
  await sql(`update case_members set revoked_at=clock_timestamp() where ${active}`)
  await check('membership revocation immediately denies', 'not ' + access)
  await reject('cannot reopen period','23514',`update case_members set revoked_at=null where case_id=${first}`)
  await reject('backdating','23514',`insert into case_members(case_id,psychologist_id,assigned_at)
    values (${first},${clinician},now()-interval '1 day')`)
  await sql(member)
  await check('two periods retained',`select count(*)=2 and count(revoked_at)=1 from case_members where case_id=${first}`)
  await check('prior consent cannot revive', 'not ' + access)
  const past = '(select membership_id from appointments)'
  await check('old appointment retains original ID',`${past}<>${period}`)
  await reject('stale consent replay','42501',grant(past))
  await reject('other recipient','42501',grant(period,'care',student,outsider))
  await reject('foreign student','23503',grant(period,'care',other))
  await reject('other case','42501',grant().replace(first,second))
  await reject('AI consent with grantee','23514',grant(period,'lumi.chat'))
  const standalone = scope => `insert into consents(subject_id,scope,policy_version) values (${student},'${scope}','v1')`
  await reject('care requires a case','23514',standalone('care'))
  await reject('unapproved scope','23514',standalone('lumi.unknown'))
  await reject('blank policy version','23514',standalone('lumi.chat').replace("'v1'", "E'\\t'"))
  await reject('consent predates period','42501',
    grant().replace('scope,policy_version)', 'scope,policy_version,granted_at)')
      .replace("'v1')", "'v1',now()-interval '1 day')"))
  await sql(standalone('lumi.chat'))
  await check('chat only',`calma_private.lumi_consent(${student},'lumi.chat','v1') and
    not calma_private.lumi_consent(${student},'lumi.diary','v1')`)
  await sql(grant())
  await check('new explicit consent',access)
  await check('no result sharing',`not calma_private.case_access(${clinician},${first},'care.results','v1')`)
  await check('stale policy rejected',`not calma_private.case_access(${clinician},${first},'care','v2')`)
  await reject('duplicate grant','23505',grant())
  await reject('cannot migrate past appointment','23514',`update appointments set membership_id=${period}`)
  await sql(`insert into appointments(case_id,psychologist_id,membership_id,starts_at,ends_at)
    values (${first},${clinician},${period},now(),now()+interval '1 hour')`)
  const current = `(select id from consents where membership_id=${period})`
  const revoke = who => `calma_private.revoke_consent(${who},${current})`
  for (const actor of [other,admin,clinician]) {
    await reject('non-owner revocation','42501','select ' + revoke(actor))
  }
  await reject('unknown consent','42501',`select calma_private.revoke_consent(${student},gen_random_uuid())`)
  await sql('select ' + revoke(student))
  await check('revocation idempotent',`${revoke(student)}=(select revoked_at from consents where id=${current})`)
  await check('access after revocation','not ' + access)
  await reject('history immutable','23514',`update consents set policy_version='v2' where id=${current}`)

  phase = 'Community targets'
  await sql(`insert into community_aliases(id,owner_id,alias) values (${uuid(40)},${student},'DEMO');
    insert into community_posts(id,alias_id,topic,body) values (${uuid(41)},${uuid(40)},'DEMO','DEMO');
    insert into community_comments(id,post_id,alias_id,body) values (${uuid(42)},${uuid(41)},${uuid(40)},'DEMO')`)
  const report = (kind,target) => `insert into community_reports(reporter_id,target_type,target_id,reason)
    values (${other},'${kind}',${uuid(target)},'DEMO')`
  await sql(report('post',41))
  await sql(report('comment',42))
  await check('typed references', 'select count(post_ref)=1 and count(comment_ref)=1 from community_reports')
  await reject('comment as post','23503',report('post',42))
  await reject('post as comment','23503',report('comment',41))
  await reject('retargeting','23514',`update community_reports set target_id=${uuid(42)}`)

  await check('no operational validation',`not calma_private.has_permission(${admin},'clinical.validate')`)
  await check('no default moderation',`not calma_private.has_permission(${admin},'moderation.review')`)
  await reject('immutable role','23514',`update profiles set role='admin' where id=${student}`)
  await sql(`insert into auth.users values (${uuid(50)});
    insert into profiles(id,display_name) values (${uuid(50)},'DEMO')`)
  await check('signup role default',`select role='student' from profiles where id=${uuid(50)}`)
  await reject('admin cannot become validator','42501',`insert into role_permission_grants(subject_id,permission,granted_by)
    values (${admin},'clinical.validate',${uuid(6)})`)
  await sql(`insert into role_permission_grants(subject_id,permission,granted_by)
    values (${outsider},'clinical.validate',${admin})`)
  await check('explicit professional validator',`calma_private.has_permission(${outsider},'clinical.validate')`)
  await reject('validation never grants moderation','42501',`insert into role_permission_grants(subject_id,permission,granted_by)
    values (${outsider},'moderation.review',${admin})`)
  await check('clinical locks remain validated',`select count(*)=2 from pg_constraint
    where convalidated and conname in ('phase4a1_instrument_lock','phase4a1_rule_lock')`)
  for (const role of ['anon','authenticated','service_role']) {
    await check('effective privileges ' + role,`not exists(select from pg_class t
      where t.relnamespace='public'::regnamespace and t.relkind='r'
      and (not t.relrowsecurity or has_table_privilege('${role}',t.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER')))
      and not exists(select from pg_proc f where f.pronamespace='calma_private'::regnamespace
        and (f.prosecdef or has_function_privilege('${role}',f.oid,'EXECUTE')))`)
    await sql('set local role ' + role)
    await reject('private revoke function','42501',`select calma_private.revoke_consent(${student},${uuid(51)})`)
    await sql('reset role')
  }
  await check('no production policy opened',"not exists(select from pg_policies where schemaname='public')")
  await profileReadPrototype()
  await sql('rollback')
  await check('prototype discarded',"not exists(select from pg_roles where rolname='demo_me_reader')")
  console.log('PASS:',checks,'Phase 4A.2 database checks. PGlite only.')
}

// Feasibility only. A server-controlled connection sets the verified subject.
// The application must never give a client this role or arbitrary SQL access.
async function profileReadPrototype() {
  phase = 'isolated least-privilege prototype'
  await sql(`create role demo_me_reader nologin noinherit nobypassrls;
    grant usage on schema public to demo_me_reader;
    grant select(id,role,display_name) on profiles to demo_me_reader;
    create policy demo_self on profiles for select to demo_me_reader
      using (id = nullif(current_setting('calma.verified_subject',true),'')::uuid and account_status='active');
    set local role demo_me_reader`)
  await check('no subject no data','select count(*)=0 from profiles')
  await sql('set local calma.verified_subject=' + student)
  await check('only own profile',`select count(*)=1 and bool_and(id=${student}) from profiles`)
  await reject('private key not projected','42501','select avatar_object_key from profiles')
  await reject('clinical access denied','42501','select * from diagnoses')
  await reject('no role mutation','42501',"update profiles set role='admin'")
  await sql('reset role')
}

run().catch(e => {
  console.error('FAIL:',phase,e.code,e.message,e.position,e.where)
  process.exitCode = 1
}).finally(() => db.close())
