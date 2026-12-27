// Operator tool. Requires explicit environment, matching ref and a temporary scoped PAT.
// Only the two Edge source files are uploaded. No .env, seed, fixtures or local settings.
import {readFileSync} from 'node:fs'
import {projects} from '../../supabase/functions/calma/handler.mjs'
const [env,ref]=process.argv.slice(2)
const key=process.env.CALMA_DEPLOY_TOKEN
delete process.env.CALMA_DEPLOY_TOKEN
const read=p=>readFileSync(new URL('../../'+p,import.meta.url),'utf8')
async function deploy(){
  if(!['dev','test'].includes(env)||projects[env]!==`https://${ref}.supabase.co`)throw Error()
  const manifest=JSON.parse(read('api/calma-'+env+'.json'))
  if(manifest.environment!==env||manifest.project_ref!==ref||manifest.supabase_url!==projects[env])throw Error()
  if(!key?.startsWith('sbp_fc')){console.log('REFUSED scoped-token-required');return false}
  const form=new FormData()
  const entry=read('supabase/functions/calma/index.ts')
  const marker='const environment = "test";'
  if(entry.split(marker).length!==2)throw Error()
  form.set('metadata',JSON.stringify({name:'calma',entrypoint_path:'index.ts',verify_jwt:false}))
  form.append('file',new Blob([entry.replace(marker,'const environment = "'+env+'";')],{type:'application/typescript'}),'index.ts')
  form.append('file',new Blob([read('supabase/functions/calma/handler.mjs')],{type:'application/javascript'}),'handler.mjs')
  const r=await fetch('https://api.supabase.com/v1/projects/'+ref+'/functions/deploy?slug=calma',{
    method:'POST',body:form,redirect:'error',signal:AbortSignal.timeout(90000),
    headers:{Authorization:'Bearer '+key}
  })
  console.log('HTTP '+r.status)
  const data=await r.json().catch(()=>({}))
  if(!r.ok){
    const reason=String(data.message||data.error||'').toLowerCase()
    for(const tag of ['permission','metadata','entrypoint','bundle','module','scope','jwt','token','invalid','limit']){
      if(reason.includes(tag))console.log('ERROR '+tag)
    }
    return false
  }
  if(data.slug!=='calma'||data.verify_jwt===true||!Number.isInteger(data.version))return false
  console.log('DEPLOYED '+env+' version '+data.version)
  return true
}
try{if(!await deploy())process.exitCode=1}catch{console.log('REFUSED configuration-or-transport');process.exitCode=1}
