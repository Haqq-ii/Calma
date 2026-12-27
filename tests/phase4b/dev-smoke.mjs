// Single approved batch, dev only. Operator inputs are never forwarded to adb or the APK.
import { spawnSync } from 'node:child_process'
import { randomUUID } from 'node:crypto'
import { join } from 'node:path'
import { readFileSync } from 'node:fs'

const ref = 'oxyatnulauoqmrflinjk'
const origin = 'https://' + ref + '.supabase.co/auth/v1/'
const pkg = 'com.fantasticefive.calma.dev'
const runner = pkg + '.test/androidx.test.runner.AndroidJUnitRunner'
const fixture = 'no_backup/phase4b-qa.json'
const operator = process.env.CALMA_OPERATOR
const pg = {
  SystemRoot: process.env.SystemRoot, PATH: process.env.PATH, TEMP: process.env.TEMP,
  PGSSLMODE: 'verify-full', PGGSSENCMODE: 'disable', PGCONNECT_TIMEOUT: '12',
  PGSSLROOTCERT: join(process.env.USERPROFILE, 'Downloads', 'calma-dev-ca.crt'),
  PGPASSWORD: process.env.PGPASSWORD, PSQL_HISTORY: 'NUL',
}
delete process.env.CALMA_OPERATOR
delete process.env.PGPASSWORD
const psql = join(process.env.LOCALAPPDATA, 'CalmaTools', 'pg18.7', 'psql.exe')
const created = []
let step = 'preflight'
function check(value) { if (!value) throw Error() }
function sql(input) {
  const result = spawnSync(psql, ['-XqAt', '-v', 'ON_ERROR_STOP=1', '-w',
    '-h', 'aws-1-eu-west-1.pooler.supabase.com', '-p', '5432', '-d', 'postgres',
    '-U', 'postgres.' + ref], { input, env: pg, encoding: 'utf8', timeout: 25000 })
  check(result.status === 0)
  return result.stdout.trim()
}
function adb(command, input) {
  const result = spawnSync('adb.exe', ['-s', 'emulator-5554', 'shell', '-T', command],
    { input, encoding: 'utf8', timeout: 180000 })
  check(result.status === 0)
  return result.stdout.trim()
}
function run(method, accounts) {
  step = method
  if (accounts) adb('run-as ' + pkg + ' sh -c \'umask 077; mkdir -p no_backup && cat > ' + fixture + '\'', JSON.stringify(accounts))
  const output = adb('am instrument -w -e calmaSmoke yes -e class com.fantasticefive.calma.feature.auth.data.CloudAuthTest#' + method + ' ' + runner)
  if (!/OK \(1 test\)/.test(output)) {
    const line = output.match(/CloudAuthTest\.kt:\d+|INSTRUMENTATION_FAILED|Process crashed/)?.[0]
    if (line) console.log('CHECK ' + line)
    throw Error()
  }
  console.log('PASS ' + method)
}
async function auth(path, key, body, method = 'POST', token) {
  const response = await fetch(origin + path, {
    method, redirect: 'error', signal: AbortSignal.timeout(18000),
    headers: { apikey: key, 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  })
  check(response.ok)
  return response.status === 204 ? {} : response.json()
}
async function create(student = false) {
  const email = 'calma-qa-' + randomUUID() + '@example.com'
  const password = randomUUID() + '!Aa8'
  const user = student
    ? await auth('admin/generate_link', operator, { type: 'signup', email, password,
        data: { calma_student: true, display_name: 'Synthetic Student' } })
    : await auth('admin/users', operator, { email, password, email_confirm: true })
  check(/^[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}$/.test(user.id))
  created.push(user.id)
  return { account: { email, password, id: user.id }, hash: user.hashed_token }
}
// Operator must obtain approval to reuse the same three blocked synthetic accounts.
async function resume() {
  step = 'blocked-account preflight'
  check(sql('select count(*) from auth.users;') === '3')
  const rows = JSON.parse(sql(`select json_agg(row_to_json(qa)) from (
    select u.id,u.email,p.role,p.display_name from auth.users u join public.profiles p on p.id=u.id
    where u.banned_until > now() and u.email_confirmed_at is not null
    and p.account_status='active' and not exists (
      select from public.professional_verifications v where v.profile_id=u.id)
  ) qa;`))
  check(rows.length === 3)
  const accounts = {}
  for (const [role, label] of Object.entries({ Student:'Synthetic Student', Admin:'Synthetic A', Psychologist:'Synthetic P' })) {
    const row = rows.find(r => r.role === role.toLowerCase() && r.display_name === label)
    check(row && /^calma-qa-[0-9a-f-]{36}@example\.com$/.test(row.email) && /^[0-9a-f-]{36}$/.test(row.id))
    accounts[role] = { id: row.id, email: row.email, password: randomUUID() + '!Aa8' }
  }
  run('discardBlockedQaSession', Object.fromEntries(Object.entries(accounts).map(([name, a]) => [name, {id:a.id}])))
  step = 'reactivation'
  for (const {id, password} of Object.values(accounts)) {
    created.push(id)
    const updated = await auth('admin/users/' + id, operator, { password, ban_duration:'none' }, 'PUT')
    check(updated.id === id)
  }
  run('rolesAndLogout', accounts)
  adb('am force-stop ' + pkg)
  run('coldRestoreAndLogout')
}
async function main() {
  check(process.argv[2] === ref && operator?.startsWith('sb_secret_') && pg.PGPASSWORD)
  const key = readFileSync('local.properties', 'utf8').match(/^calma\.dev\.publishableKey=(sb_publishable_[\w-]+)\s*$/m)?.[1]
  check(key && adb('getprop ro.kernel.qemu') === '1')
  check(adb('pm list instrumentation').includes(runner + ' (target=' + pkg + ')'))
  check(adb("run-as " + pkg + " sh -c 'test ! -e " + fixture + " && echo ready'") === 'ready')
  check(sql("select count(*) from supabase_migrations.schema_migrations where version between '20261227000100' and '20261227000700';") === '7')
  await auth('settings', key, null, 'GET')
  if (process.argv[3] === '--reuse-approved') return resume()
  check(process.argv[3] === '--provision-approved')
  check(adb("run-as " + pkg + " sh -c 'test ! -e no_backup/session-" + ref + " && echo ready'") === 'ready')
  check(sql('select count(*) from auth.users;') === '0')
  console.log('PASS dev preflight')
  step = 'student'
  const { account: Student, hash } = await create(true)
  check(hash && sql("select count(*) from auth.users where id='" + Student.id + "' and email_confirmed_at is null;") === '1')
  run('unconfirmed', Student)
  step = 'confirmation'
  const confirmed = await auth('verify', key, { type: 'signup', token_hash: hash })
  check(confirmed.user.id === Student.id && confirmed.user.email_confirmed_at && confirmed.access_token)
  await auth('logout?scope=local', key, null, 'POST', confirmed.access_token)
  console.log('PASS synthetic confirmation (no email delivery)')
  step = 'staff'
  const { account: Psychologist } = await create()
  const { account: Admin } = await create()
  sql(`begin;
    select calma_gateway.provision_staff('${Psychologist.id}','psychologist','Synthetic P',gen_random_uuid());
    select calma_gateway.provision_staff('${Admin.id}','admin','Synthetic A',gen_random_uuid());
    commit;`)
  run('rolesAndLogout', { Student, Psychologist, Admin })
  adb('am force-stop ' + pkg)
  run('coldRestoreAndLogout')
}
try { await main() }
catch { console.log('STOP ' + step); process.exitCode = 1 }
finally {
  for (const id of created) {
    let done = false
    for (let attempt = 0; attempt < 2 && !done; attempt++) {
      try {
        const result = await auth('admin/users/' + id, operator, { ban_duration: '87600h' }, 'PUT')
        done = result.id === id && Date.parse(result.banned_until) > Date.now()
      } catch { /* retry cleanup only */ }
    }
    if (!done) process.exitCode = 1
  }
  if (created.length) {
    try {
      const blocked = sql("select count(*) from auth.users where banned_until > now() and id in ('" + created.join("','") + "');")
      check(blocked === String(created.length))
      console.log('BLOCKED ' + blocked + '/' + created.length)
    } catch { console.log('CHECK bans immediately'); process.exitCode = 1 }
    try { adb('run-as ' + pkg + ' rm -f ' + fixture) }
    catch { console.log('CHECK fixture cleanup'); process.exitCode = 1 }
  }
  delete pg.PGPASSWORD
}
