-- No public RPC or client policies. These invoker functions run only inside
-- trusted backend transactions. Actor IDs must come from verified identity.
create function calma_private.active_profile(actor uuid, expected_role text)
returns boolean language sql stable security invoker set search_path = pg_catalog as $$
  select exists(select from public.profiles p where p.id = actor
    and p.role = expected_role and p.account_status = 'active')
$$;

create function calma_private.professional(actor uuid)
returns boolean language sql stable security invoker set search_path = pg_catalog as $$
  select calma_private.active_profile(actor, 'psychologist') and coalesce((
    select v.status = 'approved' from public.professional_verifications v
    where v.profile_id = actor order by v.created_at desc limit 1
  ), false)
$$;

create function calma_private.has_permission(actor uuid, required_permission text)
returns boolean language sql stable security invoker set search_path = pg_catalog as $$
  select case when required_permission = 'clinical.validate'
    then calma_private.professional(actor)
    else calma_private.active_profile(actor, 'admin') end
  and exists(select from public.role_permission_grants g
    where g.subject_id = actor and g.permission = required_permission
      and g.granted_at <= statement_timestamp() and g.revoked_at is null)
$$;

-- Internal predicate for student-only resources. Never pass an owner ID from a client.
create function calma_private.student_access(actor uuid, resource_owner uuid)
returns boolean language sql stable security invoker set search_path = pg_catalog as $$
  select coalesce(actor = resource_owner, false) and calma_private.active_profile(actor,'student')
$$;

-- Scope names are internal, never inferred from arbitrary client input.
-- The server must supply the current policy version for each source.
create function calma_private.case_access(actor uuid, target_case uuid, required_scope text, policy text)
returns boolean language sql stable security invoker set search_path = pg_catalog as $$
  select calma_private.professional(actor) and exists(
    select from public.care_cases c
    join public.case_members m on m.case_id = c.id and m.psychologist_id = actor
    join public.consents s on s.case_id = c.id and s.subject_id = c.student_id
                         and s.grantee_id = actor
    where c.id = target_case and c.status <> 'closed'
      and calma_private.active_profile(c.student_id,'student')
      and m.revoked_at is null and m.assigned_at <= statement_timestamp()
      and s.scope = required_scope and s.scope in ('care','care.results','care.checkins')
      and s.policy_version = policy and s.granted_at <= statement_timestamp()
      and s.revoked_at is null
  )
$$;

create function calma_private.result_access(actor uuid, target_case uuid, target_result uuid, policy text)
returns boolean language sql stable security invoker set search_path = pg_catalog as $$
  select calma_private.case_access(actor,target_case,'care.results',policy) and exists(
    select from public.care_cases c
    join public.results r on r.student_id = c.student_id
    join public.assessments a on a.id = r.assessment_id
    left join public.assignments x on x.id = a.assignment_id
    where c.id = target_case and r.id = target_result
      and (c.share_result_id = r.id or x.case_id = c.id)
  )
$$;

create function calma_private.lumi_consent(student uuid, required_scope text, policy text)
returns boolean language sql stable security invoker set search_path = pg_catalog as $$
  select calma_private.active_profile(student,'student') and exists(
    select from public.consents s where s.subject_id = student and s.grantee_id is null
      and s.case_id is null and s.scope = required_scope and s.scope like 'lumi.%'
      and s.policy_version = policy and s.granted_at <= statement_timestamp() and s.revoked_at is null
  )
$$;

create function calma_private.reject_change()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  raise exception 'Immutable Calma record' using errcode = '23514';
end
$$;

create trigger immutable_result before update or delete on public.results
  for each row execute function calma_private.reject_change();
create trigger immutable_audit before update or delete on public.access_audit
  for each row execute function calma_private.reject_change();
create trigger immutable_decision before update or delete on public.operational_decisions
  for each row execute function calma_private.reject_change();
create trigger immutable_identity before update of id, role on public.profiles
  for each row execute function calma_private.reject_change();

-- Consent, membership and permissions can only be revoked. New grant = new record.
create function calma_private.revoke_only()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  if tg_op = 'DELETE' or old.revoked_at is not null or new.revoked_at is null
    or new.revoked_at > clock_timestamp()
    or (to_jsonb(new) - 'revoked_at') <> (to_jsonb(old) - 'revoked_at') then
    raise exception 'Invalid revocation' using errcode = '23514';
  end if;
  return new;
end
$$;
create trigger consent_history before update or delete on public.consents
  for each row execute function calma_private.revoke_only();
create trigger permission_history before update or delete on public.role_permission_grants
  for each row execute function calma_private.revoke_only();
create trigger membership_history before update or delete on public.case_members
  for each row execute function calma_private.revoke_only();

create function calma_private.validate_grant()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  if tg_table_name = 'role_permission_grants' then
    if (case when new.permission = 'clinical.validate'
      then calma_private.professional(new.subject_id)
      else calma_private.active_profile(new.subject_id,'admin') end) then
      return new;
    end if;
  elsif tg_table_name = 'case_members' then
    if calma_private.professional(new.psychologist_id) then return new; end if;
  elsif tg_table_name = 'consents' then
    if calma_private.active_profile(new.subject_id,'student')
      and (new.grantee_id is null or calma_private.professional(new.grantee_id)) then
      return new;
    end if;
  end if;
  raise exception 'Invalid recipient' using errcode = '42501';
end
$$;
create trigger permission_recipient before insert on public.role_permission_grants
  for each row execute function calma_private.validate_grant();
create trigger consent_recipient before insert on public.consents
  for each row execute function calma_private.validate_grant();
create trigger case_professional before insert on public.case_members
  for each row execute function calma_private.validate_grant();

-- Each operational mutation consumes a fresh reasoned decision, created in the
-- same transaction. No clinical content, reasons or document keys in access_audit.
create function calma_private.authorize_decision()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  required_permission text;
begin
  if new.transaction_id <> pg_current_xact_id() then
    raise exception 'Invalid transaction' using errcode = '23514';
  end if;
  required_permission := case new.target_type
    when 'account' then 'admin.accounts'
    when 'verification' then 'admin.credentials'
    when 'community_report' then 'moderation.review'
    when 'service_setting' then 'admin.settings' end;
  if not calma_private.has_permission(new.actor_id,required_permission)
    or (new.target_type = 'account' and new.target_reference = new.actor_id::text) then
    raise exception 'Decision forbidden' using errcode = '42501';
  end if;
  insert into public.access_audit(actor_id,action,resource_type,resource_id,decision,request_id)
    values (new.actor_id,required_permission,new.target_type,new.id,'allowed',new.request_id);
  return new;
end
$$;

create trigger decision_grant after insert on public.operational_decisions
  for each row execute function calma_private.authorize_decision();

create function calma_private.require_decision()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  kind text;
  target text;
  decision uuid;
  reviewer uuid;
  outcome text;
  rationale text;
begin
  if tg_table_name = 'profiles' then
    if tg_op = 'INSERT' and new.account_status = 'active' and new.status_decision_id is null then return new; end if;
    kind := 'account';
    target := new.id::text;
    decision := new.status_decision_id;
    outcome := new.account_status;
  elsif tg_table_name = 'professional_verifications' then
    if not calma_private.active_profile(new.profile_id,'psychologist') then
      raise exception 'Not a professional profile' using errcode = '42501';
    end if;
    if tg_op = 'INSERT' and new.status = 'pending' and new.decision_id is null then return new; end if;
    if tg_op <> 'UPDATE' or old.status <> 'pending' or new.status = 'pending'
      or new.profile_id <> old.profile_id or new.id <> old.id or new.created_at <> old.created_at
      or new.private_document_reference is distinct from old.private_document_reference then
      raise exception 'Invalid verification change' using errcode = '23514';
    end if;
    kind := 'verification';
    target := new.id::text;
    decision := new.decision_id;
    reviewer := new.reviewed_by;
    outcome := new.status;
    rationale := new.decision_reason;
  elsif tg_table_name = 'community_reports' then
    if tg_op = 'INSERT' and new.status = 'pending' and new.reviewed_by is null and new.decision_id is null then return new; end if;
    if new.reviewed_by is null or new.status = 'pending' then
      raise exception 'Missing moderator' using errcode = '23514';
    end if;
    kind := 'community_report';
    target := new.id::text;
    decision := new.decision_id;
    reviewer := new.reviewed_by;
    outcome := new.status;
  else
    kind := 'service_setting';
    target := new.key;
    decision := new.decision_id;
    reviewer := new.updated_by;
    outcome := 'update';
  end if;
  if not exists(select from public.operational_decisions d where d.id = decision
    and d.target_type = kind and d.target_reference = target and d.action = outcome
    and (reviewer is null or d.actor_id = reviewer) and (rationale is null or d.reason = rationale)
    and d.transaction_id = pg_current_xact_id()) then
    raise exception 'Matching operational decision required' using errcode = '42501';
  end if;
  return new;
end
$$;
create trigger account_decision before insert or update of account_status,status_decision_id on public.profiles
  for each row execute function calma_private.require_decision();
create trigger verification_decision before insert or update on public.professional_verifications
  for each row execute function calma_private.require_decision();
create trigger report_decision before insert or update on public.community_reports
  for each row execute function calma_private.require_decision();
create trigger setting_decision before insert or update on public.service_settings
  for each row execute function calma_private.require_decision();

revoke all on all functions in schema calma_private from public, anon, authenticated, service_role;
