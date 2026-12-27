-- One atomic statement keeps LOCK TABLE and all DDL together under the CLI's
-- implicit batch transaction, including the runner-managed version insert.
do $calma_005$
begin
-- Foundation 4A.2 refinement. Run atomically after 004.
-- An optional result-specific grant narrows a live care.results permission.
-- Its parent ID is resolved by the database, never supplied by the client.
lock table public.care_cases, public.case_members, public.consents in access exclusive mode;
alter table public.consents
  add column result_id uuid,
  add column parent_consent_id uuid references public.consents(id),
  add constraint consent_result_owner foreign key(result_id,subject_id)
    references public.results(id,student_id),
  add constraint consent_result_scope check (
    (result_id is null and parent_consent_id is null) or
    (scope='care.results' and result_id is not null and parent_consent_id is not null)
  );
drop index public.active_consent_period;
create unique index active_consent_period on public.consents(membership_id,scope,policy_version)
  where membership_id is not null and revoked_at is null and result_id is null;
create unique index active_result_permission on public.consents(parent_consent_id,result_id)
  where result_id is not null and revoked_at is null;

-- In one short transaction: case -> membership -> base consent -> optional
-- result consent -> assignment -> assessment -> result. An initial lookup of
-- immutable keys is routing only. Re-read authorization after locking.
-- A row UPDATE may already hold its target when a BEFORE trigger runs.
-- NOWAIT prevents waiting in reverse order. On 55P03 retry the entire request
-- with fresh authorization, never reuse an earlier positive decision.
create function calma_private.lock_open_case(target_case uuid)
returns uuid language plpgsql volatile security invoker set search_path = pg_catalog as $$
declare
  owner_id uuid;
begin
  select student_id into owner_id from public.care_cases
    where id=target_case and status <> 'closed' for update nowait;
  return owner_id;
end
$$;

create function calma_private.lock_period(target_case uuid, clinician uuid, expected uuid)
returns uuid language plpgsql volatile security invoker set search_path = pg_catalog as $$
declare
  student uuid;
  period_id uuid;
begin
  student := calma_private.lock_open_case(target_case);
  if student is null then return null; end if;
  select membership_id into period_id from public.case_members
    where case_id=target_case and psychologist_id=clinician
      and (expected is null or membership_id=expected)
      and revoked_at is null and assigned_at <= statement_timestamp()
    for update nowait;
  if not found or not calma_private.active_profile(student,'student')
    or not calma_private.professional(clinician) then return null; end if;
  return period_id;
end
$$;

create function calma_private.lock_grant(actor uuid, target_case uuid, expected uuid,
  required_scope text, policy text)
returns public.consents language plpgsql volatile security invoker set search_path = pg_catalog as $$
declare
  period_id uuid;
  permission public.consents;
begin
  period_id := calma_private.lock_period(target_case,actor,expected);
  if period_id is null then return null; end if;
  select s.* into permission from public.consents s
    where s.membership_id=period_id and s.case_id=target_case and s.grantee_id=actor
      and s.scope=required_scope and s.policy_version=policy and s.result_id is null
      and s.granted_at <= statement_timestamp() and s.revoked_at is null
    for update nowait;
  if not found or not calma_private.active_profile(permission.subject_id,'student')
    or not calma_private.professional(actor) then return null; end if;
  return permission;
end
$$;

create or replace function calma_private.case_access(actor uuid, target_case uuid, required_scope text, policy text)
returns boolean language plpgsql volatile security invoker set search_path = pg_catalog as $$
begin
  return (calma_private.lock_grant(actor,target_case,null,required_scope,policy)).id is not null;
end
$$;

-- Serialize new periods with closure. Do not permit reusing a revoked period.
create or replace function calma_private.check_period()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  if calma_private.lock_open_case(new.case_id) is null then
    raise exception 'Case not open' using errcode='42501';
  end if;
  if new.revoked_at is not null or new.assigned_at > clock_timestamp() or exists (
    select from public.case_members m where m.case_id=new.case_id
      and m.psychologist_id=new.psychologist_id and m.revoked_at > new.assigned_at
  ) then
    raise exception 'Invalid membership period' using errcode='23514';
  end if;
  return new;
end
$$;

create function calma_private.end_case_periods()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  -- The parent row is already locked by the closing UPDATE.
  perform 1 from public.case_members where case_id=new.id and revoked_at is null
    order by membership_id for update nowait;
  update public.case_members set revoked_at=clock_timestamp()
    where case_id=new.id and revoked_at is null;
  return new;
end
$$;
create trigger end_case_periods after update of status on public.care_cases
  for each row when (new.status='closed' and old.status <> 'closed')
  execute function calma_private.end_case_periods();

-- Repair open periods on already closed cases under the migration locks.
update public.case_members m set revoked_at=clock_timestamp()
  from public.care_cases c where c.id=m.case_id and c.status='closed' and m.revoked_at is null;

create or replace function calma_private.require_current_period()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  clinician uuid := (to_jsonb(new) ->> tg_argv[0])::uuid;
  base public.consents;
begin
  if tg_table_name='consents' then
    if new.revoked_at is not null or new.granted_at > clock_timestamp()
      or new.parent_consent_id is not null then
      raise exception 'Invalid grant' using errcode='23514';
    end if;
    if clinician is null then return new; end if;
  end if;
  if tg_op='UPDATE' and new.membership_id is distinct from old.membership_id then
    raise exception 'Historical membership is immutable' using errcode='23514';
  end if;
  if new.membership_id is null or
     calma_private.lock_period(new.case_id,clinician,new.membership_id) is null then
    raise exception 'Current membership required' using errcode='42501';
  end if;
  if tg_table_name='consents' then
    if exists(select from public.case_members where membership_id=new.membership_id
              and assigned_at > new.granted_at) then
      raise exception 'Consent predates membership' using errcode='42501';
    end if;
    if new.result_id is not null then
      base := calma_private.lock_grant(clinician,new.case_id,new.membership_id,'care.results',new.policy_version);
      if base.id is null or base.subject_id <> new.subject_id or new.granted_at < base.granted_at then
        raise exception 'Current result permission required' using errcode='42501';
      end if;
      perform 1 from public.results where id=new.result_id and student_id=new.subject_id for share nowait;
      if not found then raise exception 'Result unavailable' using errcode='42501'; end if;
      new.parent_consent_id := base.id;
    end if;
  end if;
  return new;
end
$$;

-- Normal revocation takes the parent locks before touching the target row.
-- The trigger below also protects standalone owner DML, where PostgreSQL may
-- already hold the target tuple. In that path parent acquisition cannot wait.
create function calma_private.lock_revocation_path(target_case uuid, period_id uuid, parent_id uuid)
returns void language plpgsql volatile security invoker set search_path = pg_catalog as $$
begin
  if target_case is not null then
    perform 1 from public.care_cases where id=target_case for update nowait;
    if period_id is not null then
      perform 1 from public.case_members where membership_id=period_id and case_id=target_case
        for update nowait;
    end if;
    if parent_id is not null then
      perform 1 from public.consents where id=parent_id and membership_id=period_id
        for update nowait;
    end if;
  end if;
end
$$;

create function calma_private.guard_revocation()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  if tg_table_name='case_members' then
    perform calma_private.lock_revocation_path(old.case_id,null,null);
  else
    perform calma_private.lock_revocation_path(old.case_id,old.membership_id,old.parent_consent_id);
  end if;
  return new;
end
$$;
create trigger guard_period_end before update of revoked_at on public.case_members
  for each row execute function calma_private.guard_revocation();
create trigger guard_consent_end before update of revoked_at on public.consents
  for each row execute function calma_private.guard_revocation();

-- Even a former recipient's consent can be revoked. Do not require an open
-- case here. Lock the base grant first when withdrawing an individual share.
create or replace function calma_private.revoke_consent(actor uuid, consent_id uuid)
returns timestamptz language plpgsql volatile security invoker set search_path = pg_catalog as $$
declare
  route public.consents;
  revoked timestamptz;
begin
  select * into route from public.consents where id=consent_id and subject_id=actor;
  if not found then raise exception 'Consent unavailable' using errcode='42501'; end if;
  perform calma_private.lock_revocation_path(route.case_id,route.membership_id,route.parent_consent_id);
  select revoked_at into revoked from public.consents
    where id=consent_id and subject_id=actor for update nowait;
  if not found or not calma_private.active_profile(actor,'student') then
    raise exception 'Consent unavailable' using errcode='42501';
  end if;
  if revoked is null then
    update public.consents set revoked_at=clock_timestamp()
      where id=consent_id and subject_id=actor returning revoked_at into revoked;
  end if;
  return revoked;
end
$$;

-- Only the owner or the issuing clinician may use an assignment. A fresh
-- grant to the same person on a different membership never qualifies.
create function calma_private.assignment_access(actor uuid, target_assignment uuid,
  policy text, allow_submitted boolean default false)
returns boolean language plpgsql volatile security invoker set search_path = pg_catalog as $$
declare
  route public.assignments;
  permission public.consents;
begin
  select * into route from public.assignments where id=target_assignment;
  if not found or actor is null or actor not in (route.student_id,route.assigned_by) then
    return false;
  end if;
  permission := calma_private.lock_grant(route.assigned_by,route.case_id,route.membership_id,'care',policy);
  if permission.id is null then return false; end if;
  perform 1 from public.assignments x where x.id=target_assignment
    and x.student_id=permission.subject_id and x.assigned_by=permission.grantee_id
    and x.case_id=permission.case_id and x.membership_id=permission.membership_id
    and (x.status in ('assigned','in_progress') or (allow_submitted and x.status='submitted'))
    for update nowait;
  return found;
end
$$;

-- Raw assessment work is student-owned. An unassigned assessment is
-- permitted only for SRQ-20. Activation and scoring gates remain separate.
create function calma_private.assessment_access(student uuid, target_assessment uuid,
  policy text, submitted boolean default false)
returns boolean language plpgsql volatile security invoker set search_path = pg_catalog as $$
declare
  task uuid;
begin
  select assignment_id into task from public.assessments
    where id=target_assessment and student_id=student;
  if not found then return false; end if;
  if task is not null and not calma_private.assignment_access(student,task,policy,submitted) then
    return false;
  end if;
  perform 1 from public.assessments a
    join public.instrument_versions i on i.id=a.instrument_version_id
    where a.id=target_assessment and a.student_id=student
      and a.assignment_id is not distinct from task
      and (task is null)=(i.instrument_code='SRQ-20')
      and a.status=(case when submitted then 'submitted' else 'in_progress' end)
    for update of a nowait;
  return found and calma_private.active_profile(student,'student');
end
$$;

-- Authorize new work and recheck the existing link before draft or submit.
-- The original instrument guard still enforces activation, coding and counts.
create function calma_private.guard_assessment_work()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  policy text := current_setting('calma.care_policy',true);
  student uuid;
  permitted boolean;
begin
  if tg_table_name='assessments' then
    if tg_op='INSERT' then
      permitted := new.status='in_progress' and (new.assignment_id is null or
        calma_private.assignment_access(new.student_id,new.assignment_id,policy));
    else
      permitted := (old.id,old.student_id,old.assignment_id,old.instrument_version_id)
        is not distinct from (new.id,new.student_id,new.assignment_id,new.instrument_version_id)
        and calma_private.assessment_access(old.student_id,old.id,policy);
    end if;
  elsif tg_table_name='answers' then
    select student_id into student from public.assessments where id=new.assessment_id;
    permitted := calma_private.assessment_access(student,new.assessment_id,policy);
  else
    permitted := calma_private.assessment_access(new.student_id,new.assessment_id,policy,true);
  end if;
  if permitted is not true then
    raise exception 'Assessment access denied' using errcode='42501';
  end if;
  return new;
end
$$;

-- PostgreSQL invokes same-kind triggers in name order. Check access before
-- any existing instrument, answer or result validation.
create trigger access_before_assessment before insert or update on public.assessments
  for each row execute function calma_private.guard_assessment_work();
create trigger access_before_answer before insert or update on public.answers
  for each row execute function calma_private.guard_assessment_work();
create trigger access_before_result before insert on public.results
  for each row execute function calma_private.guard_assessment_work();

-- A case's share_result_id is a request reference only, never a grant.
-- A current assignment result needs the matching membership. Anything else
-- (including self-screening) requires one additional explicit result grant.
create or replace function calma_private.result_access(actor uuid, target_case uuid, target_result uuid, policy text)
returns boolean language plpgsql volatile security invoker set search_path = pg_catalog as $$
declare
  base public.consents;
  explicitly_shared boolean;
  task uuid;
begin
  base := calma_private.lock_grant(actor,target_case,null,'care.results',policy);
  if base.id is null then return false; end if;
  perform 1 from public.consents s where s.parent_consent_id=base.id
    and s.result_id=target_result and s.subject_id=base.subject_id
    and s.grantee_id=actor and s.case_id=target_case and s.membership_id=base.membership_id
    and s.scope='care.results' and s.policy_version=policy
    and s.granted_at <= statement_timestamp() and s.revoked_at is null
    for update nowait;
  explicitly_shared := found;
  select a.assignment_id into task from public.results r
    join public.assessments a on a.id=r.assessment_id
    where r.id=target_result and r.student_id=base.subject_id;
  if not found then return false; end if;
  if not explicitly_shared then
    perform 1 from public.assignments x where x.id=task and x.status='submitted'
      and x.student_id=base.subject_id and x.assigned_by=actor
      and x.case_id=target_case and x.membership_id=base.membership_id
      for share nowait;
    if not found then return false; end if;
  end if;
  perform 1 from public.results r join public.assessments a on a.id=r.assessment_id
    where r.id=target_result and r.student_id=base.subject_id and a.status='submitted'
      and a.student_id=base.subject_id and a.assignment_id is not distinct from task
    for share of a,r nowait;
  return found;
end
$$;

revoke all on all functions in schema calma_private from public, anon, authenticated, service_role;
end
$calma_005$;
