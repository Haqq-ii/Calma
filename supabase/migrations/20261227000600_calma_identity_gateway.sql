-- Calma 4A. Separate trust domains. No logins, operator credentials or business data.
create role calma_identity nologin noinherit nobypassrls;
create role calma_executor nologin noinherit nobypassrls;
grant calma_identity, calma_executor to postgres;
create schema calma_gateway;
revoke all on schema calma_gateway from public, anon, authenticated, service_role;
grant usage, create on schema calma_gateway to calma_identity, calma_executor;
grant usage on schema public to calma_identity, calma_executor;
grant usage on schema auth, calma_private to calma_executor;
grant execute on function auth.uid(), auth.jwt() to calma_executor;

-- No implicit default policy. Operator supplies approved versions per environment.
create table calma_gateway.policies(
 domain text primary key check(domain in ('care','lumi')),
 version text not null check(length(trim(version)) between 1 and 100)
);
revoke all on calma_gateway.policies from public, anon, authenticated, service_role;
grant select on calma_gateway.policies to calma_executor;
grant insert(actor_id,action,resource_type,resource_id,decision,request_id)
 on public.access_audit to calma_identity, calma_executor;
create policy gateway_audit on public.access_audit for insert to calma_identity, calma_executor
 with check (decision in ('allowed','denied'));

grant insert(id,display_name) on public.profiles to calma_identity;
create policy signup_student on public.profiles for insert to calma_identity
 with check(role='student' and account_status='active');

-- Only confirmed opt-in self-registration. Untrusted metadata never selects a role.
create function calma_gateway.on_student_confirmation() returns trigger
language plpgsql security definer set search_path=pg_catalog as $$
declare label text;
begin
  if new.email_confirmed_at is null or new.email is null or new.invited_at is not null
    or new.is_anonymous is true
    or new.raw_user_meta_data->'calma_student' is distinct from 'true'::jsonb
    or (tg_op='UPDATE' and old.email_confirmed_at is not null)
  then return new; end if;
  label := left(trim(new.raw_user_meta_data->>'display_name'),80);
  insert into public.profiles(id,display_name) values(new.id,coalesce(nullif(label,''),'Mahasiswa'));
  insert into public.access_audit(actor_id,action,resource_type,resource_id,decision,request_id)
  values(new.id,'student.register','profile',new.id,'allowed',gen_random_uuid()::text);
  return new;
end $$;
revoke all on function calma_gateway.on_student_confirmation() from public, anon, authenticated, service_role;
alter function calma_gateway.on_student_confirmation() owner to calma_identity;
create trigger calma_confirmed_student after insert or update of email_confirmed_at on auth.users
 for each row execute function calma_gateway.on_student_confirmation();

-- SQL operator only, never callable through the Data API. Use an opaque approval reference.
create function calma_gateway.provision_staff(target uuid, initial_role text, label text, approval uuid)
returns void language plpgsql security invoker set search_path=pg_catalog as $$
begin
  if initial_role is null or initial_role not in ('admin','psychologist')
     or approval is null or label is null or length(trim(label)) not between 1 and 80 then
    raise exception 'Invalid provisioning' using errcode='22023';
  end if;
  perform 1 from auth.users where id=target and email_confirmed_at is not null
    and is_anonymous is not true and deleted_at is null for update;
  if not found then raise exception 'Unconfirmed' using errcode='42501'; end if;
  insert into public.profiles(id,role,display_name) values(target,initial_role,trim(label))
    on conflict(id) do nothing;
  if not found then
    if exists(select from public.profiles where id=target and role=initial_role
              and account_status='active') then return; end if;
    raise exception 'Existing profile' using errcode='23505';
  end if;
  insert into public.access_audit(action,resource_type,resource_id,decision,request_id)
    values('operator.provision.'||initial_role,'profile',target,'allowed',approval::text);
end $$;
revoke all on function calma_gateway.provision_staff(uuid,text,text,uuid)
 from public,anon,authenticated,service_role;

-- Column grants include only the fields required by projections, triggers and row locks.
grant select(id,role,account_status,display_name) on public.profiles to calma_executor;
grant select(profile_id,status,created_at) on public.professional_verifications to calma_executor;
grant select(id,status,student_id),update(status) on public.care_cases to calma_executor;
grant select(case_id,membership_id,psychologist_id,assigned_at,revoked_at),update(revoked_at)
 on public.case_members to calma_executor;
grant select(id,student_id),update(id) on public.results to calma_executor;
grant select,insert,update(revoked_at) on public.consents to calma_executor;

create policy gateway_profiles on public.profiles for select to calma_executor
 using(id=auth.uid() or role='psychologist' or (role='student' and exists(
   select from public.care_cases c where c.student_id=profiles.id)));
create policy gateway_verified on public.professional_verifications for select to calma_executor using(true);
create policy gateway_members on public.case_members for select to calma_executor
 using(psychologist_id=auth.uid() or exists(select from public.care_cases c
   where c.id=case_members.case_id and c.student_id=auth.uid()));
-- Avoid recursive membership policies. Only the isolated NOLOGIN executor may
-- enumerate case metadata. All projections below check ownership or lock_grant.
create policy gateway_cases on public.care_cases for select to calma_executor using(true);
create policy gateway_results on public.results for select to calma_executor using(student_id=auth.uid());
create policy gateway_consent_read on public.consents for select to calma_executor
 using(subject_id=auth.uid() or grantee_id=auth.uid());
create policy gateway_consent_add on public.consents for insert to calma_executor
 with check(subject_id=auth.uid());
create policy gateway_consent_end on public.consents for update to calma_executor
 using(subject_id=auth.uid() or grantee_id=auth.uid()) with check(subject_id=auth.uid());
-- FOR UPDATE/SHARE needs an UPDATE policy. Disallow actual row changes.
create policy gateway_case_lock on public.care_cases for update to calma_executor using(true) with check(false);
create policy gateway_member_lock on public.case_members for update to calma_executor using(true) with check(false);
create policy gateway_result_lock on public.results for update to calma_executor using(student_id=auth.uid()) with check(false);

grant execute on function
 calma_private.active_profile(uuid,text), calma_private.professional(uuid),
 calma_private.lock_open_case(uuid), calma_private.lock_period(uuid,uuid,uuid),
 calma_private.lock_grant(uuid,uuid,uuid,text,text), calma_private.case_access(uuid,uuid,text,text),
 calma_private.lock_revocation_path(uuid,uuid,uuid), calma_private.revoke_consent(uuid,uuid)
 to calma_executor;

-- Verified identity only from PostgREST. Never accept an actor, role or outcome.
-- Return denials as values so the audit insert commits with the RPC.
create function calma_gateway.dispatch(op text, payload jsonb)
returns jsonb language plpgsql volatile security definer set search_path=pg_catalog as $$
declare
  actor uuid := auth.uid();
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
  if actor is null or auth.jwt()->>'role' is distinct from 'authenticated' then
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
revoke all on function calma_gateway.dispatch(text,jsonb) from public,anon,authenticated,service_role;
alter function calma_gateway.dispatch(text,jsonb) owner to calma_executor;
revoke create on schema calma_gateway from calma_identity,calma_executor;
grant usage on schema calma_gateway to authenticated;
grant execute on function calma_gateway.dispatch(text,jsonb) to authenticated;

-- No privileged function in an exposed schema. Direct RPC and Edge share the same guard.
create function public.calma_access(op text,payload jsonb default '{}')
returns jsonb language sql volatile security invoker set search_path=pg_catalog as $$
  select calma_gateway.dispatch(op,payload)
$$;
revoke all on function public.calma_access(text,jsonb) from public,anon,authenticated,service_role;
grant execute on function public.calma_access(text,jsonb) to authenticated;
notify pgrst,'reload schema';
