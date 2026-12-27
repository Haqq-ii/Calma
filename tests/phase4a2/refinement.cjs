// Node + PGlite only. No connection strings, network calls or live user records.
const { PGlite } = require('@electric-sql/pglite')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const read = name => fs.readFileSync(path.resolve(__dirname, '../..', name), 'utf8')
const files = [
  "supabase/migrations/20261227000100_calma_schema.sql",
  "supabase/migrations/20261227000200_calma_authorization.sql",
  "supabase/migrations/20261227000300_calma_integrity.sql",
  "supabase/migrations/20261227000400_calma_membership_consent.sql",
  "supabase/migrations/20261227000500_calma_period_security.sql"
]
const id = n => "'00000000-0000-0000-0000-" + String(n).padStart(12, '0') + "'"
const [student,other,psych,next,admin,first,second] = [1,2,3,4,5,11,12].map(id)
let db
let phase = 'setup'
let count = 0
const sql = text => db.exec(text)
const scalar = async expr => (await db.query('select (' + expr + ') as value')).rows[0].value
async function check(label, expr, expected = true) {
  phase = label
  assert.equal(await scalar(expr), expected, label)
  count++
}
async function deny(label, query, code = '42501') {
  phase = label
  await sql('savepoint probe')
  try {
    await assert.rejects(sql(query), {code}, label)
    count++
  } finally {
    await sql('rollback to probe; release probe')
  }
}

async function prepare(history) {
  await sql(`create role anon; create role authenticated; create role service_role bypassrls;
    create schema auth; create table auth.users(id uuid primary key);
    grant usage on schema public to anon, authenticated, service_role;
    alter default privileges in schema public grant all on tables to anon, authenticated, service_role;
    alter default privileges grant execute on functions to anon, authenticated, service_role;`)
  const registrations = []
  for (const [index, file] of files.entries()) {
    phase = file
    let ddl = read(file)
    // The first cluster uses all five original files. In the second cluster only,
    // restore synthetic history as before a trigger installation. Postpone three
    // CREATE TRIGGER statements, never change function bodies or activation locks.
    if (history && index === 2) {
      ddl = ddl.replace(/create trigger (?:instrument_guard|result_guard)\b[^;]+;/gi, statement => {
        registrations.push(statement)
        return ''
      })
      assert.equal(registrations.length,3)
    }
    if (history && index === 4) {
      phase = 'synthetic history'
      await sql('begin')
      await sql(read('tests/phase4a1/fixture.sql'))
      await sql(read('tests/phase4a2/history.sql'))
      await sql(registrations.join('\n'))
      await sql('commit')
      phase = file
    }
    await sql('begin')
    await sql(ddl)
    await sql('commit')
  }
  await sql("begin; set local calma.care_policy='v1'")
  await check('guards installed',`select count(*)=3 from pg_trigger
    where tgname in ('instrument_guard','result_guard') and tgenabled='O'`)
  await check('two clinical locks',`select count(*)=2 from pg_constraint where convalidated
    and conname in ('phase4a1_instrument_lock','phase4a1_rule_lock')`)
  await check('no clinical activation',`not exists(select from instrument_versions where status='active')
    and not exists(select from rule_versions where status='active')`)
  for (const role of ['anon','authenticated','service_role']) {
    await check('ACL ' + role,`not exists(select from pg_class c where c.relnamespace='public'::regnamespace
      and c.relkind='r' and (not c.relrowsecurity or has_table_privilege('${role}',c.oid,
      'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER')))
      and not exists(select from pg_proc p where p.pronamespace='calma_private'::regnamespace
        and (p.prosecdef or has_function_privilege('${role}',p.oid,'EXECUTE')))`)
  }
}

const period = (who=psych, c=first) =>
  `(select membership_id from case_members where case_id=${c} and psychologist_id=${who} and revoked_at is null)`
const assign = (who=psych,c=first) => `insert into case_members(case_id,psychologist_id) values (${c},${who})`
const grant = (scope, result='null', who=psych,c=first, m=period(who,c)) =>
  `insert into consents(subject_id,case_id,grantee_id,membership_id,scope,policy_version,result_id)
    values (${student},${c},${who},${m},'${scope}','v1',${result})`
const readResult = (result=51,who=psych,c=first,version='v1') =>
  `calma_private.result_access(${who},${c},${id(result)},'${version}')`
const work = (who=student) => `calma_private.assignment_access(${who},${id(30)},'v1')`
const draft = `calma_private.assessment_access(${student},${id(40)},'v1')`
const answer = `insert into answers(assessment_id,item_index,response) values (${id(40)},1,0)`
const submit = `update assessments set status='submitted',submit_key='DEMO',submitted_at=clock_timestamp() where id=${id(40)}`
const resultWrite = `insert into results(student_id,assessment_id,instrument_version_id,
  score,scale_max,interpretation,recall_period,disclaimer)
  values (${student},${id(41)},${id(20)},0,27,'DEMO','DEMO','DEMO')`
const close = `update care_cases set status='closed' where id=${first}`
const reopen = `update care_cases set status='assessed' where id=${first}`
async function revoke(scope,result=null) {
  await sql(`select calma_private.revoke_consent(${student},id) from consents
    where membership_id=${period()} and scope='${scope}' and revoked_at is null
    and result_id ${result ? '= ' + id(result) : 'is null'}`)
}
async function cleanInstall() {
  await sql(read('tests/phase4a1/fixture.sql'))
  await sql(grant('care'))
  await check('case grant',`calma_private.case_access(${psych},${first},'care','v1')`)
  await sql(assign(next))
  await sql('savepoint close_case')
  await sql(close)
  await check('all periods closed',`select count(*)=2 and count(revoked_at)=2 from case_members where case_id=${first}`)
  await deny('new member on closed case',assign())
  await sql('rollback to close_case')
  await check('closure rolls back atomically',`select count(*)=2 from case_members where case_id=${first} and revoked_at is null`)
  await sql(close)
  await sql(reopen)
  await check('reopen restores no access',`calma_private.case_access(${psych},${first},'care','v1')`,false)
  await sql(assign())
  await check('new period requires consent',`calma_private.case_access(${psych},${first},'care','v1')`,false)
  await sql(grant('care'))
  await check('new period usable',`calma_private.case_access(${psych},${first},'care','v1')`)
  await deny('parallel active period rejected',assign(),'23505')
}
async function historyChecks() {
  await check('old closed case repaired',`${period(psych,second)} is null`)
  await deny('cannot assign closed case',assign(next,second))
  await check('owner assignment',work())
  await check('issuing professional',work(psych))
  for (const who of [other,next,admin]) await check('wrong actor',work(who),false)
  await check('draft current',draft)
  await check('submitted for result',`calma_private.assessment_access(${student},${id(41)},'v1',true)`)
  await check('current result',readResult())
  await check('wrong policy',readResult(51,psych,first,'v2'),false)
  await check('share_result_id alone',readResult(52),false)
  await check('unassigned SRQ remains student-owned',`calma_private.assessment_access(${student},${id(44)},null)`)
  await deny('active permission still cannot use locked answer',answer,'23514')
  await deny('active permission still cannot submit locked draft',submit,'23514')
  await deny('locked result guard',resultWrite,'23514')
  await deny('cannot activate instrument',`update instrument_versions set status='active',
    validated_by=${psych},validated_at=now(),license_confirmed=true`,'23514')
  await deny('no other student result',grant('care.results',id(53)))
  await deny('wrong scope for result',grant('care',id(52)),'23514')
  await sql(grant('care.results',id(52)))
  await check('explicit SRQ',readResult(52))
  await revoke('care.results',52)
  await check('individual revocation',readResult(52),false)
  await check('other current result retained',readResult())
  await revoke('care')
  await check('revoked work',work(),false)
  await check('revoked assessment',draft,false)
  await deny('revoked answer',answer)
  await deny('revoked submit',submit)
  await deny('revoked result write',resultWrite)
  await revoke('care.results')
  await check('base revoked',readResult(),false)
  await deny('individual grant without base',grant('care.results',id(52)))
  const old = "'" + await scalar(period()) + "'"
  await sql(`update case_members set revoked_at=clock_timestamp() where membership_id=${old}`)
  await sql(assign())
  await sql(grant('care'))
  await sql(grant('care.results'))
  await check('new grants do not revive assignment',work(),false)
  await check('new grants do not revive issuing professional access',work(psych),false)
  await check('submitted assessment denied in new period',
    `calma_private.assessment_access(${student},${id(41)},'v1',true)`,false)
  await check('new grants do not revive assessment',draft,false)
  await deny('old answer',answer)
  await deny('old submit',submit)
  await deny('old result write',resultWrite)
  await deny('old assignment status update',`update assignments set status='submitted' where id=${id(30)}`)
  await deny('cannot rebind assignment',`update assignments set membership_id=${period()} where id=${id(30)}`,'23514')
  await deny('old assignment start',`insert into assessments(student_id,instrument_version_id,assignment_id)
    values (${student},${id(20)},${id(30)})`)
  await deny('stale period share',grant('care.results',id(51),psych,first,old))
  await check('no automatic historical result',readResult(),false)
  await sql(assign(next))
  await sql(grant('care.results','null',next))
  await check('different professional',readResult(51,next),false)
  await sql(grant('care.results',id(51)))
  await check('explicit historical share',readResult())
  await check('only this result',readResult(52),false)
  await check('only this recipient',readResult(51,next),false)
  await check('does not reopen draft',draft,false)
  await sql(`insert into care_cases(id,student_id,reason,share_result_id)
    values (${id(70)},${student},'DEMO',${id(51)})`)
  await sql(assign(psych,id(70)))
  await sql(grant('care.results','null',psych,id(70)))
  await check('case reference cannot reuse share',readResult(51,psych,id(70)),false)
  await revoke('care.results')
  await check('parent revoked',readResult(),false)
  await sql(grant('care.results'))
  await check('new parent never reactivates share',readResult(),false)
  await sql(grant('care.results',id(51)))
  await check('share again after affirmative consent',readResult())
  await sql(grant('care.results',id(51),next))
  await check('different recipient only by explicit sharing',readResult(51,next))
  await check('different recipient cannot access answer work',work(next),false)
  await check('other case cannot see assigned result',readResult(51,psych,second),false)
  await deny('forged parent',grant('care.results',id(52))
    .replace('scope,policy_version,result_id)', 'scope,policy_version,result_id,parent_consent_id)')
    .replace(id(52) + ')', id(52) + ',' + id(99) + ')'),'23514')
  await deny('duplicate result share',grant('care.results',id(51)),'23505')
  const priorShare = await scalar(`select id from consents where membership_id=${period(next)}
      and result_id=${id(51)} and revoked_at is null`)
  await sql(close)
  await check('closed case hides share',readResult(),false)
  await check('explicit share revocable after closure',
    `calma_private.revoke_consent(${student},'${priorShare}') is not null`)
  await check('revocation after closure idempotent',
    `calma_private.revoke_consent(${student},'${priorShare}')=(select revoked_at from consents where id='${priorShare}')`)
  await sql(reopen)
  await check('reopen hides share',readResult(),false)
  await sql(assign())
  await sql(grant('care.results'))
  await check('even after regrant',readResult(),false)
}

async function run() {
  for (const history of [false,true]) {
    db = new PGlite()
    try {
      await prepare(history)
      if (history) await historyChecks()
      else await cleanInstall()
      await sql('rollback')
      console.log(history ? 'Historical fixture OK' : 'Unmodified 001-005 OK')
    } finally {
      await db.close()
    }
  }
  console.log('PASS:',count,'refinement checks (PGlite only)')
}
run().catch(error => {
  console.error('FAIL:',phase,error.code,error.message,error.position,error.where,error.cause?.message)
  process.exitCode = 1
})
