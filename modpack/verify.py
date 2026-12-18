import json, sys, urllib.request, urllib.parse, concurrent.futures as cf, time
UA={"User-Agent":"modpack-planner/1.0"}
def get(u, tries=3):
    for i in range(tries):
        try:
            return json.load(urllib.request.urlopen(urllib.request.Request(u,headers=UA),timeout=30))
        except urllib.error.HTTPError as e:
            if e.code==404: return None
            if e.code==429: time.sleep(5); continue
            time.sleep(1)
        except Exception: time.sleep(1)
    return None
rows=[l.rstrip("\n").split("|",2) for l in open(sys.argv[1]) if l.strip() and not l.startswith("#")]
def check(r):
    cat,slug,why=r
    p=get(f"https://api.modrinth.com/v2/project/{slug}")
    if not p: return dict(cat=cat,slug=slug,why=why,ok=False,reason="not on Modrinth")
    vs=get(f"https://api.modrinth.com/v2/project/{slug}/version?loaders=%5B%22neoforge%22%5D&game_versions=%5B%221.21.1%22%5D") or []
    d=dict(cat=cat,slug=slug,why=why,title=p["title"],downloads=p["downloads"],client=p["client_side"],server=p["server_side"],
           icon=p.get("icon_url"),url=f"https://modrinth.com/{p['project_type']}/{p['slug']}",ok=bool(vs))
    if vs:
        v=vs[0]; f=[x for x in v["files"] if x["primary"]] or v["files"]
        d.update(version=v["version_number"],file=f[0]["filename"],download=f[0]["url"],sha512=f[0]["hashes"]["sha512"],
                 deps=[x["project_id"] for x in v["dependencies"] if x["dependency_type"]=="required" and x["project_id"]])
    else: d["reason"]="no 1.21.1 NeoForge version"
    return d
with cf.ThreadPoolExecutor(6) as ex: res=list(ex.map(check,rows))
json.dump(res,open(sys.argv[2],"w"),indent=1)
ok=[r for r in res if r["ok"]]
print("ok",len(ok),"of",len(res))
for r in res:
    if not r["ok"]: print("  X",r["cat"],r["slug"],"-",r["reason"])
