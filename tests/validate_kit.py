"""Checks the handoff fixtures & contracts, NOT an application or clinical validation."""
from pathlib import Path
import json, hashlib, zipfile, sys
import yaml
root=Path(__file__).resolve().parents[1]
read=lambda p:json.loads((root/p).read_text())
registry={x["code"]:x for x in read("clinical/instruments.json")["instruments"]}
cases=read("tests/golden_cases.json")
def mechanical(code, vals):
    ins=registry[code]; safe=ins["safety"]
    flag=bool(safe and len(vals)>=safe["item"] and isinstance(vals[safe["item"]-1],int) and vals[safe["item"]-1]>=safe["positive_min"])
    if len(vals)!=ins["items"] or any(x is None for x in vals):return {"status":"incomplete","score":None,"safety":flag}
    if any(type(v)!=int or not ins["response_min"]<=v<=ins["response_max"] for v in vals):return {"status":"invalid","score":None,"safety":flag}
    total=sum(ins["response_max"]-v if i+1 in ins["reverse"] else v for i,v in enumerate(vals))
    return {"status":"complete","score":total,"label":next(b["label"] for b in ins["bands"] if b["min"]<=total<=b["max"]),"safety":flag}
for tc in cases["scoring"]:
    got=mechanical(tc["instrument"],tc["answers"])
    assert all(got.get(k)==v for k,v in tc["expected"].items()), (tc["id"],got,tc["expected"])
rules=read("clinical/rules.json")["rules"]
def simulate(facts):
    ret=[]
    for rule in sorted(rules,key=lambda x:(-x["priority"],x["id"])):
        def cond(k,v):
            x=facts.get(k)
            return isinstance(x,(int,float)) and x>=v["gte"] if isinstance(v,dict) else x==v
        if all(cond(k,v) for k,v in rule["when"].items()):
            ret += list(rule["then"].values())
            if rule.get("stop_routine"): break
    return ret
for tc in cases["rules"]:
    expected=tc["expected"]
    got=simulate(tc["facts"])
    if expected[0].startswith("no_"): assert not got,(tc,got)
    else: assert expected==got,(tc,got)
spec=yaml.safe_load((root/"api/openapi.yaml").read_text())
assert spec["openapi"]=="3.1.0"
ids=[]
def walk(x):
    if isinstance(x,dict):
        if "$ref" in x:
            key=x["$ref"].split("/")[-1]; assert key in spec["components"]["schemas"],key
        for v in x.values():walk(v)
    if isinstance(x,list):
        for v in x:walk(v)
walk(spec)
for path,methods in spec["paths"].items():
    for method,op in methods.items():
        ids.append(op["operationId"])
        assert "x-role" in op and "200" in op["responses"]
        if "{id}" in path:assert any(p["name"]=="id" for p in op["parameters"])
assert len(ids)==len(set(ids))
for path in root.glob("**/*.json"):json.loads(path.read_text())
for path in root.glob("sources/*.docx"):
    with zipfile.ZipFile(path) as z:assert z.testzip() is None
manifest=read("assets/ASSET_MANIFEST.json") if (root/"assets/ASSET_MANIFEST.json").exists() else {"assets":[]}
for a in manifest["assets"]:
    for key in ["file","svg"]:
        if a.get(key):assert (root/"assets"/a[key]).is_file(),a[key]
assert all(x["status"]=="LOCKED_FOR_CLINICAL" and x["official_items"] is None for x in registry.values())
def check_navigation(kit, screens):
    entries = kit["routes"]
    by_path = {e["route"]: e for e in entries}
    assert len(by_path) == len(entries), "Duplicate route"
    assert [e["route"] for e in entries if e["start"]] == [kit["start"]] == ["splash"]
    assert {e["role"] for e in entries} == {"student", "shared", "psychologist", "admin"}
    assert by_path["safety"]["role"] == "shared" and by_path["safety"]["status"] == "implemented"
    assert by_path["reset-password"]["status"] == "demo_only"
    assert by_path["admin/reports"]["status"] == "guarded"
    assert not set(kit["state_only"]).intersection(by_path)
    for path, entry in by_path.items():
        if "{" in path:
            assert entry["status"] == ("shell_create_only" if "?entryId=" in path else "guarded"), path

    aliases = {a["alias"]: a["target"] for a in kit["aliases"]}
    assert len(aliases) == len(kit["aliases"]) and not set(aliases).intersection(by_path)
    for alias in kit["aliases"]:
        target = by_path[alias["target"]]
        assert alias["kind"] == "design_only" and alias["role"] == target["role"]
        assert "{" not in alias["target"] and alias["alias"] not in kit["state_only"]
    assert aliases["student/explore"] == "student/education"

    pages = {p["aud"]: p for p in screens}
    assert len(pages) == len(screens) == len({p["id"] for p in screens})
    assert {"Mahasiswa Android", "Psikolog Android", "Administrator Android"} <= pages.keys()
    frames = {}
    for page in screens:
        assert page["groups"]
        for group in page["groups"]:
            assert group["frames"]
            for frame in group["frames"]:
                assert frame["id"] not in frames
                assert frame["width"] > 0 and frame["height"] > 0
                frames[frame["id"]] = (page["aud"], frame["name"])

    tabs = kit["student_tabs"]
    assert [t["label"] for t in tabs] == ["Home", "Mind", "Explore", "Space"]
    assert [t["route"] for t in tabs] == ["student/home", "student/mind", aliases["student/explore"], "student/space"]
    for tab in tabs:
        entry = by_path[tab["route"]]
        assert entry["role"] == "student" and entry["status"] in {"shell", "implemented"}
        audience, label = frames[tab["figma"]]
        assert audience == "Mahasiswa Android" and tab["label"] in label
    assert frames["366:25233"][0] == "Administrator Android"
    assert frames["369:3256"][0] == "Psikolog Android"
    assert frames["350:29965"][0] == "Mahasiswa Android"
    return len(entries), len(frames)


route_count, frame_count = check_navigation(read("docs/ANDROID_ROUTES.json"), read("assets/screen-index.json"))
assert read("clinical/rules.json")["status"] == "DRAFT_NOT_VALIDATED"
assert set(read("api/calma-dev.json")["enabled_operations"]) == {
    "get_me", "get_cases", "post_consents", "post_consents_id_revoke"
}
assert all(v is None for v in read("api/calma-dev.json")["policy_versions"].values())
assert len(ids)==45
assert all(spec["paths"][p][m]["x-role"]=="admin" and spec["paths"][p][m]["x-permission"]=="moderation.review" for p,m in [("/admin/moderation/reports","get"),("/admin/moderation/reports/{id}/decision","post")])
assert spec["paths"]["/knowledge/rules/{id}/review"]["post"]["x-permission"]=="clinical.validate"
assert "'student','psychologist','admin'" in (root/"database/schema.sql").read_text()
assert (root/"sources/Calma_PRD_PSI_v1.8.docx").exists() and not (root/"sources/Calma_PRD_PSI_v1.7.docx").exists()
assert "v1.8" in (root/"AGENTS.md").read_text()
print(f"PASS: {route_count} unique Android routes, roles, context guards, four tabs, Explore alias, {frame_count} unique application frames, locked clinical registry.")
print(f"PASS: {len(cases['scoring'])} mechanical score fixtures, {len(cases['rules'])} logical rule fixtures, {len(ids)} OpenAPI operations, JSON parse & internal references, source DOCX ZIP integrity. Not an application test.")
print("SQL not executed; clinical validation pending; Figma links require user access.")
