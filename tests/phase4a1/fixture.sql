-- Synthetic users in an ephemeral PGlite cluster only. No passwords or tokens.
insert into auth.users(id)
select ('00000000-0000-0000-0000-' || lpad(i::text,12,'0'))::uuid from generate_series(1,6) i;
insert into public.profiles(id,role,display_name)
select id, case right(id::text,1)
  when '1' then 'student' when '2' then 'student'
  when '3' then 'psychologist' when '4' then 'psychologist'
  else 'admin' end, 'DEMO ' || right(id::text,1) from auth.users;

-- Provisioned by the fixture owner. There is no user-facing grant path.
insert into public.role_permission_grants(subject_id,permission,granted_by)
select '00000000-0000-0000-0000-000000000005',permission,'00000000-0000-0000-0000-000000000006'
from unnest(array['admin.accounts','admin.credentials','admin.settings','admin.audit']) permission;

insert into public.professional_verifications(id,profile_id)
select gen_random_uuid(),id from public.profiles where role='psychologist';
insert into public.operational_decisions(actor_id,target_type,target_reference,action,reason,request_id)
select '00000000-0000-0000-0000-000000000005','verification',id::text,'approved','DEMO',id::text
from public.professional_verifications;
update public.professional_verifications v set status = 'approved', reviewed_at = now(),
  decision_reason = d.reason, reviewed_by = d.actor_id, decision_id = d.id
from public.operational_decisions d where d.target_reference = v.id::text;

-- Consultation without a prior SRQ or a result.
insert into public.care_cases(id,student_id,reason)
values ('00000000-0000-0000-0000-000000000011','00000000-0000-0000-0000-000000000001','DEMO'),
       ('00000000-0000-0000-0000-000000000012','00000000-0000-0000-0000-000000000002','DEMO');
insert into public.case_members(case_id,psychologist_id)
select id,'00000000-0000-0000-0000-000000000003' from public.care_cases;
insert into public.diary_entries(student_id,entry_date,body)
values ('00000000-0000-0000-0000-000000000001',current_date,'DEMO');
insert into public.conversations(student_id) values ('00000000-0000-0000-0000-000000000001');
