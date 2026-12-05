"""Live remediation-baseline probes against the packaged WallCraft OS app (no repository changes).
Usage: python3 -I live-probe.py <base_url> <dxf_path> <phase>   phase in {setup, tps, race, inputs}
Requires the app (dev profile) with users designer, consultant, consultant2 (password = username), and for the
"race" phase a PostgreSQL container named audit-pg. Evidence only; not part of the build.
"""
import base64, json, os, subprocess, sys, threading, time, urllib.request, urllib.error, uuid

BASE, DXF = sys.argv[1], sys.argv[2]
PHASE = sys.argv[3]
PRIMARY, PRIMARY_ALT, OPTION, ADD_ON, ADHESIVE = ("WPC-FLUTED-P160-WAL", "WPC-FLUTED-P160-OAK",
                                                  "LIT-PLIGHT-L01-STD", "FUR-SHELF-S600-WAL", "ACC-ADH-A01-STD")
USERS = {"designer": "designer", "consultant": "consultant", "consultant2": "consultant2"}
STATE = os.environ.get("PROBE_STATE", "probe-state.json")


def call(method, path, user, body=None, raw=None, ctype="application/json"):
    data = raw if raw is not None else (json.dumps(body).encode() if body is not None else None)
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header("Authorization", "Basic " + base64.b64encode(f"{user}:{USERS[user]}".encode()).decode())
    if data is not None:
        req.add_header("Content-Type", ctype)
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            return r.status, r.read()
    except urllib.error.HTTPError as e:
        return e.code, e.read()


def ok(method, path, user, body=None, **kw):
    s, b = call(method, path, user, body, **kw)
    assert 200 <= s < 300, (method, path, s, b[:300])
    return json.loads(b) if b else None


def line(no, layout, zone, sku, cls, qty, unit, anchor, project=False):
    k1, k2 = ("sourceLayoutId", "sourceZoneId") if project else ("layoutId", "zoneId")
    return {"lineNo": no, k1: layout, k2: zone, "skuId": sku, "classification": cls, "quantity": qty,
            "unit": unit, "primaryAnchorLineNo": anchor}


def published_design():
    d = ok("POST", "/api/design/designs", "designer", {"name": "Probe wall", "wallType": "STRAIGHT"})
    did, lid = d["designId"], d["layouts"][0]["layoutId"]
    boundary = uuid.uuid4().hex
    dxf = open(DXF, "rb").read()
    body = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"wall.dxf\"\r\n"
            f"Content-Type: application/dxf\r\n\r\n").encode() + dxf + f"\r\n--{boundary}--\r\n".encode()
    view = ok("POST", f"/api/design/designs/{did}/layouts/{lid}/dxf", "designer", raw=body,
              ctype=f"multipart/form-data; boundary={boundary}")
    dividers = [e["id"] for e in view["entities"] if e["layer"] == "DIVIDERS"]
    d = ok("POST", f"/api/design/designs/{did}/layouts/{lid}/geometry", "designer",
           {"entityIds": dividers, "originX": 0, "originY": 0, "confirmReset": False})
    zones = d["layouts"][0]["zones"]
    for z, sku in zip(zones, [PRIMARY, PRIMARY, PRIMARY_ALT]):
        ok("POST", f"/api/design/designs/{did}/zones/{z['zoneId']}/placements", "designer",
           {"skuId": sku, "classification": "PRIMARY", "xMm": z["centroidX"], "yMm": z["centroidY"]})
    z1 = zones[0]["zoneId"]
    ok("PUT", f"/api/design/designs/{did}/reference-bom", "designer", {"lines": [
        line(1, lid, z1, PRIMARY, "PRIMARY", 24, "PCS", None), line(2, lid, z1, OPTION, "OPTION", 2, "PCS", 1),
        line(3, lid, None, ADHESIVE, None, 6, "TUBE", None)]})
    ok("POST", f"/api/design/designs/{did}/publish", "designer")
    return did, lid, z1


def new_project(did, user="consultant"):
    p = ok("POST", "/api/project/projects", user, {"designId": did, "name": "Probe project", "siteName": "S",
                                                   "siteAddress": "A", "copyReferenceBom": True})
    pid = p["configurationDesignId"]
    for l in p["layouts"]:
        ok("PUT", f"/api/project/projects/{pid}/layouts/{l['sourceLayoutId']}/dimensions", user,
           {"actualWidthMm": 3980, "actualHeightMm": 2790})
    return pid


def protect(pid, user="consultant"):
    for step in ("validate", "approve", "protect"):
        ok("POST", f"/api/project/projects/{pid}/actual-bom/{step}", user)


def show(label, s, b):
    text = b.decode(errors="replace")
    print(f"{label}: HTTP {s} {text[:260]}")


if PHASE == "setup":
    did, lid, z1 = published_design()
    json.dump({"did": did, "lid": lid, "z1": z1}, open(STATE, "w"))
    print("published", did)

elif PHASE == "tps":
    st = json.load(open(STATE))
    pid = new_project(st["did"], "consultant")
    protect(pid)
    tps = ok("POST", f"/api/project/projects/{pid}/tps", "consultant")
    doc = tps["documentId"]
    print("consultant A project", pid, "document", doc)
    for label, path in [("B GET project", f"/api/project/projects/{pid}"),
                        ("B GET /api/tps/documents/{id}", f"/api/tps/documents/{doc}"),
                        ("B GET /api/tps/documents/{id}/content", f"/api/tps/documents/{doc}/content"),
                        ("B GET project tps content", f"/api/project/projects/{pid}/tps/{doc}/content"),
                        ("B GET project list", "/api/project/projects"),
                        ("A GET /api/tps/documents/{id}", f"/api/tps/documents/{doc}"),
                        ("A GET project tps content", f"/api/project/projects/{pid}/tps/{doc}/content")]:
        s, b = call("GET", path, "consultant" if label.startswith("A ") else "consultant2")
        show(label, s, b if not b.startswith(b"%PDF") else b"<PDF bytes>")

elif PHASE == "race":
    st = json.load(open(STATE))
    pid = new_project(st["did"])
    lid, z1 = st["lid"], st["z1"]
    before = ok("GET", f"/api/project/projects/{pid}", "consultant")["actualBom"]
    print("lines before:", [(l["lineNo"], l["skuId"], str(l["quantity"])) for l in before])
    psql = ["docker", "exec", "-i", "audit-pg", "psql", "-U", "wallcraft", "-d", "wallcraft", "-v", "ON_ERROR_STOP=1"]
    locker = subprocess.Popen(psql, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    locker.stdin.write("BEGIN; LOCK TABLE project.actual_bom_line IN EXCLUSIVE MODE; SELECT 'locked';\n")
    locker.stdin.flush()
    time.sleep(2)
    result = {}

    def save():
        result["save"] = call("PUT", f"/api/project/projects/{pid}/actual-bom", "consultant", {"lines": [
            line(1, lid, z1, PRIMARY, "PRIMARY", 999, "PCS", None, True),
            line(3, lid, None, ADHESIVE, None, 99, "TUBE", None, True)]})

    t = threading.Thread(target=save)
    t.start()
    time.sleep(2)  # the save has read state PREPARED and is now blocked on the table lock

    def lifecycle():
        result["steps"] = [(step, *call("POST", f"/api/project/projects/{pid}/actual-bom/{step}", "consultant"))
                           for step in ("validate", "approve", "protect")]

    lt = threading.Thread(target=lifecycle)
    lt.start()
    lt.join(5)  # unfixed code: completes; fixed code: validate waits for the in-flight save
    print("lifecycle finished while the save was blocked:", not lt.is_alive())
    locker.stdin.write("COMMIT;\n")
    locker.stdin.close()
    t.join()
    lt.join()
    for step, s, b in result["steps"]:
        show(step, s, b[:120])
    show("save", *result["save"])
    after = ok("GET", f"/api/project/projects/{pid}", "consultant")
    print("final state:", after["actualBomState"], "protection:", after.get("protectionReference"))
    print("lines after:", [(l["lineNo"], l["skuId"], str(l["quantity"])) for l in after["actualBom"]])

elif PHASE == "inputs":
    st = json.load(open(STATE))
    did, lid, z1 = st["did"], st["lid"], st["z1"]
    d2 = ok("POST", "/api/design/designs", "designer", {"name": "Draft probe", "wallType": "STRAIGHT"})
    draft, dl = d2["designId"], d2["layouts"][0]["layoutId"]
    pid = new_project(did)
    bad = line(1, lid, None, PRIMARY, "FOO", 1, "PCS", None)
    badp = line(1, lid, None, PRIMARY, "FOO", 1, "PCS", None, True)
    for label, m, path, user, body in [
        ("RefBOM validate, classification FOO", "POST", f"/api/design/designs/{draft}/reference-bom/validate", "designer", {"lines": [dict(bad, layoutId=dl)]}),
        ("RefBOM save, classification FOO", "PUT", f"/api/design/designs/{draft}/reference-bom", "designer", {"lines": [dict(bad, layoutId=dl)]}),
        ("RefBOM validate, null line", "POST", f"/api/design/designs/{draft}/reference-bom/validate", "designer", {"lines": [None]}),
        ("RefBOM save, null line", "PUT", f"/api/design/designs/{draft}/reference-bom", "designer", {"lines": [None]}),
        ("ActBOM preview, classification FOO", "POST", f"/api/project/projects/{pid}/actual-bom/preview", "consultant", {"lines": [badp]}),
        ("ActBOM save, classification FOO", "PUT", f"/api/project/projects/{pid}/actual-bom", "consultant", {"lines": [badp]}),
        ("ActBOM preview, null line", "POST", f"/api/project/projects/{pid}/actual-bom/preview", "consultant", {"lines": [None]}),
        ("ActBOM save, null line", "PUT", f"/api/project/projects/{pid}/actual-bom", "consultant", {"lines": [None]}),
        ("RefBOM validate, lowercase 'primary'", "POST", f"/api/design/designs/{draft}/reference-bom/validate", "designer", {"lines": [dict(line(1, dl, None, PRIMARY, "primary", 1, "PCS", None))]}),
        ("RefBOM validate, valid line", "POST", f"/api/design/designs/{draft}/reference-bom/validate", "designer", {"lines": [dict(line(1, dl, None, PRIMARY, "PRIMARY", 1, "PCS", None))]}),
        ("RefBOM save, missing lines", "PUT", f"/api/design/designs/{draft}/reference-bom", "designer", {}),
    ]:
        show(label, *call(m, path, user, body))
