"""A stand-in for VPNDetection's API: one answer per address the end-to-end test logs in from."""
import json
from http.server import BaseHTTPRequestHandler, HTTPServer

ANSWERS = {
    "8.8.8.8": {"ip": "8.8.8.8", "is_bogon": False, "is_vpn": False, "is_tor": False, "is_relay": False, "is_hosting": False},
    "185.220.101.1": {"ip": "185.220.101.1", "is_bogon": False, "is_vpn": False, "is_tor": True, "is_relay": False, "is_hosting": True},
    "185.65.134.1": {"ip": "185.65.134.1", "is_bogon": False, "is_vpn": True, "is_tor": False, "is_relay": False, "is_hosting": True},
}


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        print("lookup", self.path, self.headers.get("User-Agent"), flush=True)
        answer = ANSWERS.get(self.path.strip("/"))
        body = json.dumps(answer or {"error": "not found"}).encode()
        self.send_response(200 if answer else 404)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *args):
        pass


HTTPServer(("0.0.0.0", 8080), Handler).serve_forever()
