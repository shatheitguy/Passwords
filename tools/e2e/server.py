"""A stand-in for a Nextcloud server with the Passwords app, for testing on the emulator only.

It listens on this computer only, holds made-up entries, and needs cert.pem and key.pem next to it."""
import json, ssl, time, uuid, struct, zlib, sys, hashlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
ROOT = "00000000-0000-0000-0000-000000000000"
NOW = int(time.time())
def new(kind, **v):
    base = dict(id=str(uuid.uuid4()), label="", revision=str(uuid.uuid4()), cseType="none", cseKey="",
                sseType="SSEv2r1", client="test", hidden=False, trashed=False, favorite=False,
                created=NOW - 86400 * 90, updated=NOW - 86400 * 3, edited=NOW - 86400 * 3)
    if kind == "password":
        base.update(username="", password="", url="", notes="", customFields="[]", status=0, statusCode="GOOD",
                    hash="", folder=ROOT, share=None, shared=False, editable=True)
    else:
        base.update(parent=ROOT)
    base.update(v); return base
# One-time codes exactly as the iPhone app stores them
def ios_otp(**v): return json.dumps([{"label": "client.ios.otp", "type": "data", "value": json.dumps(v)}])
SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
work = new("folder", label="Work", favorite=True)
folders = {f["id"]: f for f in [work, new("folder", label="Home")]}
passwords = {p["id"]: p for p in [
    new("password", label="Testbank", username="alice", password="s3cret-Bank!", url="https://testbank.example",
        customFields=ios_otp(type="totp", secret=SECRET, digits=6, period=30), favorite=True,
        notes="Account **1234**\nCall before noon"),
    new("password", label="GitHub", username="alice-dev", password="gh-pass-1", url="https://github.com",
        customFields=ios_otp(type="totp", secret=SECRET, digits=6, period=30)),
    new("password", label="Nextcloud", username="alice", password="nc-pass", url="https://cloud.example.com", status=1),
    new("password", label="Old forum", username="alice99", password="12345", url="http://forum.example", status=2),
    new("password", label="Office printer", username="admin", password="admin", folder=work["id"], status=3),
    new("password", label="Router", username="root", password="r00t", url="192.168.1.1"),
    new("password", label="Deleted entry", username="x", password="y", trashed=True)]}
def png():
    raw = b"".join(b"\0" + b"\x34\x78\xc8" * 32 for _ in range(32))
    c = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    return b"\x89PNG\r\n\x1a\n" + c(b"IHDR", struct.pack(">IIBBBBB", 32, 32, 8, 2, 0, 0, 0)) + c(b"IDAT", zlib.compress(raw)) + c(b"IEND", b"")
class H(BaseHTTPRequestHandler):
    timeout = 20
    def log_message(self, *a): pass
    def reply(self, body, code=200, ctype="application/json"):
        if not isinstance(body, bytes): body = (body if isinstance(body, str) else json.dumps(body)).encode()
        print(time.strftime("%H:%M:%S"), self.command, self.path, code, flush=True)
        self.send_response(code); self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body))); self.end_headers(); self.wfile.write(body)
    def handle_any(self):
        n = int(self.headers.get("Content-Length") or 0); raw = self.rfile.read(n)
        try: body = json.loads(raw or b"{}")
        except ValueError: body = {}
        p = self.path.split("?")[0]
        if p == "/dump": return self.reply([passwords, folders])
        if "login/flow" in p:
            return self.reply("<html><meta name=viewport content='width=device-width'><body style='font-size:28px;padding:40px'>"
              "<p>Test server</p><a id=grant href='nc://login/server:https://10.0.2.2:8443&user:alice&password:app-token'>Grant access</a></body></html>", ctype="text/html")
        api = "/index.php/apps/passwords/api/1.0/"
        if not p.startswith(api): return self.reply("", 404)
        if not self.headers.get("Authorization"): return self.reply({}, 401)
        p = p[len(api):]
        if p == "session/request": return self.reply({})
        if p.startswith("session/"): return self.reply({"success": True})
        if p == "settings/get": return self.reply({"user.password.security.hash": 40, "user.encryption.cse": 0, "user.session.lifetime": 600, "server.theme.color.primary": "#0082c9"})
        if p == "service/password": return self.reply({"password": "Generated-Pass-42", "words": ["a"], "strength": 1, "numbers": True, "special": True})
        if p.startswith(("service/favicon", "service/avatar")): return self.reply(png(), ctype="image/png")
        kind, action = p.split("/")[:2]; store = passwords if kind == "password" else folders
        if action == "list": return self.reply([o for o in store.values() if not o["trashed"]])
        if action == "find":
            wanted = body.get("criteria") or {}
            return self.reply([o for o in store.values() if all(o.get(k) == v for k, v in wanted.items())])
        if action == "create":
            o = new(kind); o.update({k: v for k, v in body.items() if v is not None}); store[o["id"]] = o
        elif action == "update":
            o = store[body["id"]]; o.update({k: v for k, v in body.items() if v is not None}); o["updated"] = int(time.time()); o["revision"] = str(uuid.uuid4())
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
