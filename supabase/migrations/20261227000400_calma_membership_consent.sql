-- One atomic statement keeps LOCK TABLE and all DDL together under the CLI's
-- implicit batch transaction, including the runner-managed version insert.
do $calma_004$
begin
-- 4A.2. PostgreSQL 15+. Run as ONE transaction through the migration runner.
-- Fail before any DDL if the runner does not provide a transaction.
lock table public.case_members, public.consents, public.appointments, public.assignments
  in access exclusive mode;

-- The old PK makes each historical pair unambiguous. Refuse orphaned personal
-- consents rather than attach them silently to some future clinician.
do $$
begin
  if exists (
    select from public.consents s where s.grantee_id is not null and not exists (
      select from public.case_members m where m.case_id = s.case_id
        and m.psychologist_id = s.grantee_id and m.assigned_at <= s.granted_at
    )
  ) then
    raise exception 'Review unmatched legacy case consent before migration' using errcode = '23514';
  end if;
end
$$;

alter table public.case_members
  add column membership_id uuid not null default gen_random_uuid(),
  add constraint membership_identity unique (membership_id, case_id, psychologist_id),
  alter column assigned_at set default statement_timestamp();
create unique index one_current_membership on public.case_members(case_id, psychologist_id)
  where revoked_at is null;
create index membership_history_by_case on public.case_members(case_id, psychologist_id, assigned_at desc);

alter table public.appointments add column membership_id uuid;
alter table public.assignments add column membership_id uuid;
alter table public.consents add column membership_id uuid;

-- Backfill only the new FK. The exclusive locks above cover these targeted
-- trigger suspensions. No application roles, RLS or FK checks are disabled.
alter table public.consents disable trigger consent_history;
update public.consents s set membership_id = m.membership_id
from public.case_members m where m.case_id = s.case_id and m.psychologist_id = s.grantee_id;
alter table public.consents enable trigger consent_history;

alter table public.appointments disable trigger clinician_write;
update public.appointments a set membership_id = m.membership_id
from public.case_members m where m.case_id = a.case_id and m.psychologist_id = a.psychologist_id;
alter table public.appointments enable trigger clinician_write;

-- Existing assignments are impossible with the Phase 4A.1 instrument lock.
-- If drift has introduced any, stop rather than bypass the clinical guards.
alter table public.assignments alter column membership_id set not null;

alter table public.appointments
  alter column membership_id set not null,
  add constraint appointment_membership foreign key(membership_id,case_id,psychologist_id)
    references public.case_members(membership_id,case_id,psychologist_id),
  drop constraint appointments_case_id_psychologist_id_fkey;
alter table public.assignments
  add constraint assignment_membership foreign key(membership_id,case_id,assigned_by)
    references public.case_members(membership_id,case_id,psychologist_id),
  drop constraint assignments_case_id_assigned_by_fkey;
alter table public.case_members
  drop constraint case_members_pkey,
  add primary key(membership_id);

alter table public.consents
  alter column granted_at set default statement_timestamp(),
  add constraint consent_membership foreign key(membership_id,case_id,grantee_id)
    references public.case_members(membership_id,case_id,psychologist_id),
  add constraint consent_policy_nonblank check (policy_version ~ '[^[:space:]]'),
  add constraint consent_scope_binding check (
    (scope in ('care','care.results','care.checkins') and membership_id is not null
      and case_id is not null and grantee_id is not null)
    or (scope in ('lumi.chat','lumi.checkins','lumi.diary') and membership_id is null
      and case_id is null and grantee_id is null)
  );

-- The old grant stays linked to the closed period. A later period requires
-- a new affirmative grant even for the same student, clinician and policy.
create unique index active_consent_period on public.consents(membership_id,scope,policy_version)
  where membership_id is not null and revoked_at is null;
drop index public.active_consent_person;

create or replace function calma_private.case_access(actor uuid, target_case uuid, required_scope text, policy text)
returns boolean language sql stable security invoker set search_path = pg_catalog as $$
  select calma_private.professional(actor) and exists(
    select from public.care_cases c
    join public.case_members m on m.case_id = c.id and m.psychologist_id = actor
    join public.consents s on s.case_id = c.id and s.subject_id = c.student_id
                         and s.grantee_id = actor and s.membership_id = m.membership_id
    where c.id = target_case and c.status <> 'closed'
      and calma_private.active_profile(c.student_id,'student')
      and m.revoked_at is null and m.assigned_at <= statement_timestamp()
      and s.scope = required_scope and s.scope in ('care','care.results','care.checkins')
      and s.policy_version = policy and s.granted_at <= statement_timestamp()
      and s.revoked_at is null
  )
$$;

-- No backdating a second period over the previous one. Concurrent active
-- inserts are also serialized by one_current_membership.
create function calma_private.check_period()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  if new.revoked_at is not null or new.assigned_at > clock_timestamp() or exists (
    select from public.case_members m where m.case_id = new.case_id
      and m.psychologist_id = new.psychologist_id and m.revoked_at > new.assigned_at
  ) then
    raise exception 'Invalid membership period' using errcode = '23514';
  end if;
  return new;
end
$$;
create trigger check_period before insert on public.case_members
  for each row execute function calma_private.check_period();

-- The service resolves the exact membership from the case under a verified
-- identity. Lock it against concurrent revocation, never substitute a new ID.
create function calma_private.require_current_period()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  clinician uuid := (to_jsonb(new) ->> tg_argv[0])::uuid;
  effective_at timestamptz := statement_timestamp();
begin
  if tg_table_name = 'consents' then
    if new.revoked_at is not null or new.granted_at > clock_timestamp() then
      raise exception 'Invalid grant time' using errcode = '23514';
    end if;
    if clinician is null then return new; end if;
    effective_at := new.granted_at;
  end if;
  if tg_op = 'UPDATE' and old.membership_id is distinct from new.membership_id then
    raise exception 'Historical membership is immutable' using errcode = '23514';
  end if;
  perform from public.case_members m
    join public.care_cases c on c.id = m.case_id
    where m.membership_id = new.membership_id and m.case_id = new.case_id
      and m.psychologist_id = clinician and m.revoked_at is null
      and m.assigned_at <= effective_at and c.status <> 'closed'
    for update of m;
  if not found then
    raise exception 'Current membership required' using errcode = '42501';
  end if;
  return new;
end
$$;
create trigger current_period before insert on public.consents
  for each row execute function calma_private.require_current_period('grantee_id');
create trigger current_period before insert or update on public.appointments
  for each row execute function calma_private.require_current_period('psychologist_id');
create trigger current_period before insert or update on public.assignments
  for each row execute function calma_private.require_current_period('assigned_by');

-- Caller must supply the verified subject, never an actor from the request body.
-- Missing/foreign grants are indistinguishable. Owner retries preserve the time.
create function calma_private.revoke_consent(actor uuid, consent_id uuid)
returns timestamptz language plpgsql security invoker set search_path = pg_catalog as $$
declare
  revoked timestamptz;
begin
  select s.revoked_at into revoked from public.consents s
    where s.id = consent_id and s.subject_id = actor
      and calma_private.active_profile(actor,'student') for update;
  if not found then
    raise exception 'Consent unavailable' using errcode = '42501';
  end if;
  if revoked is null then
    update public.consents set revoked_at = clock_timestamp()
      where id = consent_id and subject_id = actor returning revoked_at into revoked;
  end if;
  return revoked;
end
$$;

-- Moderators may decide a report but may never retarget it to another object.
create trigger immutable_report_target before update of target_id,target_type on public.community_reports
  for each row execute function calma_private.reject_change();

revoke all on function calma_private.check_period(), calma_private.require_current_period(),
  calma_private.revoke_consent(uuid,uuid), calma_private.case_access(uuid,uuid,text,text)
  from public, anon, authenticated, service_role;
end
$calma_004$;
