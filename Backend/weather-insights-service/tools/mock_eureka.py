"""
Faux serveur Eureka pour tester l'enregistrement du service sans lancer le vrai serveur Eureka.

    python tools/mock_eureka.py 8761

Il accepte l'enregistrement, les heartbeats et le désenregistrement, et les affiche dans la console
ainsi que dans `tools/eureka_calls.log`. À ne pas lancer en même temps que le vrai serveur Eureka (même port).
"""
import json, sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

import os
LOG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "eureka_calls.log")

class H(BaseHTTPRequestHandler):
    def _log(self, body=""):
        line = f"{self.command} {self.path} {body}".strip()
        print(line[:140], flush=True)
        with open(LOG, "a", encoding="utf-8") as f:
            f.write(line + "\n")
    def _send(self, code, payload=b""):
        self.send_response(code); self.send_header("Content-Length", str(len(payload))); self.end_headers(); self.wfile.write(payload)
    def do_POST(self):
        n = int(self.headers.get("Content-Length", 0)); body = self.rfile.read(n).decode() if n else ""
        self._log(body.replace("\n", ""))
        self._send(204)
    def do_PUT(self):
        self._log(); self._send(200)
    def do_DELETE(self):
        self._log(); self._send(200)
    def do_GET(self):
        self._log()
        if self.path.startswith("/eureka/apps"):
            self._send(200, json.dumps({"applications": {"versions__delta": "1", "apps__hashcode": "", "application": []}}).encode())
        else:
            self._send(404)
    def log_message(self, *a): pass

if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8761
    print(f"Faux Eureka sur http://localhost:{port}/eureka  (Ctrl+C pour arrêter)", flush=True)
    ThreadingHTTPServer(("0.0.0.0", port), H).serve_forever()
