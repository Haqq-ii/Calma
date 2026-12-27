// No network or external DB connection. Run with temporary PGlite on NODE_PATH.
const { PGlite } = require('@electric-sql/pglite')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const read = file => fs.readFileSync(path.resolve(__dirname, '../..', file), 'utf8')
const db = new PGlite()
const id = n => "'00000000-0000-0000-0000-" + String(n).padStart(12, '0') + "'"
const [student, other, psych, outsider, admin, unprivileged, first, second] =
  [1, 2, 3, 4, 5, 6, 11, 12].map(id)
let phase = 'bootstrap'
let checks = 0
const sql = statement => db.exec(statement)
async function expect(label, expression, expected = true) {
  phase = label
  const { rows } = await db.query('select (' + expression + ') as value')
  assert.equal(rows[0].value, expected, label)
  checks++
}
async function deny(label, statement, code = '42501') {
  phase = label
  await db.exec('savepoint probe')
  try {
    await assert.rejects(sql(statement), { code }, label)
    checks++
  } finally {
    await sql('rollback to probe; release probe')
  }
}
async function run() {
  const names = fs.readdirSync(path.resolve(__dirname, '../../supabase/migrations'))
    .filter(n => /^20261227000[123]00_calma_.*\.sql$/.test(n)).sort()
  assert.equal(names.length, 3)
  const migrations = names.map(n => read('supabase/migrations/' + n))
  const kit = ['database/schema.sql', 'database/002_operational_and_avatar.sql']
    .flatMap(f => [...read(f).matchAll(/create table (\w+)/gi)].map(m => m[1]))
  const tables = [...kit, 'safety_resources'].sort()
  assert.equal(tables.length, 37)
  const endpoints = read('api/openapi.yaml').match(/^    (get|post|delete|patch|put):/gm)
  assert.equal(endpoints.length, 45)
  const registry = JSON.parse(read('clinical/instruments.json')).instruments
  assert.ok(registry.length === 5 && registry.every(i => i.status === 'LOCKED_FOR_CLINICAL'))
  assert.equal(JSON.parse(read('clinical/rules.json')).status,'DRAFT_NOT_VALIDATED')
  console.log('Kit:', kit.length, 'tables,', endpoints.length, 'operations')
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
  phase = 'failed batch rollback'
  await sql('begin')
  await assert.rejects(sql(migrations[0] + '\nselect 1/0;'), {code:'22012'})
  await sql('rollback')
  await expect('no partial baseline', "to_regclass('public.profiles') is null and to_regnamespace('calma_private') is null")
  for (const [index, file] of migrations.entries()) {
    phase = names[index]
    await sql('begin')
    await sql(file)
    await sql('commit')
    console.log('Applied locally:', phase)
  }
  phase = 'catalog'
  const {rows} = await db.query("select tablename from pg_tables where schemaname='public' order by tablename")
  assert.deepEqual(rows.map(row => row.tablename), tables)
  await expect('RLS and PK', `not exists(select from pg_class t where t.relnamespace='public'::regnamespace
    and t.relkind='r' and (not t.relrowsecurity or not exists(select from pg_index where indrelid=t.oid and indisprimary)))`)
  await expect('no permissive policies', "not exists(select from pg_policies where schemaname='public')")
  for (const role of ['anon','authenticated','service_role']) {
    await expect('table grants ' + role, `not exists(select from pg_class t where t.relnamespace='public'::regnamespace
      and t.relkind='r' and has_table_privilege('${role}',t.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER'))`)
    await expect('function grants ' + role, `not has_schema_privilege('${role}','calma_private','USAGE') and
      not exists(select from pg_proc p where p.pronamespace='calma_private'::regnamespace
        and (p.prosecdef or has_function_privilege('${role}',p.oid,'EXECUTE')))`)
  }
  phase = 'draft seed'
  await sql(read('database/seed-demo.sql'))
  await sql(read('database/seed-demo.sql'))
  await expect('five drafts', "select count(*)=5 and bool_and(status='draft') from instrument_versions")
  phase = 'synthetic fixture'
  await sql('begin')
  await sql(read('tests/phase4a1/fixture.sql'))
  await sql('commit')
  await sql('begin')
  await expect('verification audit', "select count(*)=2 from access_audit where action='admin.credentials'")
  for (const [role, actor] of [['anon', null], ['authenticated',student], ['authenticated',psych],
    ['authenticated',admin], ['service_role',null]]) {
    await sql('set local role ' + role)
    if (actor) await sql('set local "request.jwt.claim.sub" = ' + actor)
    for (const table of ['profiles','diary_entries','conversations','assessments','diagnoses','access_audit']) {
      await deny(role + ' direct ' + table,'select * from ' + table)
    }
    await deny('forged actor','select calma_private.professional(' + psych + ')')
    for (const target of ['admin','psychologist']) {
      await deny('self promotion',`update profiles set role='${target}' where id=${student}`)
    }
    await deny('self grant',`insert into role_permission_grants(subject_id,permission,granted_by)
      values (${student},'admin.accounts',${admin})`)
    await sql('reset role')
  }
  // RLS still denies reads if table SELECT is accidentally granted.
  await sql('grant select on diary_entries to authenticated; set local role authenticated')
  await expect('RLS fallback','select count(*)=0 from diary_entries')
  await sql('reset role; revoke select on diary_entries from authenticated')
  await expect('own diary',`select calma_private.student_access(${student},student_id) from diary_entries`)
  for (const actor of [other,psych,admin,'null']) {
    await expect('no diary sharing',`select calma_private.student_access(${actor},student_id) from diary_entries`,false)
  }
  await deny('unauthorized avatar',`update profiles set avatar_object_key='demo' where id=${psych}`,'23514')
  await deny('immutable role',`update profiles set role='admin' where id=${student}`, '23514')
  await deny('admin not clinician',`insert into case_members values (${first},${admin})`)
  await deny('student not admin',`insert into role_permission_grants(subject_id,permission,granted_by)
    values (${student},'admin.audit',${admin})`)
  await expect('verified clinician',`calma_private.professional(${psych})`)
  await expect('admin grant',`calma_private.has_permission(${admin},'admin.accounts')`)
  await expect('ungranted admin',`calma_private.has_permission(${unprivileged},'admin.accounts')`,false)
  await expect('separate moderation',`calma_private.has_permission(${admin},'moderation.review')`,false)
  await expect('independent validator',`calma_private.has_permission(${admin},'clinical.validate')`,false)
  await deny('moderation without grant',`insert into operational_decisions(actor_id,target_type,target_reference,action,reason,request_id)
    values (${admin},'community_report','demo','resolved','DEMO','report-demo')`)
  await sql(`insert into role_permission_grants(subject_id,permission,granted_by)
    values (${admin},'moderation.review',${unprivileged}), (${outsider},'clinical.validate',${admin})`)
  await expect('explicit moderator',`calma_private.has_permission(${admin},'moderation.review')`)
  await expect('independent validator granted',`calma_private.has_permission(${outsider},'clinical.validate')`)
  await sql(`update role_permission_grants set revoked_at=clock_timestamp() where permission='moderation.review'`)
  await expect('moderator revoked',`calma_private.has_permission(${admin},'moderation.review')`,false)
  await deny('unjustified suspension',`update profiles set account_status='suspended' where id=${student}`)
  const decision = (actor,reason) => `insert into operational_decisions(actor_id,target_type,target_reference,action,reason,request_id)
    values (${actor},'account',${other},'suspended','${reason}','fixture-1')`
  await deny('missing reason',decision(admin,'  '),'23514')
  await deny('missing grant',decision(unprivileged,'DEMO'))
  await sql(decision(admin,'DEMO'))
  await deny('wrong target',`update profiles set account_status='suspended',status_decision_id=
    (select id from operational_decisions where request_id='fixture-1') where id=${student}`)
  await sql(`update profiles set account_status='suspended',status_decision_id=
    (select id from operational_decisions where request_id='fixture-1') where id=${other}`)
  await expect('disabled student',`calma_private.active_profile(${other},'student')`,false)
  await deny('duplicate request',decision(admin,'DEMO'),'23505')
  await deny('audit immutable','delete from access_audit','23514')
  const access = (actor=psych,scope='care',policy='v1',c=first) =>
    `calma_private.case_access(${actor},${c},'${scope}','${policy}')`
  const fact = actor => `insert into assessment_facts(case_id,author_id,domain,state)
    values (${first},${actor},'anxiety_need','unknown')`
  await expect('missing consent',access(),false)
  await deny('write without consent',fact(psych))
  const grant = `insert into consents(subject_id,grantee_id,case_id,scope,policy_version)
    values (${student},${psych},${first},'care','v1')`
  await sql(grant)
  await deny('cross student consent',grant.replace(first,second),'23503')
  await deny('duplicate consent',grant,'23505')
  await deny('missing current policy',fact(psych))
  await sql("set local calma.care_policy = 'v1'")
  await expect('member with consent',access())
  await expect('other case',access(psych,'care','v1',second),false)
  await expect('wrong professional',access(outsider),false)
  await expect('old policy',access(psych,'care','v2'),false)
  await expect('no result consent',access(psych,'care.results'),false)
  await expect('admin denied',access(admin),false)
  await deny('outsider fact',fact(outsider))
  await sql(fact(psych))
  await expect('unknown preserved',"select state='unknown' from assessment_facts")
  await sql(`insert into consents(subject_id,scope,policy_version) values (${student},'lumi.checkins','v1')`)
  await expect('LUMI opt in',`calma_private.lumi_consent(${student},'lumi.checkins','v1')`)
  await expect('no diary reuse',`calma_private.lumi_consent(${student},'lumi.diary','v1')`,false)
  await sql("set local calma.lumi_policy = 'v1'")
  const message = scope => `insert into messages(conversation_id,author_kind,body,context_scopes)
    select id,'student','DEMO','["${scope}"]' from conversations`
  await deny('missing base chat consent',message('lumi.checkins'))
  await sql(`insert into consents(subject_id,scope,policy_version) values (${student},'lumi.chat','v1')`)
  await deny('unapproved context',message('lumi.diary'))
  await sql(message('lumi.checkins'))
  await sql("update consents set revoked_at=clock_timestamp() where scope='lumi.checkins'")
  await deny('revoked context',message('lumi.checkins'))
  await sql(`insert into daily_checkins(student_id,local_date,mood) values (${student}, current_date,3)`)
  await deny('duplicate checkin',`insert into daily_checkins(student_id,local_date,mood)
    values (${student},current_date,2)`,'23505')
  await sql(`update care_cases set status='assessed' where id=${first}`)
  const plan = actor => `insert into care_plans(case_id,author_id,version,title) values (${first},${actor},1,'DEMO')`
  await deny('admin plan',plan(admin))
  await sql(plan(psych))
  const release = "update care_plans set status='released',released_at=clock_timestamp()"
  await deny('empty plan',release,'23514')
  await sql("insert into care_plan_items(plan_id,kind,note) select id,'follow_up','DEMO' from care_plans")
  await sql(release)
  await expect('released plan',"select status='released' from care_plans")
  await deny('released content immutable',"update care_plan_items set note='changed'")
  await deny('released title immutable',"update care_plans set title='changed'",'23514')
  const infer = `insert into inference_runs(case_id,initiated_by,input_snapshot,version_set)
    values (${first},${psych},'{}','{}')`
  await sql(infer)
  const extra = id(13)
  await sql(`insert into care_cases(id,student_id,reason) values (${extra},${student},'DEMO');
    insert into case_members(case_id,psychologist_id) values (${extra},${psych})`)
  await expect('consent limited to first case',access(psych,'care','v1',extra),false)
  await sql(grant.replace(first,extra))
  await deny('run from wrong case',`insert into recommendations(case_id,run_id,instrument_code,reason)
    select ${extra},id,'PHQ-9','DEMO' from inference_runs`,'23503')
  await sql(`insert into recommendations(case_id,run_id,instrument_code,reason)
    select case_id,id,'PHQ-9','DEMO' from inference_runs`)
  await deny('decision without reason',`update recommendations set state='approved',decided_by=${psych},
    decided_at=now(),idempotency_key='k1',decision_reason=' '`,'23514')
  await sql(`update recommendations set state='rejected',decided_by=${psych},
    decided_at=now(),idempotency_key='k1',decision_reason='DEMO'`)
  await deny('decision replay',"update recommendations set state='approved'",'23514')
  await sql(`insert into safety_events(subject_id,source_kind) values (${student},'demo')`)
  await deny('safety blocks inference',infer,'23514')
  await sql("update consents set revoked_at=clock_timestamp() where scope='care'")
  await expect('revoked',access(),false)
  await deny('revoked fact',fact(psych))
  await deny('restore revoked grant',"update consents set revoked_at=null where scope='care'",'23514')
  await deny('activate instrument',`update instrument_versions set status='active',license_confirmed=true,
    validated_by=${psych},validated_at=now()`,'23514')
  await deny('activate rule',`insert into rule_versions(rule_code,name,version,priority,conditions,consequent,
    source,status,author_id,approved_by,reviewed_at) values ('demo','demo',1,1,'{}','{}','demo','active',${outsider},${psych},now())`,'23514')
  for (const entry of registry) {
    await deny('locked ' + entry.code,`insert into assessments(student_id,instrument_version_id)
      select ${student},id from instrument_versions where instrument_code='${entry.code}'`,'23514')
  }
  await sql('rollback')
  console.log('PASS:',checks,'checks,',tables.length,'tables. Synthetic in-memory PostgreSQL only.')
}
run().catch(e => {
  console.error('FAIL:',phase,e.code,e.message,e.position,e.where)
  process.exitCode = 1
}).finally(() => db.close())
