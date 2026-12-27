-- Calma Kit v1.2 baseline + operational delta. Empty target only.
-- PostgreSQL 15+, Supabase auth.users and platform roles must already exist.
-- Apply each file atomically. No users, grants, clinical content or demo seed.
create schema calma_private;
revoke all on schema calma_private from public, anon, authenticated, service_role;

create table public.profiles(
 id uuid primary key references auth.users(id), role text not null default 'student' check(role in ('student','psychologist','admin')),
 display_name text not null check(btrim(display_name) <> ''),
 status_decision_id uuid unique,
 account_status text not null default 'active' check(account_status in ('active','suspended')),
 avatar_object_key text unique check (avatar_object_key is null or (role = 'student' and btrim(avatar_object_key) <> '' and avatar_object_key !~ '://')),
 avatar_updated_at timestamptz, created_at timestamptz not null default now()
);

create table public.consents(
 id uuid primary key default gen_random_uuid(), subject_id uuid not null references public.profiles(id), grantee_id uuid references public.profiles(id),
 case_id uuid,
 scope text not null check(btrim(scope) <> ''),
 policy_version text not null check(btrim(policy_version) <> ''), granted_at timestamptz not null default now(), revoked_at timestamptz,
 check(revoked_at is null or revoked_at>=granted_at)
);

create table public.care_cases(
 id uuid primary key default gen_random_uuid(), student_id uuid not null references public.profiles(id),
 reason text not null check(btrim(reason) <> ''), share_result_id uuid,
 unique(id,student_id),
 status text not null default 'requested' check(status in ('requested','accepted','assessed','follow_up','closed')),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);

create table public.case_members(
 case_id uuid references public.care_cases(id), psychologist_id uuid references public.profiles(id), assigned_at timestamptz not null default now(),
 revoked_at timestamptz check(revoked_at >= assigned_at), primary key(case_id,psychologist_id)
);

create table public.instrument_versions(
 id uuid primary key default gen_random_uuid(), instrument_code text not null check(instrument_code in ('SRQ-20','PHQ-9','GAD-7','PSS-10','ISI')),
 version text not null, locale text not null, source text not null, spec jsonb not null,
 license_confirmed boolean not null default false, validated_by uuid references public.profiles(id), validated_at timestamptz,
 status text not null default 'draft' check(status in ('draft','validated','active','retired')),
 unique(instrument_code,version,locale),
 constraint phase4a1_instrument_lock check(status in ('draft','retired')),
 check(status not in ('validated','active') or (license_confirmed and validated_by is not null and validated_at is not null))
);

create table public.assessment_facts(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references public.care_cases(id), author_id uuid not null references public.profiles(id),
 domain text not null check(domain in ('depression_need','anxiety_need','insomnia_need','perceived_stress_need')),
 state text not null check(state in ('present','absent','unknown')), evidence_note text,
 created_at timestamptz not null default now()
);

create table public.rule_versions(
 id uuid primary key default gen_random_uuid(), rule_code text not null, name text not null, review_reason text, version int not null check(version>0),
 priority int not null, conditions jsonb not null, consequent jsonb not null, source text not null,
 author_id uuid references public.profiles(id), approved_by uuid references public.profiles(id), reviewed_at timestamptz,
 status text not null default 'draft' check(status in ('draft','tested','pending_review','approved','active','retired','rejected')),
 unique(rule_code,version),
 constraint phase4a1_rule_lock check(status not in ('approved','active')),
 check(approved_by is null or approved_by <> author_id),
 check(status not in ('approved','active') or (approved_by is not null and reviewed_at is not null))
);

create table public.rule_tests(
 id uuid primary key default gen_random_uuid(), rule_version_id uuid not null references public.rule_versions(id),
 input_data jsonb not null, expected jsonb not null, observed jsonb, passed boolean, tested_at timestamptz
);

create table public.inference_runs(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references public.care_cases(id),
 initiated_by uuid not null references public.profiles(id), input_snapshot jsonb not null, version_set jsonb not null, unique(id,case_id),
 created_at timestamptz not null default now()
);

create table public.rule_firings(
 id uuid primary key default gen_random_uuid(), run_id uuid not null references public.inference_runs(id),
 rule_version_id uuid not null references public.rule_versions(id), facts_used jsonb not null, output jsonb not null,
 sequence_no int not null check(sequence_no>=0), unique(run_id,sequence_no)
);

create table public.recommendations(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references public.care_cases(id), run_id uuid not null references public.inference_runs(id),
 instrument_code text not null check(instrument_code in ('PHQ-9','GAD-7','PSS-10','ISI')),
 reason text not null, state text not null default 'suggested' check(state in ('suggested','approved','rejected','assigned')),
 decided_by uuid references public.profiles(id), decided_at timestamptz, decision_reason text, idempotency_key text,
 foreign key(run_id,case_id) references public.inference_runs(id,case_id),
 unique(run_id,instrument_code), unique(case_id,idempotency_key),
 check(state='suggested' or (decided_by is not null and decided_at is not null and nullif(btrim(decision_reason), '') is not null and nullif(btrim(idempotency_key), '') is not null))
);

create table public.assignments(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references public.care_cases(id), student_id uuid not null references public.profiles(id),
 instrument_version_id uuid not null references public.instrument_versions(id), assigned_by uuid not null references public.profiles(id),
 recommendation_id uuid not null unique references public.recommendations(id),
 foreign key(case_id,student_id) references public.care_cases(id,student_id),
 foreign key(case_id,assigned_by) references public.case_members(case_id,psychologist_id),
 unique(id,student_id,instrument_version_id),
 status text not null default 'assigned' check(status in ('assigned','in_progress','submitted','cancelled')),
 created_at timestamptz not null default now()
);

create table public.assessments(
 id uuid primary key default gen_random_uuid(), student_id uuid not null references public.profiles(id),
 instrument_version_id uuid not null references public.instrument_versions(id), assignment_id uuid unique references public.assignments(id),
 status text not null default 'in_progress' check(status in ('in_progress','submitted','cancelled')),
 submit_key text, created_at timestamptz not null default now(), submitted_at timestamptz,
 unique(student_id,submit_key), unique(id,instrument_version_id), unique(id,student_id),
 foreign key(assignment_id,student_id,instrument_version_id) references public.assignments(id,student_id,instrument_version_id),
 check((status='submitted' and submitted_at is not null and submitted_at>=created_at and nullif(btrim(submit_key),'') is not null)
       or (status<>'submitted' and submitted_at is null and submit_key is null))
);

create table public.answers(
 assessment_id uuid references public.assessments(id), item_index int check(item_index between 1 and 20),
 response int not null check(response between 0 and 4), updated_at timestamptz not null default now(),
 primary key(assessment_id,item_index)
);

create table public.results(
 id uuid primary key default gen_random_uuid(), assessment_id uuid unique not null references public.assessments(id),
 instrument_version_id uuid not null references public.instrument_versions(id), score int not null check(score between 0 and 40),
 scale_max int not null check(scale_max between 1 and 40), interpretation text not null, safety_signal boolean not null default false,
 student_id uuid not null references public.profiles(id), unique(id,student_id),
 foreign key(assessment_id,student_id) references public.assessments(id,student_id),
 foreign key(assessment_id,instrument_version_id) references public.assessments(id,instrument_version_id),
 recall_period text not null check(btrim(recall_period) <> ''),
 disclaimer text not null check(btrim(disclaimer) <> ''),
 scored_at timestamptz not null default now(), check(score<=scale_max)
);

create table public.daily_checkins(
 id uuid primary key default gen_random_uuid(), student_id uuid not null references public.profiles(id), local_date date not null,
 mood int not null check(mood between 1 and 5), sleep_minutes int check(sleep_minutes between 0 and 1440),
 energy int check(energy between 1 and 5), stress int check(stress between 1 and 5),
 triggers jsonb not null default '[]', activities jsonb not null default '[]',
 check(jsonb_typeof(triggers)='array' and jsonb_typeof(activities)='array'),
 updated_at timestamptz not null default now(),
 created_at timestamptz not null default now(), unique(student_id,local_date)
);

create table public.diary_entries(
 id uuid primary key default gen_random_uuid(), student_id uuid not null references public.profiles(id),
 entry_date date not null, body text not null check(char_length(body)<=10000),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);

create table public.safety_events(
 id uuid primary key default gen_random_uuid(), subject_id uuid not null references public.profiles(id), source_kind text not null,
 source_id uuid, created_at timestamptz not null default now(), review_state text not null default 'pending'
 check(review_state in ('pending','acknowledged','closed')), reviewed_by uuid references public.profiles(id), reviewed_at timestamptz
);

create table public.diagnoses(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references public.care_cases(id), author_id uuid not null references public.profiles(id),
 label text not null, code text, code_system_version text, status text not null check(status in ('provisional','confirmed','not_established')),
 basis text not null check(btrim(basis) <> ''), primary_diagnosis boolean, created_at timestamptz not null default now()
);

create table public.education_content_versions(
 id uuid primary key default gen_random_uuid(), content_code text not null, version int not null check(version>0),
 title text not null, kind text not null check(kind in ('article','video','music','reading','exercise')),
 url text, source text not null, rights_confirmed boolean not null default false,
 status text not null default 'draft' check(status in ('draft','approved','released','retired')),
 author_id uuid references public.profiles(id), reviewed_by uuid references public.profiles(id),
 unique(content_code,version), check(status not in ('approved','released') or (rights_confirmed and reviewed_by is not null))
);

create table public.care_plans(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references public.care_cases(id), author_id uuid not null references public.profiles(id),
 version int not null check(version>0), title text not null, status text not null default 'draft' check(status in ('draft','released','revised','closed')),
 created_at timestamptz not null default now(), released_at timestamptz, unique(case_id,version),
 check(status <> 'released' or released_at is not null)
);

create table public.care_plan_items(
 id uuid primary key default gen_random_uuid(), plan_id uuid not null references public.care_plans(id),
 kind text not null check(kind in ('education','follow_up','referral','professional_plan')), note text not null,
 content_version_id uuid references public.education_content_versions(id)
);

create table public.conversations(
 id uuid primary key default gen_random_uuid(), student_id uuid not null references public.profiles(id), created_at timestamptz not null default now()
);

create table public.messages(
 id uuid primary key default gen_random_uuid(), conversation_id uuid not null references public.conversations(id),
 author_kind text not null check(author_kind in ('student','lumi')), body text not null, context_scopes jsonb not null default '[]',
 check(jsonb_typeof(context_scopes)='array'),
 model_version text, created_at timestamptz not null default now()
);

create table public.community_aliases(
 id uuid primary key default gen_random_uuid(), owner_id uuid unique not null references public.profiles(id), alias text unique not null
);

create table public.community_posts(
 id uuid primary key default gen_random_uuid(), alias_id uuid not null references public.community_aliases(id),
 topic text not null, body text not null, moderation_status text not null default 'pending'
 check(moderation_status in ('pending','visible','hidden')), created_at timestamptz not null default now()
);

create table public.community_comments(
 id uuid primary key default gen_random_uuid(), post_id uuid not null references public.community_posts(id), alias_id uuid not null references public.community_aliases(id),
 body text not null, moderation_status text not null default 'pending' check(moderation_status in ('pending','visible','hidden')),
 created_at timestamptz not null default now()
);

create table public.community_reports(
 id uuid primary key default gen_random_uuid(), reporter_id uuid not null references public.profiles(id), target_type text not null check(target_type in ('post','comment')),
 target_id uuid not null,
 post_ref uuid generated always as (case when target_type='post' then target_id end) stored references public.community_posts(id),
 comment_ref uuid generated always as (case when target_type='comment' then target_id end) stored references public.community_comments(id),
 reason text not null check(btrim(reason) <> ''), status text not null default 'pending' check(status in ('pending','reviewed','resolved')),
 decision_id uuid unique, reviewed_by uuid references public.profiles(id), created_at timestamptz not null default now()
);

create table public.community_blocks(
 owner_id uuid references public.profiles(id), blocked_alias_id uuid references public.community_aliases(id), created_at timestamptz not null default now(),
 primary key(owner_id,blocked_alias_id)
);

create table public.appointments(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references public.care_cases(id),
 psychologist_id uuid not null references public.profiles(id), starts_at timestamptz not null, ends_at timestamptz not null,
 foreign key(case_id,psychologist_id) references public.case_members(case_id,psychologist_id),
 status text not null default 'scheduled' check(status in ('scheduled','completed','cancelled')), check(ends_at>starts_at)
);

create table public.notifications(
 id uuid primary key default gen_random_uuid(), recipient_id uuid not null references public.profiles(id), kind text not null,
 generic_text text not null, read_at timestamptz, created_at timestamptz not null default now()
);

create table public.access_audit(
 id uuid primary key default gen_random_uuid(), actor_id uuid references public.profiles(id), action text not null, resource_type text not null,
 resource_id uuid, decision text not null check(decision in ('allowed','denied')), request_id text not null,
 created_at timestamptz not null default now()
);

create table public.role_permission_grants(
 id uuid primary key default gen_random_uuid(),
 subject_id uuid not null references public.profiles(id),
 permission text not null check(permission in ('admin.accounts','admin.credentials','admin.audit','admin.settings','moderation.review','clinical.validate')),
 granted_by uuid not null references public.profiles(id), check(subject_id<>granted_by), granted_at timestamptz not null default now(), revoked_at timestamptz,
 check(revoked_at is null or revoked_at >= granted_at)
);
create unique index active_role_permission on public.role_permission_grants(subject_id,permission) where revoked_at is null;

create table public.professional_verifications(
 id uuid primary key default gen_random_uuid(), profile_id uuid not null references public.profiles(id),
 created_at timestamptz not null default clock_timestamp(), unique(profile_id,created_at), decision_id uuid unique, private_document_reference text, status text not null default 'pending' check(status in ('pending','approved','needs_correction','rejected')),
 decision_reason text, reviewed_by uuid references public.profiles(id), reviewed_at timestamptz,
 check((status='pending' and reviewed_by is null and reviewed_at is null) or (status<>'pending' and reviewed_by is not null and reviewed_at is not null and length(trim(coalesce(decision_reason,'')))>0))
);

create table public.operational_decisions(
 id uuid primary key default gen_random_uuid(), actor_id uuid not null references public.profiles(id),
 target_type text not null check(target_type in ('account','verification','community_report','service_setting')),
 target_reference text not null check(btrim(target_reference) <> ''),
 action text not null check(btrim(action) <> ''), reason text not null check(length(btrim(reason)) between 1 and 1000),
 transaction_id xid8 not null default pg_current_xact_id(),
 request_id text not null unique check(btrim(request_id) <> ''),
 created_at timestamptz not null default now()
);

create table public.service_settings(
 key text primary key check(key in ('availability','community_available')),
 decision_id uuid not null unique references public.operational_decisions(id),
 value jsonb not null, updated_by uuid not null references public.profiles(id), updated_at timestamptz not null default now()
);

create table public.safety_resources(
 id uuid primary key default gen_random_uuid(), label text not null, contact text not null,
 availability text not null, verified_at timestamptz not null, retired_at timestamptz,
 check(retired_at is null or retired_at >= verified_at)
);

alter table public.profiles add foreign key(status_decision_id) references public.operational_decisions(id);
alter table public.professional_verifications add foreign key(decision_id) references public.operational_decisions(id);
alter table public.community_reports add foreign key(decision_id) references public.operational_decisions(id);

alter table public.consents add foreign key(case_id,subject_id) references public.care_cases(id,student_id);
alter table public.consents add constraint consent_recipient check(
 (grantee_id is null and case_id is null) or (grantee_id is not null and case_id is not null)
);

-- A request can omit screening. If supplied, the result belongs to the same student.
alter table public.care_cases add foreign key(share_result_id,student_id) references public.results(id,student_id);

create index case_student_idx on public.care_cases(student_id);
create index case_member_psych_idx on public.case_members(psychologist_id) where revoked_at is null;
create index consent_subject_idx on public.consents(subject_id,scope) where revoked_at is null;
create index assignments_student_idx on public.assignments(student_id,status);
create index audit_actor_idx on public.access_audit(actor_id,created_at);
create unique index active_consent_person on public.consents(subject_id,case_id,grantee_id,scope,policy_version)
 where revoked_at is null and grantee_id is not null;
create unique index active_consent_service on public.consents(subject_id,scope,policy_version)
 where revoked_at is null and grantee_id is null;
create index verification_latest on public.professional_verifications(profile_id,created_at desc);
create index facts_case on public.assessment_facts(case_id,created_at);
create index inference_case on public.inference_runs(case_id,created_at);
create index rule_test_version on public.rule_tests(rule_version_id);
create index recommendation_case on public.recommendations(case_id,state);
create index assignment_case on public.assignments(case_id,assigned_by);
create index assessment_student on public.assessments(student_id,created_at);
create index diary_student on public.diary_entries(student_id,entry_date);
create index safety_pending on public.safety_events(subject_id) where review_state <> 'closed';
create index diagnosis_case on public.diagnoses(case_id);
create index plan_item_plan on public.care_plan_items(plan_id);
create index conversation_student on public.conversations(student_id,created_at);
create index message_history on public.messages(conversation_id,created_at);
create index posts_feed on public.community_posts(created_at) where moderation_status='visible';
create index comments_post on public.community_comments(post_id,created_at);
create index reports_queue on public.community_reports(status,created_at);
create index appointments_psych on public.appointments(psychologist_id,starts_at);
create index appointments_case on public.appointments(case_id,starts_at);
create index notifications_user on public.notifications(recipient_id,created_at);
create index audit_request on public.access_audit(request_id);

-- Explicit allowlist: never touch other applications or managed schemas.
do $$
declare
  relation_name text;
begin
  foreach relation_name in array array[
    'profiles',
    'consents',
    'care_cases',
    'case_members',
    'instrument_versions',
    'assessment_facts',
    'rule_versions',
    'rule_tests',
    'inference_runs',
    'rule_firings',
    'recommendations',
    'assignments',
    'assessments',
    'answers',
    'results',
    'daily_checkins',
    'diary_entries',
    'safety_events',
    'diagnoses',
    'education_content_versions',
    'care_plans',
    'care_plan_items',
    'conversations',
    'messages',
    'community_aliases',
    'community_posts',
    'community_comments',
    'community_reports',
    'community_blocks',
    'appointments',
    'notifications',
    'access_audit',
    'role_permission_grants',
    'professional_verifications',
    'operational_decisions',
    'service_settings',
    'safety_resources'
  ] loop
    execute format('alter table public.%I enable row level security', relation_name);
    execute format('revoke all on table public.%I from public, anon, authenticated, service_role', relation_name);
  end loop;
end
$$;
