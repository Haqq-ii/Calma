"""Validate the affected OpenAPI 3.1 payloads locally, without calling endpoints."""
from pathlib import Path
from uuid import UUID
import unittest

import yaml
from jsonschema import Draft202012Validator, FormatChecker


ROOT = Path(__file__).resolve().parents[2]
API = yaml.safe_load((ROOT / "api/openapi.yaml").read_text(encoding="utf-8"))
SCHEMAS = API["components"]["schemas"]
CASE = dict(case_id=str(UUID(int=1)), grantee_id=str(UUID(int=2)),
            membership_id=str(UUID(int=3)), policy_version="v1")


class Contract(unittest.TestCase):
    def check(self, name, payload, expected=True):
        schema = SCHEMAS[name]
        Draft202012Validator.check_schema(schema)
        validator = Draft202012Validator(schema, format_checker=FormatChecker())
        self.assertEqual(validator.is_valid(payload), expected, (name, payload))

    def test_operations(self):
        paths = API["paths"]
        self.assertEqual(sum(method in {"get", "post", "patch", "put", "delete"}
                             for item in paths.values() for method in item), 45)
        for endpoint, name in [("/consents", "ConsentInput"), ("/assessments", "AssessmentStart"),
                               ("/community/reports", "Report")]:
            body = paths[endpoint]["post"]["requestBody"]
            self.assertTrue(body["required"])
            self.assertEqual(body["content"]["application/json"]["schema"]["$ref"],
                             "#/components/schemas/" + name)
        self.assertNotIn("requestBody", paths["/consents/{id}/revoke"]["post"])
        result = paths["/cases"]["get"]["responses"]["200"]["content"]
        self.assertEqual(result["application/json"]["schema"]["$ref"], "#/components/schemas/CaseList")
        row = SCHEMAS["CaseList"]["allOf"][1]["properties"]["items"]["items"]
        recipient = row["properties"]["consent_recipients"]["items"]
        self.assertEqual(set(recipient["required"]), {"grantee_id", "membership_id"})

    def test_personal_grant(self):
        for scope in ("care", "care.results", "care.checkins"):
            grant = dict(CASE, scope=scope)
            self.check("ConsentInput", grant)
            for key in grant:
                self.check("ConsentInput", {k: v for k, v in grant.items() if k != key}, False)
        for extra in (dict(subject_id=CASE["case_id"]), dict(policy_version=" "),
                      dict(grantee_id="invalid"), dict(scope="care.diary")):
            self.check("ConsentInput", dict(CASE, scope="care") | extra, False)

    def test_explicit_result_share(self):
        share = dict(CASE, scope="care.results", result_id=str(UUID(int=4)))
        self.check("ConsentInput", share)
        for key in CASE:
            self.check("ConsentInput", {k: v for k, v in share.items() if k != key}, False)
        for scope in ("care", "care.checkins", "lumi.chat"):
            self.check("ConsentInput", dict(share, scope=scope), False)
        self.check("ConsentInput", dict(share, result_id="invalid"), False)
        self.check("ConsentInput", dict(share, parent_consent_id=CASE["case_id"]), False)
        self.check("CaseRequest", dict(reason="DEMO", share_result_id=share["result_id"]))
        self.check("CaseRequest", dict(reason="DEMO", share_result_id="invalid"), False)

    def test_lumi_grant(self):
        for scope in ("lumi.chat", "lumi.checkins", "lumi.diary"):
            grant = dict(scope=scope, policy_version="v1")
            self.check("ConsentInput", grant)
            for key in ("case_id", "membership_id", "grantee_id"):
                self.check("ConsentInput", grant | {key: CASE[key]}, False)

    def test_community_target(self):
        report = dict(target_id=CASE["case_id"], reason="DEMO")
        for kind in ("post", "comment"):
            self.check("Report", dict(report, target_type=kind))
        self.check("Report", report, False)
        self.check("Report", dict(report, target_type="profile"), False)
        self.check("Report", dict(report, target_type="post", reason="  "), False)

    def test_assessment_entry(self):
        for code in ("SRQ-20", "PHQ-9", "GAD-7", "PSS-10", "ISI", "CBI-S"):
            request = dict(instrument_code=code)
            self.check("AssessmentStart", request, code == "SRQ-20")
            self.check("AssessmentStart", dict(request, assignment_id=CASE["case_id"]),
                       code in ("PHQ-9", "GAD-7", "PSS-10", "ISI"))


if __name__ == "__main__":
    unittest.main(verbosity=2)
