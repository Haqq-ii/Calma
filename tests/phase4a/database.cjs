// Disposable database only. No network, passwords or saved user data.
const { PGlite } = require('@electric-sql/pglite')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const migrations = path.resolve(__dirname, '../../supabase/migrations')
const id = n => 'aaaa0000-0000-4000-8000-' + String(n).padStart(12, '0')
async function test() {
  const db = new PGlite()
  let checks = 0
  const check = (a,b) => { assert.deepEqual(a,b); checks++ }
  const get = async sql => (await db.query(sql)).rows[0].v
  await db.exec(`
    create role authenticated; create role anon; create role service_role bypassrls;
    create schema auth;
    create table auth.users(id uuid primary key, email text, email_confirmed_at timestamptz,
      invited_at timestamptz, deleted_at timestamptz,is_anonymous boolean default false,
      raw_user_meta_data jsonb);
    create function auth.uid() returns uuid language sql as $$
      select current_setting('request.jwt.claim.sub',true)::uuid $$;
    create function auth.jwt() returns jsonb language sql as $$select '{"role":"authenticated"}'::jsonb$$;
  `)
  for (const file of fs.readdirSync(migrations).filter(n => n.endsWith('.sql')).sort()) {
    const sql = fs.readFileSync(path.join(migrations,file),'utf8')
    await db.exec('begin;\n'+sql+'\ncommit;')
  }
  await db.exec(`
    insert into auth.users(id,email,raw_user_meta_data)
      select ('aaaa0000-0000-4000-8000-'||lpad(i::text,12,'0'))::uuid,
        'demo'||i||'@example.invalid',case when i<=2 then
        '{"calma_student":true,"role":"admin"}'::jsonb end from generate_series(1,5)i;
  `)
  check(await get('select count(*)::int v from profiles'),0)
  await db.exec(`
    update auth.users set email_confirmed_at=now();
    select calma_gateway.provision_staff('${id(3)}','psychologist','Demo P','${id(8)}');
    select calma_gateway.provision_staff('${id(4)}','admin','Demo A','${id(9)}');
    insert into calma_gateway.policies values('care','test'),('lumi','test');
  `)
  await assert.rejects(db.exec(`select calma_gateway.provision_staff('${id(1)}','admin','Demo','${id(10)}')`),{code:'23505'})
  checks++
  await db.exec(`
    select calma_gateway.provision_staff('${id(5)}','admin','Demo Operator','${id(50)}');
    insert into role_permission_grants(subject_id,permission,granted_by)
      values('${id(4)}','admin.credentials','${id(5)}');
    insert into professional_verifications(id,profile_id) values('${id(20)}','${id(3)}');
    insert into operational_decisions(actor_id,target_type,target_reference,action,reason,request_id)
      values('${id(4)}','verification','${id(20)}','approved','SYNTHETIC','${id(20)}');
    update professional_verifications v set status='approved',reviewed_at=now(),
      decision_reason=d.reason,reviewed_by=d.actor_id,decision_id=d.id
      from operational_decisions d where d.target_reference='${id(20)}' and v.id='${id(20)}';
    insert into care_cases(id,student_id,reason) values('${id(11)}','${id(1)}','DEMO');
    insert into case_members(case_id,psychologist_id,membership_id)
      values('${id(11)}','${id(3)}','${id(12)}');
  `)
  await db.exec("revoke usage on schema auth from calma_executor; set role authenticated")
  await assert.rejects(db.exec('select * from profiles'),{code:'42501'})
  await assert.rejects(db.exec(`select calma_gateway.provision_staff('${id(2)}','admin','Demo','${id(9)}')`),{code:'42501'})
  checks+=2
  async function rpc(actor,op,payload={},status=200) {
    await db.query("select set_config('request.jwt.claims',$1,false)",[JSON.stringify({
      sub:id(actor),role:'authenticated',aud:'authenticated',exp:Math.floor(Date.now()/1000)+600
    })])
    const {rows:[{v}]} = await db.query('select public.calma_access($1,$2) v',[op,JSON.stringify(payload)])
    check(v.status,status)
    return v.data
  }
  for(const [n,role] of [[1,'student'],[3,'psychologist'],[4,'admin']]) check((await rpc(n,'me')).role,role)
  await rpc(6,'me',{},403)
  await rpc(1,'me',{role:'admin'},422)
  const care={case_id:id(11),membership_id:id(12),grantee_id:id(3),scope:'care',policy_version:'test'}
  check((await rpc(3,'cases')).items,[])
  await rpc(2,'grant',care,403)
  const access=await rpc(1,'grant',care)
  check((await rpc(3,'cases')).items[0].id,id(11))
  await rpc(1,'revoke',{id:access.id})
  check((await rpc(3,'cases')).items,[])
  await rpc(4,'cases',{},403)
  check((await rpc(1,'cases')).items[0].consent_recipients[0].membership_id,id(12))
  const input={scope:'lumi.chat',policy_version:'test'}
  await rpc(1,'grant',{...input,subject_id:id(2)},422)
  await rpc(1,'grant',{...input,policy_version:'old'},403)
  await rpc(4,'grant',input,403)
  const grant=await rpc(1,'grant',input)
  await rpc(1,'grant',input,409)
  await rpc(2,'revoke',{id:grant.id},404)
  for(let i=0;i<2;i++)check((await rpc(1,'revoke',{id:grant.id})).status,'revoked')
  await db.exec('reset role')
  check(await get("select count(*)::int v from consents where revoked_at is null"),0)
  check(await get("select count(*)>0 v from access_audit where decision='denied'"),true)
  check(await get("select count(*)::int v from instrument_versions where status='active'"),0)
  await db.close()
  console.log('PGlite checks passed',checks)
}
test().catch(e=>{console.error(e.code,e.message,e.where?.slice(0,300),e.stack?.split('\n').filter(x=>x.includes('database.cjs')).map(x=>x.split('database.cjs').pop()));process.exitCode=1})
