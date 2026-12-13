import json, sys, urllib.request, urllib.error, pathlib

ROOT = pathlib.Path(__file__).resolve().parents[2]
props = dict(
    line.split("=", 1)
    for line in (ROOT / "local.properties").read_text().splitlines()
    if "=" in line and not line.strip().startswith("#")
)
URL = props["SUPABASE_URL"].strip().rstrip("/")
KEY = props["SUPABASE_ANON_KEY"].strip()

opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))


def req(method, path, body=None, token=KEY):
    data = json.dumps(body).encode() if body is not None else None
    r = urllib.request.Request(URL + path, data=data, method=method)
    r.add_header("apikey", KEY)
    r.add_header("Authorization", "Bearer " + token)
    if data:
        r.add_header("Content-Type", "application/json")
    try:
        with opener.open(r, timeout=25) as resp:
            raw = resp.read().decode()
            return resp.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as e:
        raw = e.read().decode()
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, raw


def login(email, pwd):
    s, b = req("POST", "/auth/v1/token?grant_type=password",
               {"email": email, "password": pwd}, token=KEY)
    return b.get("access_token"), b.get("user", {}).get("id") if isinstance(b, dict) else None, s, b


def rpc(token, fn, args):
    return req("POST", "/rest/v1/rpc/" + fn, args, token)


def rows(token, path):
    return req("GET", path, None, token)
