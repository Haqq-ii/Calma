-- PostgreSQL/Supabase starter schema; development only. Auth schema expected.
-- All tables RLS-enabled with default-deny for authenticated/anonymous clients.
-- Backend service authorization must be implemented & tested before use.
begin;
create extension if not exists pgcrypto;
create table profiles(
 id uuid primary key references auth.users(id), role text not null check(role in ('student','psychologist','admin')),
 display_name text not null, created_at timestamptz not null default now()
);
create table consents(
 id uuid primary key default gen_random_uuid(), subject_id uuid not null references profiles(id), grantee_id uuid references profiles(id),
 scope text not null, policy_version text not null, granted_at timestamptz not null default now(), revoked_at timestamptz,
 check(revoked_at is null or revoked_at>=granted_at)
);
create table care_cases(
 id uuid primary key default gen_random_uuid(), student_id uuid not null references profiles(id),
 status text not null default 'requested' check(status in ('requested','accepted','assessed','follow_up','closed')),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);
create table case_members(
 case_id uuid references care_cases(id), psychologist_id uuid references profiles(id), assigned_at timestamptz not null default now(),
 revoked_at timestamptz, primary key(case_id,psychologist_id)
);
create table instrument_versions(
 id uuid primary key default gen_random_uuid(), instrument_code text not null check(instrument_code in ('SRQ-20','PHQ-9','GAD-7','PSS-10','ISI')),
 version text not null, locale text not null, source text not null, spec jsonb not null,
 license_confirmed boolean not null default false, validated_by uuid references profiles(id), validated_at timestamptz,
 status text not null default 'draft' check(status in ('draft','validated','active','retired')),
 unique(instrument_code,version,locale),
 check(status not in ('validated','active') or (license_confirmed and validated_by is not null and validated_at is not null))
);
create table assessment_facts(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references care_cases(id), author_id uuid not null references profiles(id),
 domain text not null check(domain in ('depression_need','anxiety_need','insomnia_need','perceived_stress_need')),
 state text not null check(state in ('present','absent','unknown')), evidence_note text,
 created_at timestamptz not null default now()
);
create table rule_versions(
 id uuid primary key default gen_random_uuid(), rule_code text not null, version int not null check(version>0),
 priority int not null, conditions jsonb not null, consequent jsonb not null, source text not null,
 author_id uuid references profiles(id), approved_by uuid references profiles(id), reviewed_at timestamptz,
 status text not null default 'draft' check(status in ('draft','tested','pending_review','approved','active','retired','rejected')),
 unique(rule_code,version),
 check(status not in ('approved','active') or (approved_by is not null and reviewed_at is not null))
);
create table rule_tests(
 id uuid primary key default gen_random_uuid(), rule_version_id uuid not null references rule_versions(id),
 input_data jsonb not null, expected jsonb not null, observed jsonb, passed boolean, tested_at timestamptz
);
create table inference_runs(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references care_cases(id),
 initiated_by uuid not null references profiles(id), input_snapshot jsonb not null, version_set jsonb not null,
 created_at timestamptz not null default now()
);
create table rule_firings(
 id uuid primary key default gen_random_uuid(), run_id uuid not null references inference_runs(id),
 rule_version_id uuid not null references rule_versions(id), facts_used jsonb not null, output jsonb not null,
 sequence_no int not null check(sequence_no>=0), unique(run_id,sequence_no)
);
create table recommendations(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references care_cases(id), run_id uuid not null references inference_runs(id),
 instrument_code text not null check(instrument_code in ('PHQ-9','GAD-7','PSS-10','ISI')),
 reason text not null, state text not null default 'suggested' check(state in ('suggested','approved','rejected','assigned')),
 decided_by uuid references profiles(id), decided_at timestamptz, decision_reason text, idempotency_key text,
 unique(run_id,instrument_code), unique(case_id,idempotency_key),
 check(state='suggested' or (decided_by is not null and decided_at is not null and decision_reason is not null))
);
create table assignments(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references care_cases(id), student_id uuid not null references profiles(id),
 instrument_version_id uuid not null references instrument_versions(id), assigned_by uuid not null references profiles(id),
 recommendation_id uuid unique references recommendations(id),
 status text not null default 'assigned' check(status in ('assigned','in_progress','submitted','cancelled')),
 created_at timestamptz not null default now()
);
create table assessments(
 id uuid primary key default gen_random_uuid(), student_id uuid not null references profiles(id),
 instrument_version_id uuid not null references instrument_versions(id), assignment_id uuid unique references assignments(id),
 status text not null default 'in_progress' check(status in ('in_progress','submitted','cancelled')),
 submit_key text, created_at timestamptz not null default now(), submitted_at timestamptz,
 unique(student_id,submit_key), check(status <> 'submitted' or submitted_at is not null)
);
create table answers(
 assessment_id uuid references assessments(id), item_index int check(item_index between 1 and 20),
 response int not null check(response between 0 and 4), updated_at timestamptz not null default now(),
 primary key(assessment_id,item_index)
);
create table results(
 id uuid primary key default gen_random_uuid(), assessment_id uuid unique not null references assessments(id),
 instrument_version_id uuid not null references instrument_versions(id), score int not null check(score between 0 and 40),
 scale_max int not null check(scale_max between 1 and 40), interpretation text not null, safety_signal boolean not null default false,
 scored_at timestamptz not null default now(), check(score<=scale_max)
);
create table daily_checkins(
 id uuid primary key default gen_random_uuid(), student_id uuid not null references profiles(id), local_date date not null,
 mood int not null check(mood between 1 and 5), sleep_minutes int check(sleep_minutes between 0 and 1440),
 energy int check(energy between 1 and 5), stress int check(stress between 1 and 5),
 triggers jsonb not null default '[]', activities jsonb not null default '[]',
 created_at timestamptz not null default now(), unique(student_id,local_date)
);
create table diary_entries(
 id uuid primary key default gen_random_uuid(), student_id uuid not null references profiles(id),
 entry_date date not null, body text not null check(char_length(body)<=10000),
 created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);
create table safety_events(
 id uuid primary key default gen_random_uuid(), subject_id uuid not null references profiles(id), source_kind text not null,
 source_id uuid, created_at timestamptz not null default now(), review_state text not null default 'pending'
 check(review_state in ('pending','acknowledged','closed')), reviewed_by uuid references profiles(id), reviewed_at timestamptz
);
create table diagnoses(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references care_cases(id), author_id uuid not null references profiles(id),
 label text not null, code text, code_system_version text, status text not null check(status in ('provisional','confirmed','not_established')),
 basis text not null, primary_diagnosis boolean, created_at timestamptz not null default now()
);
create table education_content_versions(
 id uuid primary key default gen_random_uuid(), content_code text not null, version int not null check(version>0),
 title text not null, kind text not null check(kind in ('article','video','music','reading','exercise')),
 url text, source text not null, rights_confirmed boolean not null default false,
 status text not null default 'draft' check(status in ('draft','approved','released','retired')),
 author_id uuid references profiles(id), reviewed_by uuid references profiles(id),
 unique(content_code,version), check(status not in ('approved','released') or (rights_confirmed and reviewed_by is not null))
);
create table care_plans(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references care_cases(id), author_id uuid not null references profiles(id),
 version int not null check(version>0), title text not null, status text not null default 'draft' check(status in ('draft','released','revised','closed')),
 created_at timestamptz not null default now(), released_at timestamptz, unique(case_id,version),
 check(status <> 'released' or released_at is not null)
);
create table care_plan_items(
 id uuid primary key default gen_random_uuid(), plan_id uuid not null references care_plans(id),
 kind text not null check(kind in ('education','follow_up','referral','professional_plan')), note text not null,
 content_version_id uuid references education_content_versions(id)
);
create table conversations(
 id uuid primary key default gen_random_uuid(), student_id uuid not null references profiles(id), created_at timestamptz not null default now()
);
create table messages(
 id uuid primary key default gen_random_uuid(), conversation_id uuid not null references conversations(id),
 author_kind text not null check(author_kind in ('student','lumi')), body text not null, context_scopes jsonb not null default '[]',
 model_version text, created_at timestamptz not null default now()
);
create table community_aliases(
 id uuid primary key default gen_random_uuid(), owner_id uuid unique not null references profiles(id), alias text unique not null
);
create table community_posts(
 id uuid primary key default gen_random_uuid(), alias_id uuid not null references community_aliases(id),
 topic text not null, body text not null, moderation_status text not null default 'pending'
 check(moderation_status in ('pending','visible','hidden')), created_at timestamptz not null default now()
);
create table community_comments(
 id uuid primary key default gen_random_uuid(), post_id uuid not null references community_posts(id), alias_id uuid not null references community_aliases(id),
 body text not null, moderation_status text not null default 'pending' check(moderation_status in ('pending','visible','hidden')),
 created_at timestamptz not null default now()
);
create table community_reports(
 id uuid primary key default gen_random_uuid(), reporter_id uuid not null references profiles(id), target_type text not null check(target_type in ('post','comment')),
 target_id uuid not null, reason text not null, status text not null default 'pending' check(status in ('pending','reviewed','resolved')),
 reviewed_by uuid references profiles(id), created_at timestamptz not null default now()
);
create table community_blocks(
 owner_id uuid references profiles(id), blocked_alias_id uuid references community_aliases(id), created_at timestamptz not null default now(),
 primary key(owner_id,blocked_alias_id)
);
create table appointments(
 id uuid primary key default gen_random_uuid(), case_id uuid not null references care_cases(id),
 psychologist_id uuid not null references profiles(id), starts_at timestamptz not null, ends_at timestamptz not null,
 status text not null default 'scheduled' check(status in ('scheduled','completed','cancelled')), check(ends_at>starts_at)
);
create table notifications(
 id uuid primary key default gen_random_uuid(), recipient_id uuid not null references profiles(id), kind text not null,
 generic_text text not null, read_at timestamptz, created_at timestamptz not null default now()
);
create table access_audit(
 id uuid primary key default gen_random_uuid(), actor_id uuid references profiles(id), action text not null, resource_type text not null,
 resource_id uuid, decision text not null check(decision in ('allowed','denied')), request_id text not null,
 created_at timestamptz not null default now()
);
create index case_student_idx on care_cases(student_id);
create index case_member_psych_idx on case_members(psychologist_id) where revoked_at is null;
create index consent_subject_idx on consents(subject_id,scope) where revoked_at is null;
create index assignments_student_idx on assignments(student_id,status);
create index results_assessment_idx on results(assessment_id);
create index audit_actor_idx on access_audit(actor_id,created_at);
-- Defense-in-depth: no client policies; explicit service/backend mediation required.
do $$
declare t text;
begin
 foreach t in array array['profiles','consents','care_cases','case_members','instrument_versions','assessment_facts','rule_versions','rule_tests','inference_runs','rule_firings','recommendations','assignments','assessments','answers','results','daily_checkins','diary_entries','safety_events','diagnoses','education_content_versions','care_plans','care_plan_items','conversations','messages','community_aliases','community_posts','community_comments','community_reports','community_blocks','appointments','notifications','access_audit']
 loop
  execute format('alter table public.%I enable row level security',t);
  execute format('revoke all on table public.%I from anon, authenticated',t);
 end loop;
end $$;
-- Result immutability at DB layer after insert. Controlled corrections require an audited new result design.
create function reject_result_mutation() returns trigger language plpgsql as $$
begin raise exception 'Calma result immutable; use audited versioned correction workflow'; end $$;
create trigger immutable_result before update or delete on results for each row execute function reject_result_mutation();
-- IMPORTANT: apply domain-specific transaction checks (version status, assigned role/case, matching student, exact response range/count,
-- safety before total, consent & active assignment, immutable active knowledge versions, audit) in backend and integration tests.
commit;
