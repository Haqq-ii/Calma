// Operator-only integration runner. Never put credentials in arguments or logs.
import {spawn, spawnSync} from 'node:child_process'
import {once} from 'node:events'
import {join} from 'node:path'
import {existsSync, mkdtempSync, rmSync} from 'node:fs'
import {tmpdir} from 'node:os'
import {randomUUID} from 'node:crypto'
import {origin,makeHandler} from '../../supabase/functions/calma/handler.mjs'

const ref='cgsjvybwtfngxdjgzaij'
const host='aws-1-eu-west-1.pooler.supabase.com'
const api=process.env.CALMA_TEST_PUBLIC
let operator=process.env.CALMA_TEST_OPERATOR
delete process.env.CALMA_TEST_OPERATOR
delete process.env.CALMA_TEST_PUBLIC
const dir=join(process.env.LOCALAPPDATA,'CalmaTools','pg18.7')
const ca=join(process.env.USERPROFILE,'Downloads','calma-test-ca.crt')
const args=['-h',host,'-U','postgres.'+ref,'-p','5432','-w','-d','postgres']
const env={SystemRoot:process.env.SystemRoot,TEMP:tmpdir(),PATH:process.env.PATH,
  PGSSLMODE:'verify-full',PGSSLROOTCERT:ca,PGGSSENCMODE:'disable',PGCONNECT_TIMEOUT:'12',
  PGPASSWORD:process.env.PGPASSWORD,PSQL_HISTORY:'NUL'}
delete process.env.PGPASSWORD
let stage='configuration',checks=0
function ok(value,label) {
  stage=label
  if (!value) throw Error()
  console.log('PASS '+label)
  checks++
}
function query(sql) {
  const r=spawnSync(join(dir,'psql.exe'),[...args,'-XqAt','-v','ON_ERROR_STOP=1','-v','VERBOSITY=sqlstate'],{input:sql,encoding:'utf8',env,timeout:20000})
  if(r.status!==0){console.log('SQLSTATE '+(r.stderr?.match(/ERROR:\s+([A-Z0-9]{5})/)?.[1]||'unknown'));throw Error()}
  return r.stdout.trim()
}
async function http(path,key,body,token,method) {
  if (!path.startsWith('/auth/v1/')&&!path.startsWith('/rest/v1/')) throw Error()
  const r=await fetch(origin+path,{method:method??(body?'POST':'GET'),redirect:'error',
    signal:AbortSignal.timeout(12000),headers:{apikey:key,'Content-Type':'application/json',
    ...(token?{Authorization:'Bearer '+token}:{})},body:body?JSON.stringify(body):undefined})
  const data=await r.json().catch(()=>null)
  return {status:r.status,data}
}
const uuid=x=>{if(!/^[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}$/.test(x))throw Error();return x}
const accounts=[]
async function create(n) {
  stage='Auth admin '+n
  const email='calma-qa-'+randomUUID()+'@example.com',password=randomUUID()+'!Aa8'
  const user=await http('/auth/v1/admin/users',operator,{email,password,email_confirm:true,
    user_metadata:n<2?{calma_student:true,display_name:'SYNTHETIC',role:'admin'}:{}})
  ok(user.status>=200&&user.status<300,'create_'+n+'_'+user.status)
  const id=uuid(user.data.id)
  accounts.push(id)
  stage='login '+n
  const login=await http('/auth/v1/token?grant_type=password',api,{email,password})
  ok(login.status===200&&login.data.user.id===id&&!!login.data.access_token,'login_'+n)
  return {id,token:login.data.access_token}
}
function setupCase(s,p,a,boss){
  // Only a synthetic policy on this isolated project. Never overwrite an approved policy.
  const cid=randomUUID(),mid=randomUUID()
  stage='synthetic case'
  const setup=query(`begin;
    insert into calma_gateway.policies values ('care','test-4a-v1'),('lumi','test-4a-v1') on conflict do nothing;
    insert into role_permission_grants(subject_id,permission,granted_by)
      values('${a.id}','admin.credentials','${boss.id}');
    insert into professional_verifications(id,profile_id) values('${cid}','${p.id}');
    insert into operational_decisions(actor_id,target_type,target_reference,action,reason,request_id)
      values('${a.id}','verification','${cid}','approved','SYNTHETIC','${cid}');
    update professional_verifications v set status='approved',reviewed_at=now(),
      decision_reason=d.reason,reviewed_by=d.actor_id,decision_id=d.id
      from operational_decisions d where d.target_reference='${cid}' and v.id='${cid}';
    insert into care_cases(id,student_id,reason) values('${cid}','${s.id}','SYNTHETIC');
    insert into case_members(case_id,psychologist_id,membership_id)
      values('${cid}','${p.id}','${mid}');
    select count(*) from calma_gateway.policies where version='test-4a-v1';
    commit;`)
  ok(setup==='2','test_policy')
  return {cid,mid}
}
async function signup() {
  const email='calma-qa-'+randomUUID()+'@example.com',password=randomUUID()+'!Aa8'
  const link=await http('/auth/v1/admin/generate_link',operator,{
    type:'signup',email,password,data:{calma_student:true,display_name:'SYNTHETIC',role:'admin'}
  })
  ok(link.status===200&&!!link.data?.hashed_token,'signup_link_'+link.status)
  const id=uuid(link.data.id)
  accounts.push(id)
  ok(query(`select count(*) from profiles where id='${id}'`)==='0','no_profile_before_confirmation')
  const confirmation=await http('/auth/v1/verify',api,{type:'signup',token_hash:link.data.hashed_token})
  ok(confirmation.status===200 && confirmation.data.user.id===id &&
    !!confirmation.data.user.email_confirmed_at,'confirm_'+confirmation.status)
  const login=await http('/auth/v1/token?grant_type=password',api,{email,password})
  ok(login.status===200&&login.data.user.id===id,'student_password_login')
  const fresh=await http('/auth/v1/token?grant_type=refresh_token',api,{refresh_token:login.data.refresh_token})
  ok(fresh.status===200&&fresh.data.user.id===id&&!!fresh.data.access_token,'refresh_'+fresh.status)
  return {id,token:fresh.data.access_token,refresh:fresh.data.refresh_token}
}

async function hostedChecks(){
  const base=origin+'/functions/v1/calma/v1/'
  const receipts=[]
  async function edge(token,path,status,body) {
    const resource=path.split('/')[0]
    stage='hosted_'+resource
    const res=await fetch(base+path,{method:resource==='consents'?'POST':'GET',
      headers:{apikey:api,Authorization:'Bearer '+token,'content-type':'application/json'},
      redirect:'error',signal:AbortSignal.timeout(20000),body:body&&JSON.stringify(body)})
    ok(res.status===status&&res.headers.get('cache-control')?.includes('no-store'),
      'hosted_'+resource+'_'+res.status+'_expected_'+status)
    if(status!==401) receipts.push(uuid(res.headers.get('x-request-id')))
    return res.json()
  }
  await edge('invalid','me',401)
  const s=await signup()
  const me=await edge(s.token,'me',200)
  ok(me.id===s.id&&me.role==='student','confirmed_student_only')
  const o=await create(1),p=await create(2),a=await create(4),boss=await create(5)
  stage='hosted_provision'
  query(`begin;
    select calma_gateway.provision_staff('${p.id}','psychologist','Demo P',gen_random_uuid());
    select calma_gateway.provision_staff('${a.id}','admin','Demo A',gen_random_uuid());
    select calma_gateway.provision_staff('${boss.id}','admin','Demo Operator',gen_random_uuid());
    commit;`)
  for(const [user,role] of [[o,'student'],[p,'psychologist'],[a,'admin']]){
    const own=await edge(user.token,'me',200)
    ok(own.role===role&&own.id===user.id,'identity_'+role)
  }
  await edge(s.token+'x','me',401)
  await edge(a.token,'cases',403)
  await edge(p.token,'cases',403)
  const {cid,mid}=setupCase(s,p,a,boss)
  try {
    const cases=async user=>(await edge(user.token,'cases',200)).items
    const owned=(await cases(s)).find(item=>item.id===cid)
    ok(owned?.consent_recipients.some(x=>x.grantee_id===p.id&&x.membership_id===mid),'recipient')
    ok(!(await cases(o)).some(c=>c.id===cid)&&!(await cases(p)).some(c=>c.id===cid),'isolated')
    const grant={case_id:cid,grantee_id:p.id,membership_id:mid,scope:'care',policy_version:'test-4a-v1'}
    await edge(o.token,'consents',403,grant)
    const consent=uuid((await edge(s.token,'consents',200,grant)).id)
    ok((await cases(p)).some(c=>c.id===cid),'authorized')
    const path='consents/'+consent+'/revoke'
    await edge(o.token,path,404)
    await edge(a.token,path,403)
    ok((await edge(s.token,path,200)).status==='revoked','revoke_confirmed')
    ok(!(await cases(p)).some(c=>c.id===cid),'revocation_effective')
    const ids=receipts.map(x=>"'"+x+"'").join(',')
    ok(query(`select count(*)=${receipts.length} and count(distinct decision)=2 from access_audit
      where request_id in (${ids}) and action like 'foundation.%'`)==='t','request_audit')
    const logout=await http('/auth/v1/logout?scope=local',api,null,s.token,'POST')
    ok([200,204].includes(logout.status),'logout_'+logout.status)
    const after=await http('/auth/v1/token?grant_type=refresh_token',api,{refresh_token:s.refresh})
    ok([400,401,403].includes(after.status),'revoked_refresh_'+after.status)
  } finally {query(`update care_cases set status='closed' where id='${cid}'`)}
}
async function main() {
  if(origin!=='https://'+ref+'.supabase.co'||process.env.CALMA_TEST_REF!==ref||
     !api?.startsWith('sb_publishable_')||!operator?.startsWith('sb_secret_')||
     !env.PGPASSWORD||!existsSync(ca))throw Error()
  const versions=Array.from({length:7},(_,i)=>'20261227000'+(i+1)+'00').join(',')
  ok(query("select string_agg(version,',' order by version) from supabase_migrations.schema_migrations")===versions,'seven_versions')
  ok(query("select count(*) from instrument_versions where status='active' union all select count(*) from rule_versions where status='active'").replaceAll('\r','')==='0\n0','locks')
  if(process.argv.includes('--hosted'))return hostedChecks()
  const tmp=mkdtempSync(join(tmpdir(),'calma-schema-'))
  try {
    const f=join(tmp,'schema.dump')
    const dump=spawnSync(join(dir,'pg_dump.exe'),[...args,'-Fc','--schema-only','-n','public','-n','calma_gateway','-n','calma_private','-n','supabase_migrations','-f',f],{env,timeout:45000})
    const listing=spawnSync(join(dir,'pg_restore.exe'),['--list',f],{encoding:'utf8',env,timeout:15000})
    console.log('BACKUP '+(dump.status===0&&listing.status===0&&['calma_access','dispatch','profiles','schema_migrations'].every(x=>listing.stdout.includes(x))?'schema_toc_ok':'unverified'))
  } finally {rmSync(tmp,{force:true,recursive:true})}
  const users=[]
  for(let n=0;n<6;n++) users.push(await create(n))
  const [s,o,p,q,a,boss]=users
  stage='provision'
  query(`begin;
    select calma_gateway.provision_staff('${p.id}','psychologist','Demo P',gen_random_uuid());
    select calma_gateway.provision_staff('${q.id}','psychologist','Demo Q',gen_random_uuid());
    select calma_gateway.provision_staff('${a.id}','admin','Demo A',gen_random_uuid());
    select calma_gateway.provision_staff('${boss.id}','admin','Demo Operator',gen_random_uuid());
    commit;`)
  const handle=makeHandler(origin,api)
  async function call(user,path,status,body){
    stage=path+' expected '+status
    const res=await handle(new Request(origin+'/functions/v1/calma/v1/'+path,{
      method:path.startsWith('consents')?'POST':'GET',headers:{authorization:'Bearer '+user.token,
      'content-type':'application/json'},body:body?JSON.stringify(body):undefined}))
    stage=path.split('/')[0]+' expected '+status+' got '+res.status
    if(res.status!==status)throw Error()
    ok(res.status===status,path.split('/')[0]+'_'+res.status)
    return res.json()
  }
  for(const [i,u] of users.entries()){
    const me=await call(u,'me',200)
    ok(me.id===u.id&&me.role===['student','student','psychologist','psychologist','admin','admin'][i],'role_'+i)
    const direct=await http('/rest/v1/profiles?select=id&limit=1',api,null,u.token)
    ok([401,403].includes(direct.status),'no_direct_'+i)
  }
  await call({token:s.token+'x'},'me',401)
  await call(a,'cases',403)
  await call(q,'cases',403)
  ok([401,403].includes((await http('/rest/v1/rpc/calma_access',api,{op:'me',payload:{}})).status),'no_anon_rpc')
  const attack=await http('/rest/v1/rpc/calma_access',api,{op:'me',payload:{role:'admin'}},s.token)
  ok(attack.data?.status===422,'no_role_input')
  const {cid,mid}=setupCase(s,p,a,boss)
  const visible=async user=>(await call(user,'cases',200)).items.some(c=>c.id===cid)
  ok(await visible(s)&&!await visible(o)&&!await visible(p),'initial_isolation')
  const grant={case_id:cid,grantee_id:p.id,membership_id:mid,scope:'care',policy_version:'test-4a-v1'}
  await call(o,'consents',403,grant)
  await call(s,'consents',403,{...grant,policy_version:'expired'})
  const g=uuid((await call(s,'consents',200,grant)).id)
  ok(await visible(p),'shared')
  const revoke='consents/'+g+'/revoke'
  await call(o,revoke,404)
  await call(a,revoke,403)

  // Separate libpq sessions hold real locks until the HTTP caller exhausts its bounded retries.
  async function during(sql,fn){
    const holder=spawn(join(dir,'psql.exe'),[...args,'-XqAt','-v','ON_ERROR_STOP=1'],{env,stdio:['pipe','pipe','ignore']})
    const done=once(holder,'exit')
    const timer=setTimeout(()=>holder.kill(),25000)
    try {
      const ready=new Promise((resolve,reject)=>{
        let text=''
        holder.stdout.on('data',buf=>{text+=buf;if(text.includes('LOCKED'))resolve()})
        holder.once('exit',()=>reject(Error()))
        holder.once('error',reject)
      })
      holder.stdin.write("begin;set local lock_timeout='4s';set local idle_in_transaction_session_timeout='20s';"+sql+";select 'LOCKED';\n")
      await ready
      await fn()
      holder.stdin.end('commit;\n')
      ok((await done)[0]===0,'holder_commit')
    } finally {clearTimeout(timer);if(holder.exitCode===null) holder.kill()}
  }
  stage='revoke race'
  await during(`select calma_private.revoke_consent('${s.id}','${g}')`,async()=>{
    await call(p,'cases',503)
    await call(s,revoke,503)
  })
  ok(!await visible(p),'no_stale_after_commit')
  ok((await call(s,revoke,200)).status==='revoked','idempotent_retry')
  await call(s,'consents',200,grant)
  await during(`update care_cases set status='closed' where id='${cid}'`,async()=>{
    await call(p,'cases',503)
    await call(s,'consents',503,{...grant,scope:'care.results'})
  })
  ok(!await visible(p),'closed')
  await call(s,'consents',403,grant)
  const next=randomUUID()
  query(`begin;update care_cases set status='requested' where id='${cid}';
    insert into case_members(case_id,psychologist_id,membership_id,assigned_at)
      values('${cid}','${p.id}','${next}',clock_timestamp());commit;`)
  ok(!await visible(p),'new_period')
  await call(s,'consents',403,grant)
  await call(s,'consents',200,{...grant,membership_id:next})
  ok(await visible(p),'fresh_grant')
  const lumi=await call(s,'consents',200,{scope:'lumi.diary',policy_version:'test-4a-v1'})
  await call(s,'consents/'+uuid(lumi.id)+'/revoke',200)
  stage='audit'
  ok(query(`select count(distinct decision) from access_audit where actor_id='${s.id}' and action like 'foundation.%'`)==='2','audit_both')
  query(`update care_cases set status='closed' where id='${cid}'`)
}
try {await main();console.log('CHECKS '+checks)}
catch {console.log('STOP '+stage.replace(/[0-9a-f-]{36}/g,'id'));process.exitCode=1}
finally {
  // Keep immutable audit and provenance. Disable only identities created by this run.
  for(const id of accounts){
    const ban=await http('/auth/v1/admin/users/'+id,operator,{ban_duration:'87600h'},null,'PUT').catch(()=>null)
    if(!ban||ban.status!==200){console.log('BAN_FAILED');process.exitCode=1}
  }
  console.log('Synthetic accounts '+accounts.length)
  operator=undefined
  delete env.PGPASSWORD
}
