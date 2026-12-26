-- Apply ONLY to isolated synthetic development instance after schema.sql.
-- No auth users, patient records, or active clinical tools are created.
begin;
insert into instrument_versions(instrument_code,version,locale,source,spec,status)
values
 ('SRQ-20','demo-reference','und','PRD v1.6 / KMK ILP','{"items":20,"max":20,"locked":true}','draft'),
 ('PHQ-9','demo-reference','und','Kroenke 2001','{"items":9,"max":27,"locked":true}','draft'),
 ('GAD-7','demo-reference','und','Spitzer 2006','{"items":7,"max":21,"locked":true}','draft'),
 ('PSS-10','demo-reference','und','CMU / PRD','{"items":10,"max":40,"locked":true}','draft'),
 ('ISI','demo-reference','und','Bastien 2001','{"items":7,"max":28,"locked":true}','draft')
on conflict(instrument_code,version,locale) do nothing;
-- Provision demo Auth users via approved local admin API separately, map UUID into profiles.
-- Import tests/demo_seed.json to mock repository or dev-only fixture loader after authorization.
commit;
