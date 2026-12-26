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
routes=read("docs/ANDROID_ROUTES.json")["routes"]
assert len(routes)==57 and len({r["route"] for r in routes})==57
assert sum(r["start"] for r in routes)==1 and next(r for r in routes if r["start"])["route"]=="splash"
assert sum(r["role"]=="admin" for r in routes)==10
assert len(ids)==45
assert all(spec["paths"][p][m]["x-role"]=="admin" and spec["paths"][p][m]["x-permission"]=="moderation.review" for p,m in [("/admin/moderation/reports","get"),("/admin/moderation/reports/{id}/decision","post")])
assert spec["paths"]["/knowledge/rules/{id}/review"]["post"]["x-permission"]=="clinical.validate"
assert "'student','psychologist','admin'" in (root/"database/schema.sql").read_text()
admin=next(p for p in read("assets/screen-index.json") if p["aud"]=="Administrator Android")
assert admin["id"]=="264:1586" and len(admin["groups"][0]["frames"])==15
assert all(f["width"]==390 and f["height"]==844 for f in admin["groups"][0]["frames"])
assert (root/"sources/Calma_PRD_PSI_v1.8.docx").exists() and not (root/"sources/Calma_PRD_PSI_v1.7.docx").exists()
assert "v1.8" in (root/"AGENTS.md").read_text()
print("PASS: 57 unique Android routes (10 admin), 3 role starter schema, explicit moderation/validator grants, 15 admin Figma frame references, PRD v1.8.")
print(f"PASS: {len(cases['scoring'])} mechanical score fixtures, {len(cases['rules'])} logical rule fixtures, {len(ids)} OpenAPI operations, JSON parse & internal references, source DOCX ZIP integrity. Not an application test.")
print("SQL not executed; clinical validation pending; Figma links require user access.")
