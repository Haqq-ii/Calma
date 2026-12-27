-- Internal guardrails, not an API. No score or clinical activation in Phase 4A.1.
create function calma_private.touch_updated_at()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  new.updated_at := clock_timestamp();
  return new;
end
$$;
create trigger touch_time before update on public.care_cases
  for each row execute function calma_private.touch_updated_at();
create trigger touch_time before update on public.answers
  for each row execute function calma_private.touch_updated_at();
create trigger touch_time before update on public.daily_checkins
  for each row execute function calma_private.touch_updated_at();
create trigger touch_time before update on public.diary_entries
  for each row execute function calma_private.touch_updated_at();
create trigger touch_time before update on public.service_settings
  for each row execute function calma_private.touch_updated_at();

create function calma_private.student_owner()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  student uuid := (to_jsonb(new) ->> tg_argv[0])::uuid;
begin
  if not calma_private.active_profile(student,'student')
    or (tg_op = 'UPDATE' and (to_jsonb(old) ->> tg_argv[0])::uuid <> student) then
    raise exception 'Invalid student owner' using errcode = '42501';
  end if;
  return new;
end
$$;
create trigger student_owner before insert or update on public.care_cases
  for each row execute function calma_private.student_owner('student_id');
create trigger student_owner before insert or update on public.daily_checkins
  for each row execute function calma_private.student_owner('student_id');
create trigger student_owner before insert or update on public.diary_entries
  for each row execute function calma_private.student_owner('student_id');
create trigger student_owner before insert or update on public.conversations
  for each row execute function calma_private.student_owner('student_id');
create trigger student_owner before insert or update on public.assessments
  for each row execute function calma_private.student_owner('student_id');
create trigger student_owner before insert or update on public.assignments
  for each row execute function calma_private.student_owner('student_id');
create trigger student_owner before insert or update on public.community_aliases
  for each row execute function calma_private.student_owner('owner_id');
create trigger student_owner before insert or update on public.community_blocks
  for each row execute function calma_private.student_owner('owner_id');
create trigger student_owner before insert or update on public.community_reports
  for each row execute function calma_private.student_owner('reporter_id');

-- care_policy is supplied by the trusted service for the current transaction.
-- No default version. Absence of an approved policy blocks writes.
create function calma_private.clinician_write()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  actor uuid := (to_jsonb(new) ->> tg_argv[0])::uuid;
begin
  if not calma_private.case_access(actor,new.case_id,'care',current_setting('calma.care_policy',true))
    or (tg_op = 'UPDATE' and (old.case_id <> new.case_id or
      (to_jsonb(old) ->> tg_argv[0])::uuid is distinct from actor)) then
    raise exception 'Case access denied' using errcode = '42501';
  end if;
  if tg_table_name in ('inference_runs','assignments') and (
    not exists(select from public.care_cases c where c.id = new.case_id and c.status in ('assessed','follow_up'))
    or exists(select from public.safety_events e join public.care_cases c on c.student_id = e.subject_id
      where c.id = new.case_id and e.review_state <> 'closed')
  ) then
    raise exception 'Routine flow blocked' using errcode = '23514';
  end if;
  return new;
end
$$;
create trigger clinician_write before insert or update on public.assessment_facts
  for each row execute function calma_private.clinician_write('author_id');
create trigger clinician_write before insert or update on public.diagnoses
  for each row execute function calma_private.clinician_write('author_id');
create trigger clinician_write before insert or update on public.care_plans
  for each row execute function calma_private.clinician_write('author_id');
create trigger clinician_write before insert or update on public.inference_runs
  for each row execute function calma_private.clinician_write('initiated_by');
create trigger clinician_write before insert or update on public.appointments
  for each row execute function calma_private.clinician_write('psychologist_id');
create trigger clinician_write before insert or update on public.assignments
  for each row execute function calma_private.clinician_write('assigned_by');

create function calma_private.check_recommendation()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  actor uuid;
begin
  if tg_op = 'INSERT' then
    if new.state <> 'suggested' or new.decided_by is not null or new.decided_at is not null
      or new.decision_reason is not null or new.idempotency_key is not null then
      raise exception 'Expected suggestion' using errcode = '23514';
    end if;
    select initiated_by into actor from public.inference_runs where id = new.run_id;
  else
    actor := new.decided_by;
    if (new.case_id,new.run_id,new.instrument_code,new.reason,new.id) is distinct from
       (old.case_id,old.run_id,old.instrument_code,old.reason,old.id)
       or not ((old.state = 'suggested' and new.state in ('approved','rejected')) or
         (old.state = 'approved' and new.state = 'assigned'
         and (to_jsonb(new) - 'state') = (to_jsonb(old) - 'state')
         and exists(select from public.assignments where recommendation_id = new.id))) then
      raise exception 'Invalid decision transition' using errcode = '23514';
    end if;
  end if;
  if not calma_private.case_access(actor,new.case_id,'care',current_setting('calma.care_policy',true)) then
    raise exception 'Decision forbidden' using errcode = '42501';
  end if;
  return new;
end
$$;
create trigger recommendation_guard before insert or update on public.recommendations
  for each row execute function calma_private.check_recommendation();

create function calma_private.check_instrument()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  code text;
begin
  select instrument_code into code from public.instrument_versions
    where id = new.instrument_version_id and status = 'active';
  if code is null then
    raise exception 'Instrument locked' using errcode = '23514';
  end if;
  if tg_table_name = 'assignments' then
    if not exists(select from public.recommendations r where r.id = new.recommendation_id
      and r.case_id = new.case_id and r.instrument_code = code and r.decided_by = new.assigned_by
      and r.state in ('approved','assigned')) then
      raise exception 'No matching approval' using errcode = '23514';
    end if;
  else
    if (code = 'SRQ-20') <> (new.assignment_id is null) or
      (new.assignment_id is not null and not exists(select from public.assignments x
        where x.id = new.assignment_id and x.status in ('assigned','in_progress')
          and calma_private.case_access(x.assigned_by,x.case_id,'care',current_setting('calma.care_policy',true)))) then
      raise exception 'Invalid assignment' using errcode = '23514';
    end if;
    if tg_op = 'UPDATE' and (old.status <> 'in_progress' or
      (old.instrument_version_id,old.assignment_id) is distinct from (new.instrument_version_id,new.assignment_id)) then
      raise exception 'Invalid assessment transition' using errcode = '23514';
    end if;
    if new.status = 'submitted' and (select count(*) from public.answers a where a.assessment_id = new.id)
      <> (case code when 'SRQ-20' then 20 when 'PHQ-9' then 9 when 'PSS-10' then 10 else 7 end) then
      raise exception 'Incomplete answers' using errcode = '23514';
    end if;
  end if;
  return new;
end
$$;
create trigger instrument_guard before insert or update on public.assessments
  for each row execute function calma_private.check_instrument();
create trigger instrument_guard before insert or update on public.assignments
  for each row execute function calma_private.check_instrument();

create function calma_private.check_answer()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  code text;
begin
  if tg_op = 'UPDATE' and (new.assessment_id,new.item_index) <> (old.assessment_id,old.item_index) then
    raise exception 'Answer identity immutable' using errcode = '23514';
  end if;
  select i.instrument_code into code from public.assessments a
    join public.instrument_versions i on i.id = a.instrument_version_id
    where a.id = new.assessment_id and a.status = 'in_progress' and i.status = 'active'
    for update of a;
  if code is null or new.item_index > (case code when 'SRQ-20' then 20 when 'PHQ-9' then 9 when 'PSS-10' then 10 else 7 end)
    or new.response > (case code when 'SRQ-20' then 1 when 'PHQ-9' then 3 when 'GAD-7' then 3 else 4 end) then
    raise exception 'Invalid answer' using errcode = '23514';
  end if;
  return new;
end
$$;
create trigger answer_guard before insert or update on public.answers
  for each row execute function calma_private.check_answer();
create trigger keep_answers before delete on public.answers
  for each row execute function calma_private.reject_change();

create function calma_private.check_result()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  if not exists(select from public.assessments a join public.instrument_versions i on i.id = a.instrument_version_id
    where a.id = new.assessment_id and a.status = 'submitted' and i.status = 'active'
    and new.scale_max = case i.instrument_code when 'SRQ-20' then 20 when 'PHQ-9' then 27
      when 'GAD-7' then 21 when 'PSS-10' then 40 when 'ISI' then 28 end) then
    raise exception 'Invalid result' using errcode = '23514';
  end if;
  return new;
end
$$;
create trigger result_guard before insert on public.results
  for each row execute function calma_private.check_result();

-- A draft can only be edited while its parent is a draft. A new version
-- is needed to change released material.
create function calma_private.check_plan_item()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  parent_id uuid;
begin
  if tg_op = 'DELETE' then parent_id := old.plan_id; else parent_id := new.plan_id; end if;
  if tg_op = 'UPDATE' and old.plan_id <> new.plan_id then
    raise exception 'Cannot move plan item' using errcode = '23514';
  end if;
  perform from public.care_plans p where p.id = parent_id and p.status = 'draft'
    and calma_private.case_access(p.author_id,p.case_id,'care',current_setting('calma.care_policy',true))
    for update;
  if not found then raise exception 'Plan not editable' using errcode = '42501'; end if;
  if tg_op = 'DELETE' then return old; end if;
  if new.content_version_id is not null and not exists(select from public.education_content_versions
    where id = new.content_version_id and status = 'released') then
    raise exception 'Content not released' using errcode = '23514';
  end if;
  return new;
end
$$;
create trigger plan_item_guard before insert or update or delete on public.care_plan_items
  for each row execute function calma_private.check_plan_item();

create function calma_private.check_plan()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  if (tg_op = 'INSERT' and new.status <> 'draft')
    or (tg_op = 'UPDATE' and old.status = 'draft' and new.status not in ('draft','released'))
    or (tg_op = 'UPDATE' and old.status <> 'draft' and
      (old.status <> 'released' or new.status not in ('revised','closed')
        or (to_jsonb(new) - 'status') <> (to_jsonb(old) - 'status')))
    or (new.status = 'released' and not exists(select from public.care_plan_items where plan_id = new.id)) then
    raise exception 'Invalid plan transition' using errcode = '23514';
  end if;
  return new;
end
$$;
create trigger plan_guard before insert or update on public.care_plans
  for each row execute function calma_private.check_plan();

-- A stored LUMI context records what was actually used, never an unchecked
-- list requested by the client. Validate the base permission and each source.
create function calma_private.message_consent()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
declare
  student uuid;
  policy text := current_setting('calma.lumi_policy',true);
begin
  select student_id into student from public.conversations where id = new.conversation_id;
  if not calma_private.lumi_consent(student,'lumi.chat',policy) or exists(
    select from jsonb_array_elements_text(new.context_scopes) as source(scope)
    where not calma_private.lumi_consent(student,source.scope,policy)
  ) then
    raise exception 'LUMI consent required' using errcode = '42501';
  end if;
  return new;
end
$$;
create trigger message_guard before insert or update on public.messages
  for each row execute function calma_private.message_consent();

create function calma_private.knowledge_guard()
returns trigger language plpgsql security invoker set search_path = pg_catalog as $$
begin
  if not calma_private.professional(new.author_id) then
    raise exception 'Professional author required' using errcode = '42501';
  end if;
  if tg_table_name = 'education_content_versions' then
    if tg_op = 'UPDATE' and old.status in ('released','retired') and
      (old.status = 'retired' or new.status <> 'retired' or
       (to_jsonb(new) - 'status') <> (to_jsonb(old) - 'status')) then
      raise exception 'Create a new content version' using errcode = '23514';
    end if;
    if new.status in ('approved','released') and
      (not calma_private.has_permission(new.reviewed_by,'clinical.validate')
       or new.reviewed_by = new.author_id) then
      raise exception 'Independent review required' using errcode = '42501';
    end if;
  end if;
  return new;
end
$$;
create trigger content_guard before insert or update on public.education_content_versions
  for each row execute function calma_private.knowledge_guard();
create trigger rule_guard before insert or update on public.rule_versions
  for each row execute function calma_private.knowledge_guard();

revoke all on all functions in schema calma_private from public, anon, authenticated, service_role;
