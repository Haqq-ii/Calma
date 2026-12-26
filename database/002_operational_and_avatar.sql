-- Draft follow-on migration; run only after schema.sql in isolated development.
-- Backend authorizes, verifies credential documents, strips EXIF and stores private object bytes.
begin;
alter table profiles add column avatar_object_key text;
alter table profiles add column account_status text not null default 'active' check (account_status in ('active','suspended'));
create table role_permission_grants(
 id uuid primary key default gen_random_uuid(),
 subject_id uuid not null references profiles(id),
 permission text not null check(permission in ('admin.accounts','admin.credentials','admin.audit','admin.settings','moderation.review','clinical.validate')),
 granted_by uuid not null references profiles(id), granted_at timestamptz not null default now(), revoked_at timestamptz,
 check(revoked_at is null or revoked_at >= granted_at)
);
create unique index active_role_permission on role_permission_grants(subject_id,permission) where revoked_at is null;
create table professional_verifications(
 id uuid primary key default gen_random_uuid(), profile_id uuid not null references profiles(id),
 private_document_reference text, status text not null default 'pending' check(status in ('pending','approved','needs_correction','rejected')),
 decision_reason text, reviewed_by uuid references profiles(id), reviewed_at timestamptz,
 check(status='pending' or (reviewed_by is not null and reviewed_at is not null and length(trim(coalesce(decision_reason,'')))>0))
);
create table operational_decisions(
 id uuid primary key default gen_random_uuid(), actor_id uuid not null references profiles(id),
 target_type text not null check(target_type in ('account','verification','community_report','service_setting')),
 target_reference text not null, action text not null, reason text not null check(length(trim(reason))>0),
 created_at timestamptz not null default now()
);
create table service_settings(
 key text primary key check(key in ('availability','community_available')),
 value jsonb not null, updated_by uuid not null references profiles(id), updated_at timestamptz not null default now()
);
do $$ declare t text; begin
 foreach t in array array['role_permission_grants','professional_verifications','operational_decisions','service_settings']
 loop
  execute format('alter table public.%I enable row level security',t);
  execute format('revoke all on table public.%I from anon, authenticated',t);
 end loop;
end $$;
-- All mutations must require a scoped grant, reason, transaction and audit.
-- NO automatic validator privileges or ability to change clinical instrument/rule status.
commit;
