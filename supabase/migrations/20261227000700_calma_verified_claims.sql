-- Supabase's managed auth schema need not grant USAGE to custom roles.
-- Read only the transaction-local claims installed by the trusted Data API.
-- Never expose SQL setters for request.jwt.claims.
create function calma_gateway.actor() returns uuid
language sql stable security invoker set search_path=pg_catalog as $$
  select case when claims->>'role'='authenticated'
               and claims->>'aud'='authenticated'
               and coalesce(claims->>'is_anonymous','false')='false'
               and (claims->>'exp')::bigint > extract(epoch from statement_timestamp())
              then (claims->>'sub')::uuid end
  from (select nullif(current_setting('request.jwt.claims',true),'')::jsonb as claims) ctx
$$;
revoke all on function calma_gateway.actor() from public,anon,authenticated,service_role;
grant execute on function calma_gateway.actor() to calma_executor;
alter policy gateway_profiles on public.profiles using(id=calma_gateway.actor() or role='psychologist' or (role='student' and exists(
   select from public.care_cases c where c.student_id=profiles.id)));
alter policy gateway_members on public.case_members using(psychologist_id=calma_gateway.actor() or exists(select from public.care_cases c
   where c.id=case_members.case_id and c.student_id=calma_gateway.actor()));
alter policy gateway_results on public.results using(student_id=calma_gateway.actor());
alter policy gateway_consent_read on public.consents using(subject_id=calma_gateway.actor() or grantee_id=calma_gateway.actor());
alter policy gateway_consent_add on public.consents with check(subject_id=calma_gateway.actor());
alter policy gateway_consent_end on public.consents using(subject_id=calma_gateway.actor() or grantee_id=calma_gateway.actor()) with check(subject_id=calma_gateway.actor());
alter policy gateway_result_lock on public.results using(student_id=calma_gateway.actor()) with check(false);

-- Verified identity only from PostgREST. Never accept an actor, role or outcome.
-- Return denials as values so the audit insert commits with the RPC.
create or replace function calma_gateway.dispatch(op text, payload jsonb)
returns jsonb language plpgsql volatile security definer set search_path=pg_catalog as $$
declare
  actor uuid := calma_gateway.actor();
  request uuid := gen_random_uuid();
  profile public.profiles%rowtype;
  resource uuid;
  current_policy text;
  scope_name text;
  version_name text;
  fields text[];
  code integer := 403;
  body jsonb;
  target_case uuid;
  item record;
  attempt int := 0;
begin
  if actor is null then
    return jsonb_build_object('status',401,'request_id',request);
  end if;
  select id,role,account_status,display_name into profile.id,profile.role,profile.account_status,profile.display_name
    from public.profiles where id=actor;
  if op is null or op not in ('me','cases','grant','revoke') then op:='invalid'; end if;
  if profile.account_status='active' then
    loop
      attempt:=attempt+1;
      begin
        if jsonb_typeof(payload) is distinct from 'object' or pg_column_size(payload)>4096 then
          raise invalid_parameter_value;
        end if;
        select coalesce(array_agg(k order by k),'{}') into fields from jsonb_object_keys(payload) k;
        if exists(select from jsonb_each(payload) where jsonb_typeof(value)<>'string')
           or (op in ('me','cases') and payload<>'{}') then raise invalid_parameter_value; end if;
        if op='me' then
          body:=jsonb_build_object('id',actor,'role',profile.role,'display_name',profile.display_name);
        elsif op='cases' and profile.role='student' then
          select jsonb_build_object('items',coalesce(jsonb_agg(jsonb_build_object(
            'id',c.id,'status',c.status,'consent_recipients',coalesce((
               select jsonb_agg(jsonb_build_object('grantee_id',m.psychologist_id,'membership_id',m.membership_id))
               from public.case_members m where m.case_id=c.id and c.status<>'closed'
                and m.revoked_at is null and m.assigned_at<=statement_timestamp()
                and calma_private.professional(m.psychologist_id)),'[]')) order by c.id),'[]'))
            into body from public.care_cases c where c.student_id=actor;
        elsif op='cases' and profile.role='psychologist' and calma_private.professional(actor) then
          select version into current_policy from calma_gateway.policies where domain='care';
          body:='[]';
          for item in select case_id from public.case_members
              where psychologist_id=actor and revoked_at is null order by case_id loop
            if calma_private.case_access(actor,item.case_id,'care',current_policy) then
              body:=body||(select jsonb_build_object('id',id,'status',status)
                from public.care_cases where id=item.case_id);
            end if;
          end loop;
          body:=jsonb_build_object('items',body);
        elsif op='grant' and profile.role='student' then
          scope_name:=payload->>'scope';
          version_name:=payload->>'policy_version';
          if scope_name in ('care','care.results','care.checkins') then
            if fields<>array['case_id','grantee_id','membership_id','policy_version','scope']
              and not (scope_name='care.results' and fields=array['case_id','grantee_id','membership_id','policy_version','result_id','scope'])
              then raise invalid_parameter_value; end if;
            target_case:=(payload->>'case_id')::uuid;
            if calma_private.lock_open_case(target_case) is distinct from actor then raise insufficient_privilege; end if;
          elsif scope_name in ('lumi.chat','lumi.diary','lumi.checkins') then
            if fields<>array['policy_version','scope'] then raise invalid_parameter_value; end if;
          else raise invalid_parameter_value;
          end if;
          select version into current_policy from calma_gateway.policies where domain=split_part(scope_name,'.',1);
          if current_policy is null or current_policy is distinct from version_name then raise insufficient_privilege; end if;
          insert into public.consents(subject_id,scope,policy_version,case_id,grantee_id,membership_id,result_id)
            values(actor,scope_name,version_name,target_case,(payload->>'grantee_id')::uuid,
                   (payload->>'membership_id')::uuid,(payload->>'result_id')::uuid)
            returning id into resource;
          body:=jsonb_build_object('id',resource,'status','granted');
        elsif op='revoke' and profile.role='student' then
          if fields<>array['id'] then raise invalid_parameter_value; end if;
          perform calma_private.revoke_consent(actor,(payload->>'id')::uuid);
          resource:=(payload->>'id')::uuid;
          body:=jsonb_build_object('id',resource,'status','revoked');
        end if;
        if body is not null then code:=200; end if;
      exception
        when lock_not_available or deadlock_detected then
          body:=null;resource:=null;
          if attempt<3 then perform pg_sleep(0.04*attempt); continue; end if;
          code:=503;
        when invalid_parameter_value or invalid_text_representation then code:=422;
        when insufficient_privilege or foreign_key_violation then
          code:=case when op='revoke' then 404 else 403 end;
        when unique_violation then code:=409;
        when check_violation or not_null_violation then code:=422;
      end;
      exit;
    end loop;
  end if;
  insert into public.access_audit(actor_id,action,resource_type,resource_id,decision,request_id)
    values(profile.id,'foundation.'||op,case when op in ('grant','revoke') then 'consent' else op end,
      case when code=200 then resource end,case when code=200 then 'allowed' else 'denied' end,request::text);
  return jsonb_build_object('request_id',request,'status',code,'data',case when code=200 then body end);
end $$;
notify pgrst,'reload schema';
