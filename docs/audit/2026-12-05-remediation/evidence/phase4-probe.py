"""Phase 4 live probes: DP-1 design-row lock, plus RC-4 checks. Evidence script for report 11; not part of the build.
Usage: python3 -I phase4-probe.py <base_url> <dxf_path> <scenario>
"""
import base64, json, subprocess, sys, threading, time, urllib.request, urllib.error, uuid

BASE, DXF, SCEN = sys.argv[1], sys.argv[2], sys.argv[3]
PRIMARY, PRIMARY_ALT, OPTION, ADHESIVE = ("WPC-FLUTED-P160-WAL", "WPC-FLUTED-P160-OAK", "LIT-PLIGHT-L01-STD",
                                          "ACC-ADH-A01-STD")
PW = {"designer": "designer", "consultant": "consultant"}
PSQL = ["docker", "exec", "-i", "audit-pg", "psql", "-U", "wallcraft", "-d", "wallcraft", "-At", "-v", "ON_ERROR_STOP=1"]


def call(method, path, user, body=None, raw=None, ctype="application/json"):
    data = raw if raw is not None else (json.dumps(body).encode() if body is not None else None)
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header("Authorization", "Basic " + base64.b64encode(f"{user}:{PW[user]}".encode()).decode())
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


def sql(q):
    return subprocess.run(PSQL, input=q, capture_output=True, text=True).stdout.strip()


def waiting():
    return int(sql("SELECT count(*) FROM pg_stat_activity WHERE datname='wallcraft' AND wait_event_type='Lock';"))


def wait_until(cond, secs=10):
    end = time.time() + secs
    while time.time() < end:
        if cond():
            return True
        time.sleep(0.1)
    return False


def line(no, layout, zone, sku, cls, qty, unit, anchor):
    return {"lineNo": no, "layoutId": layout, "zoneId": zone, "skuId": sku, "classification": cls,
            "quantity": qty, "unit": unit, "primaryAnchorLineNo": anchor}


def publishable_draft():
    d = ok("POST", "/api/design/designs", "designer", {"name": "P4 wall " + SCEN, "wallType": "STRAIGHT"})
    did, lid = d["designId"], d["layouts"][0]["layoutId"]
    boundary = uuid.uuid4().hex
    body = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"wall.dxf\"\r\n"
            f"Content-Type: application/dxf\r\n\r\n").encode() + open(DXF, "rb").read() + f"\r\n--{boundary}--\r\n".encode()
    view = ok("POST", f"/api/design/designs/{did}/layouts/{lid}/dxf", "designer", raw=body,
              ctype=f"multipart/form-data; boundary={boundary}")
    dividers = [e["id"] for e in view["entities"] if e["layer"] == "DIVIDERS"]
    d = ok("POST", f"/api/design/designs/{did}/layouts/{lid}/geometry", "designer",
           {"entityIds": dividers, "originX": 0, "originY": 0, "confirmReset": False})
    zones = d["layouts"][0]["zones"]
    pls = []
    for z, sku in zip(zones, [PRIMARY, PRIMARY, PRIMARY_ALT]):
        pls.append(ok("POST", f"/api/design/designs/{did}/zones/{z['zoneId']}/placements", "designer",
                      {"skuId": sku, "classification": "PRIMARY", "xMm": z["centroidX"], "yMm": z["centroidY"]}))
    z1 = zones[0]["zoneId"]
    ok("PUT", f"/api/design/designs/{did}/reference-bom", "designer", {"lines": [
        line(1, lid, z1, PRIMARY, "PRIMARY", 24, "PCS", None), line(2, lid, z1, OPTION, "OPTION", 2, "PCS", 1),
        line(3, lid, None, ADHESIVE, None, 6, "TUBE", None)]})
    return did, lid, zones


def state(did):
    d = ok("GET", f"/api/design/designs/{did}", "designer")
    zones = d["layouts"][0]["zones"]
    prim = {z["label"]: sum(1 for p in z["placements"] if p["classification"] == "PRIMARY") for z in zones}
    row = sql(f"SELECT status, publication_reference, publication_count FROM design.design_template WHERE design_id='{did}';")
    return {"status": d["status"], "publicationReference": d["publicationReference"],
            "dbRow(status|ref|count)": row, "primaryPlacementsPerZone": prim,
            "referenceBom": [(l["lineNo"], l["skuId"], str(l["quantity"])) for l in d["referenceBom"]],
            "blockersShown": d.get("publicationBlockers")}



def race(table, mode, first, second, label):
    """Hold `mode` on `table` in a separate session, start `first` until it blocks, start `second`, release."""
    before = waiting()
    locker = subprocess.Popen(PSQL, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    locker.stdin.write(f"BEGIN; LOCK TABLE {table} IN {mode} MODE; SELECT 'locked';\n"); locker.stdin.flush()
    time.sleep(1)
    res = {}
    t1 = threading.Thread(target=lambda: res.__setitem__("first", first())); t1.start()
    print(f"[{label}] first request blocked on {table}:", wait_until(lambda: waiting() > before))
    t2 = threading.Thread(target=lambda: res.__setitem__("second", second())); t2.start()
    t2.join(3)
    print(f"[{label}] second request finished while first blocked: {not t2.is_alive()}"
          f" | sessions waiting on locks: {waiting() - before}")
    locker.stdin.write("COMMIT;\n"); locker.stdin.close()
    t1.join(); t2.join()
    for k in ("first", "second"):
        s, b = res[k]
        try:
            j = json.loads(b); short = {x: j.get(x) for x in ("code", "status", "publicationReference", "publicationCount") if x in j}
        except Exception:
            short = b[:120]
        print(f"[{label}] {k} -> HTTP {s} {short}")
    return res


def pub(did):
    return lambda: call("POST", f"/api/design/designs/{did}/publish", "designer")


def bom_edit(did, lid, z1):
    return lambda: call("PUT", f"/api/design/designs/{did}/reference-bom", "designer", {"lines": [
        line(1, lid, z1, PRIMARY, "PRIMARY", 999, "PCS", None), line(3, lid, None, ADHESIVE, None, 99, "TUBE", None)]})


def consume(did, label):
    s, b = call("POST", "/api/project/projects", "consultant", {"designId": did, "name": "Consumer", "siteName": "S",
                                                                 "siteAddress": "A", "copyReferenceBom": True})
    p = json.loads(b)
    print(f"[{label}] project from publication: HTTP {s} source={p.get('sourcePublicationReference')}"
          f" actualBom={[(l['lineNo'], str(l['quantity'])) for l in p.get('actualBom', [])]}")
    return p


def finish(did, label, project=None):
    print(f"[{label}] final:", json.dumps(state(did)))
    if project:
        p = ok("GET", f"/api/project/projects/{project['configurationDesignId']}", "consultant")
        print(f"[{label}] consumer project sourceStillPublished={p['sourceStillPublished']}")


did, lid, zones = publishable_draft()
z1 = zones[0]["zoneId"]
d = ok("GET", f"/api/design/designs/{did}", "designer")
Z = d["layouts"][0]["zones"]
print(f"[{SCEN}] initial:", json.dumps(state(did)))

if SCEN == "bomA":        # edit first: BOM save holds the design row, publication waits and validates the new BOM
    race("design.reference_bom_line", "EXCLUSIVE", bom_edit(did, lid, z1), pub(did), SCEN)
    finish(did, SCEN, consume(did, SCEN))
elif SCEN == "bomB":      # publication first: publication frozen mid-validation, BOM save must be 409
    race("design.placement", "ACCESS EXCLUSIVE", pub(did), bom_edit(did, lid, z1), SCEN)
    finish(did, SCEN)
elif SCEN == "addA":
    z2 = Z[1]
    race("design.placement", "EXCLUSIVE", lambda: call("POST", f"/api/design/designs/{did}/zones/{z2['zoneId']}/placements",
         "designer", {"skuId": OPTION, "classification": "OPTION", "xMm": z2["centroidX"], "yMm": z2["centroidY"]}), pub(did), SCEN)
    p = consume(did, SCEN)
    s, b = call("POST", f"/api/design/designs/{did}/publish", "designer")
    print(f"[{SCEN}] publish again -> HTTP {s} {json.loads(b).get('code')}")
    finish(did, SCEN, p)
elif SCEN == "addB":
    z2 = Z[1]
    race("design.reference_bom_line", "ACCESS EXCLUSIVE", pub(did), lambda: call("POST",
         f"/api/design/designs/{did}/zones/{z2['zoneId']}/placements", "designer",
         {"skuId": OPTION, "classification": "OPTION", "xMm": z2["centroidX"], "yMm": z2["centroidY"]}), SCEN)
    finish(did, SCEN)
elif SCEN == "deleteA":
    victim = Z[2]["placements"][0]["placementId"]
    race("design.placement", "EXCLUSIVE", lambda: call("DELETE", f"/api/design/designs/{did}/placements/{victim}", "designer"),
         pub(did), SCEN)
    finish(did, SCEN)
elif SCEN == "updateB":
    pl = Z[0]["placements"][0]
    race("design.reference_bom_line", "ACCESS EXCLUSIVE", pub(did), lambda: call("PUT",
         f"/api/design/designs/{did}/placements/{pl['placementId']}", "designer",
         {"skuId": PRIMARY_ALT, "classification": "PRIMARY", "xMm": Z[0]["centroidX"], "yMm": Z[0]["centroidY"]}), SCEN)
    finish(did, SCEN)
elif SCEN == "renameB":
    race("design.reference_bom_line", "ACCESS EXCLUSIVE", pub(did),
         lambda: call("PUT", f"/api/design/designs/{did}", "designer", {"name": "Renamed during publication"}), SCEN)
    finish(did, SCEN)
elif SCEN == "renameA":   # Phase 3 A3 setup: lock design_template; now the rename holds nothing yet, so this shows waiting order
    race("design.design_template", "EXCLUSIVE",
         lambda: call("PUT", f"/api/design/designs/{did}", "designer", {"name": "Renamed before publication"}), pub(did), SCEN)
    finish(did, SCEN)
elif SCEN == "pubpub":
    race("design.reference_bom_line", "ACCESS EXCLUSIVE", pub(did), pub(did), SCEN)
    finish(did, SCEN)
elif SCEN == "rc4":       # RC-4: effects lost after a bulk delete with clearAutomatically (report only)
    q = lambda: sql(f"SELECT updated_at FROM design.design_template WHERE design_id='{did}';")
    lq = lambda: sql(f"SELECT width_mm, height_mm, geometry_status FROM design.layout WHERE layout_id={lid};")
    t0 = q(); time.sleep(1.1)
    ok("PUT", f"/api/design/designs/{did}/reference-bom", "designer", {"lines": [line(1, lid, z1, PRIMARY, "PRIMARY", 5, "PCS", None)]})
    print("[rc4] design updated_at changed by Reference BOM save:", t0 != q(), t0, "->", q())
    print("[rc4] layout before resize:", lq())
    s, b = call("PUT", f"/api/design/designs/{did}/layouts/{lid}", "designer", {"widthMm": 5000, "heightMm": 2800, "confirmReset": True})
    j = json.loads(b)
    print("[rc4] resize response:", s, {k: j.get(k) for k in ("widthMm", "heightMm", "geometryStatus")})
    print("[rc4] layout row after resize:", lq(), "| zones left:",
          sql(f"SELECT count(*) FROM design.zone WHERE layout_id={lid};"))
elif SCEN == "rc4b":      # RC-4: geometry re-processing with confirmed reset; project Actual BOM save
    lq = lambda: sql(f"SELECT geometry_fingerprint, geometry_processed_at, geometry_input FROM design.layout WHERE layout_id={lid};")
    before = lq()
    view = ok("GET", f"/api/design/designs/{did}/layouts/{lid}/dxf", "designer")
    one = [e["id"] for e in view["entities"] if e["layer"] == "DIVIDERS"][:1]
    s, b = call("POST", f"/api/design/designs/{did}/layouts/{lid}/geometry", "designer",
                {"entityIds": one, "originX": 0, "originY": 0, "confirmReset": True})
    print("[rc4b] reprocess with 1 divider -> HTTP", s, "| zones now:", sql(f"SELECT count(*) FROM design.zone WHERE layout_id={lid};"))
    print("[rc4b] layout geometry record unchanged:", before == lq(), "|", lq()[:160])
    # project side: Actual BOM save
    did2, lid2, zones2 = publishable_draft()
    ok("POST", f"/api/design/designs/{did2}/publish", "designer")
    p = consume(did2, "rc4b")
    pid = p["configurationDesignId"]
    pq = lambda: sql(f"SELECT updated_at FROM project.project_configuration WHERE configuration_design_id='{pid}';")
    t0 = pq(); time.sleep(1.1)
    s, b = call("PUT", f"/api/project/projects/{pid}/actual-bom", "consultant", {"lines": [
        {"lineNo": 1, "sourceLayoutId": lid2, "sourceZoneId": zones2[0]["zoneId"], "skuId": PRIMARY, "classification": "PRIMARY",
         "quantity": 30, "unit": "PCS", "primaryAnchorLineNo": None}]})
    print("[rc4b] project Actual BOM save -> HTTP", s, "| project updated_at changed:", t0 != pq(), t0, "->", pq())
