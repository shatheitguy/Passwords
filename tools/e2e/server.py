"""A stand-in for a Nextcloud server with the Passwords app, for testing on the emulator only.

It listens on this computer only, holds made-up entries, and needs cert.pem and key.pem next to it.

Start it with --encrypted for entries that are encrypted on the device, like on the real server when
end-to-end encryption is on. The master password is then "correct horse battery"."""
import json, os, ssl, time, uuid, struct, zlib, sys, hashlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
ROOT = "00000000-0000-0000-0000-000000000000"
NOW = int(time.time())
def new(kind, **v):
    base = dict(id=str(uuid.uuid4()), label="", revision=str(uuid.uuid4()), cseType="none", cseKey="",
                sseType="SSEv2r1", client="test", hidden=False, trashed=False, favorite=False,
                created=NOW - 86400 * 90, updated=NOW - 86400 * 3, edited=NOW - 86400 * 3)
    if kind == "password":
        base.update(username="", password="", url="", notes="", customFields="[]", status=0, statusCode="GOOD",
                    hash="", folder=ROOT, share=None, shared=False, editable=True, tags=[])
    elif kind == "tag":
        base.update(color="#F44336")
    else:
        base.update(parent=ROOT)
    base.update(v); return base
# One-time codes exactly as the iPhone app stores them
def ios_otp(**v): return json.dumps([{"label": "client.ios.otp", "type": "data", "value": json.dumps(v)}])
SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
work = new("folder", label="Work", favorite=True)
important = new("tag", label="Important", color="#F44336")
tags = {t["id"]: t for t in [important, new("tag", label="Family", color="#2196F3")]}
folders = {f["id"]: f for f in [work, new("folder", label="Home")]}
passwords = {p["id"]: p for p in [
    new("password", label="Testbank", username="alice", password="s3cret-Bank!", url="https://testbank.example",
        customFields=ios_otp(type="totp", secret=SECRET, digits=6, period=30), favorite=True,
        notes="Account **1234**\nCall before noon", tags=[important["id"]]),
    new("password", label="GitHub", username="alice-dev", password="gh-pass-1", url="https://github.com",
        customFields=ios_otp(type="totp", secret=SECRET, digits=6, period=30)),
    # As the original Android app saves it: without the type that the iPhone app needs
    new("password", label="Old Android code", username="bob", password="bob-pass",
        customFields=json.dumps([{"label": "client.ios.otp", "type": "data", "value": json.dumps({"secret": SECRET})}])),
    new("password", label="Nextcloud", username="alice", password="nc-pass", url="https://cloud.example.com", status=1),
    new("password", label="Old forum", username="alice99", password="12345", url="http://forum.example", status=2),
    new("password", label="Office printer", username="admin", password="admin", folder=work["id"], status=3),
    new("password", label="Router", username="root", password="r00t", url="192.168.1.1"),
    new("password", label="Deleted entry", username="x", password="y", trashed=True)]}
stores = {"password": passwords, "folder": folders, "tag": tags}
ENCRYPTED = {"password": ["url", "label", "password", "username", "notes", "customFields"], "folder": ["label"], "tag": ["label", "color"]}
MASTER, KEY_ID, key = b"correct horse battery", str(uuid.uuid4()), os.urandom(32)
CSE = "--encrypted" in sys.argv
# What the server takes from a new or changed entry. It ignores the rest, like dates and an empty id.
ACCEPTED = {"password": ["password", "username", "cseKey", "cseType", "hash", "label", "url", "notes", "customFields", "folder", "edited", "hidden", "favorite", "tags"],
            "folder": ["label", "parent", "cseKey", "cseType", "edited", "hidden", "favorite"], "tag": ["label", "color", "cseKey", "cseType", "edited", "hidden", "favorite"]}
if CSE:
    from nacl import pwhash, secret
    def derive(password, salt):
        return pwhash.argon2id.kdf(32, password, salt, opslimit=pwhash.argon2id.OPSLIMIT_INTERACTIVE, memlimit=pwhash.argon2id.MEMLIMIT_INTERACTIVE)
    salts = [os.urandom(256), os.urandom(64), os.urandom(16)]
    solution = derive(hashlib.blake2b(MASTER + salts[0], digest_size=64, key=salts[1]).digest(), salts[2]).hex()
    keychain_salt = os.urandom(16)
    keychain = (keychain_salt + bytes(secret.SecretBox(derive(MASTER, keychain_salt)).encrypt(
        json.dumps({"keys": {KEY_ID: key.hex()}, "current": KEY_ID}).encode()))).hex()
    session = str(uuid.uuid4())
    box = secret.SecretBox(key)
    for kind, store in stores.items():
        for o in store.values():
            o.update({f: bytes(box.encrypt(o[f].encode())).hex() for f in ENCRYPTED[kind] if o[f]}, cseType="CSEv1r1", cseKey=KEY_ID)
def readable(kind, o):
    if o["cseType"] == "none": return o
    return {**o, **{f: box.decrypt(bytes.fromhex(o[f])).decode() for f in ENCRYPTED[kind] if o[f]}}
def png():
    raw = b"".join(b"\0" + b"\x34\x78\xc8" * 32 for _ in range(32))
    c = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    return b"\x89PNG\r\n\x1a\n" + c(b"IHDR", struct.pack(">IIBBBBB", 32, 32, 8, 2, 0, 0, 0)) + c(b"IDAT", zlib.compress(raw)) + c(b"IEND", b"")
class H(BaseHTTPRequestHandler):
    timeout = 20
    def log_message(self, *a): pass
    def reply(self, body, code=200, ctype="application/json", headers={}):
        if not isinstance(body, bytes): body = (body if isinstance(body, str) else json.dumps(body)).encode()
        print(time.strftime("%H:%M:%S"), self.command, self.path, code, flush=True)
        self.send_response(code); self.send_header("Content-Type", ctype)
        for name, value in headers.items(): self.send_header(name, value)
        self.send_header("Content-Length", str(len(body))); self.end_headers(); self.wfile.write(body)
    def handle_any(self):
        n = int(self.headers.get("Content-Length") or 0); raw = self.rfile.read(n)
        try: body = json.loads(raw or b"{}")
        except ValueError: body = {}
        p = self.path.split("?")[0]
        if p == "/dump":  # What is stored, decrypted
            return self.reply({kind: [readable(kind, o) for o in store.values()] for kind, store in stores.items()})
        if "login/flow" in p:
            return self.reply("<html><meta name=viewport content='width=device-width'><body style='font-size:28px;padding:40px'>"
              "<p>Test server</p><a id=grant href='nc://login/server:https://10.0.2.2:8443&user:alice&password:app-token'>Grant access</a></body></html>", ctype="text/html")
        api = "/index.php/apps/passwords/api/1.0/"
        if not p.startswith(api): return self.reply("", 404)
        if not self.headers.get("Authorization"): return self.reply({}, 401)
        p = p[len(api):]
        if p == "session/request":
            return self.reply({"challenge": {"type": "PWDv1r1", "salts": [s.hex() for s in salts]}} if CSE else {})
        if p == "session/open" and CSE:
            if body.get("challenge") != solution: return self.reply({}, 401)
            return self.reply({"success": True, "keys": {"CSEv1r1": keychain}}, headers={"x-api-session": session})
        if CSE and p.startswith(("password/", "folder/", "tag/")) and self.headers.get("x-api-session") != session: return self.reply({}, 412)
        if p.startswith("session/"): return self.reply({"success": True})
        if p == "settings/get": return self.reply({"user.password.security.hash": 40, "user.encryption.cse": int(CSE), "user.session.lifetime": 600, "server.theme.color.primary": "#0082c9"})
        if p == "service/password": return self.reply({"password": "Generated-Pass-42", "words": ["a"], "strength": 1, "numbers": True, "special": True})
        if p.startswith(("service/favicon", "service/avatar")): return self.reply(png(), ctype="image/png")
        kind, action = p.split("/")[:2]; store = stores[kind]
        # Tags are only listed when asked for, and an empty list leaves them as they are
        show = lambda o: {k: v for k, v in o.items() if k != "tags" or "tag-ids" in body.get("details", "")}
        if "tags" in body:
            if not body["tags"]: del body["tags"]
            else: body["tags"] = [t for t in body["tags"] if t in tags]
        def change(o):
            o.update({k: v for k, v in body.items() if v is not None and k in ACCEPTED[kind]}); o["edited"] = int(o["edited"]) or int(time.time())
        if action == "list": return self.reply([show(o) for o in store.values() if not o["trashed"]])
        if action == "find":
            wanted = body.get("criteria") or {}
            return self.reply([show(o) for o in store.values() if all(o.get(k) == v for k, v in wanted.items())])
        if action == "create":
            o = new(kind, created=int(time.time()), updated=int(time.time())); change(o); store[o["id"]] = o
        elif action == "update":
            o = store[body["id"]]
            if body.get("revision") not in (None, o["revision"]): return self.reply({"message": "Outdated revision id"}, 409)
            change(o); o["updated"] = int(time.time()); o["revision"] = str(uuid.uuid4())
        elif action == "delete":
            o = store[body["id"]]
            if o["trashed"]: store.pop(o["id"])
            else: o["trashed"] = True; o["revision"] = str(uuid.uuid4())
        elif action == "restore": o = store[body["id"]]; o["trashed"] = False; o["revision"] = str(uuid.uuid4())
        else: return self.reply({}, 404)
        print("   ", action, json.dumps(body)[:600], flush=True)
        self.reply({"id": o["id"], "revision": o["revision"]}, 201 if action == "create" else 200)
    do_GET = do_POST = do_PATCH = do_DELETE = do_PUT = handle_any
s = ThreadingHTTPServer(("127.0.0.1", 8443), H)
c = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER); c.load_cert_chain(sys.path[0] + "/cert.pem", sys.path[0] + "/key.pem")
s.socket = c.wrap_socket(s.socket, server_side=True, do_handshake_on_connect=False); s.serve_forever()
