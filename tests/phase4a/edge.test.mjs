import {authContract} from '../../api/auth.mjs'
import test from 'node:test'
import assert from 'node:assert/strict'
import {makeHandler,origin,projects} from '../../supabase/functions/calma/handler.mjs'

const uid=crypto.randomUUID()
const key='sb_publishable_' + crypto.randomUUID()
const makeToken = changes => 'qa.' + Buffer.from(JSON.stringify({
  iss:origin+'/auth/v1',aud:'authenticated',role:'authenticated',sub:uid,
  exp:Math.floor(Date.now()/1000)+120,...changes
})).toString('base64url') + '.mock'
function setup(status=200,auth=200) {
  const calls=[]
  const handle=makeHandler(origin,key,async(url,opts)=>{
    assert.ok(url.startsWith(origin+'/'))
    assert.equal(opts.redirect,'error')
    calls.push(opts.body && JSON.parse(opts.body))
    return url.endsWith('/user')
      ? Response.json({id:uid,email_confirmed_at:'demo'},{status:auth})
      : Response.json({status,request_id:uid,data:{role:'student'}})
  })
  return {calls,send:(path='/me',token=makeToken(),body)=>handle(new Request(origin+'/functions/v1/calma/v1'+path,{
    headers:{authorization:'Bearer '+token,'content-type':'application/json'},
    method:path==='/me'?'GET':'POST',body
  }))}
}
test('reject other origin',()=>assert.throws(()=>makeHandler('https://example.invalid',key)))
test('Auth rejection never reaches RPC',async()=>{
  const t=setup(200,401);assert.equal((await t.send()).status,401);assert.equal(t.calls.length,1)
})
for(const [field,value] of Object.entries({exp:0,iss:'other',sub:crypto.randomUUID(),role:'admin',aud:'anon'})){
  test('deny wrong '+field,async()=>{
    const t=setup();assert.equal((await t.send('/me',makeToken({[field]:value}))).status,401)
    assert.equal(t.calls.length,field === "sub" ? 1 : 0)
  })
}
test('owner identity never forwarded as argument',async()=>{
  const t=setup();const r=await t.send()
  assert.equal(r.status,200);assert.equal(r.headers.get('cache-control'),'no-store')
  assert.deepEqual(t.calls[1],{op:'me',payload:{}})
})
test('revoke uses URL only',async()=>{
  const t=setup(404);const path='/consents/'+uid+'/revoke'
  assert.equal((await t.send(path,undefined,'{}')).status,422)
  const r=await t.send(path)
  assert.equal(r.status,404);assert.deepEqual(t.calls.at(-1),{op:'revoke',payload:{id:uid}})
  assert.equal((await r.json()).request_id,uid)
})
test('oversized or malformed payload',async()=>{
  for(const body of ['{','[]',' '.repeat(4097)])assert.equal((await setup().send('/consents',undefined,body)).status,422)
})

test('registration sends only the student marker and display name',()=>{
  const api=authContract({supabaseUrl:origin,auth:{signUp: x=>x.options.data}})
  const input={email:'qa@example.invalid',password:crypto.randomUUID(),display_name:'  Demo  '}
  assert.deepEqual(api.registerStudent(input),{calma_student:true,display_name:'Demo'})
  assert.throws(()=>api.registerStudent({...input,role:'psychologist'}))
  assert.throws(()=>api.registerStudent({...input,options:{}}))
})
test('login has no role picker, session calls delegated to Auth',()=>{
  assert.throws(()=>authContract({supabaseUrl:'https://example.invalid'}))
  const api=authContract({supabaseUrl:origin,auth:{
    signInWithPassword:x=>Object.keys(x),refreshSession:()=>true,signOut:x=>x.scope
  }})
  const input={email:'qa@example.invalid',password:crypto.randomUUID()}
  assert.throws(()=>api.login({...input,role:'admin'}))
  assert.deepEqual(api.login(input),['email','password'])
  assert.equal(api.refresh(),true)
  assert.equal(api.logout(),'local')
})

for (const env of ['test','dev']) test('pinned project '+env,async()=>{
  const base=projects[env], other=projects[env==='dev'?'test':'dev']
  const calls=[]
  const transport=async url=>{
    calls.push(url)
    return Response.json(url.endsWith('/user')?{id:uid,email_confirmed_at:'ok'}:{status:200,request_id:uid,data:{}})
  }
  assert.throws(()=>makeHandler(other,key,transport,env))
  assert.throws(()=>authContract({supabaseUrl:other},env))
  const handle=makeHandler(base,key,transport,env)
  const invoke=iss=>handle(new Request(base+'/functions/v1/calma/v1/me',{
    headers:{authorization:'Bearer '+makeToken({iss:iss+'/auth/v1'})}
  }))
  assert.equal((await invoke(other)).status,401)
  assert.equal(calls.length,0)
  assert.equal((await invoke(base)).status,200)
  assert.deepEqual(calls,[base+'/auth/v1/user',base+'/rest/v1/rpc/calma_access'])
})
