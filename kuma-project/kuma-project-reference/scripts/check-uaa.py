"""Verify local UAA login and a read-only SANDBOX request. Requires Python 3."""
import base64
import hashlib
import json
import secrets
import time
import webbrowser
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.error import HTTPError
from urllib.parse import parse_qs, urlencode, urlsplit
from urllib.request import Request, urlopen

ISSUER = "http://localhost:33336"
CALLBACK = "http://127.0.0.1:19093/callback"
ORDERS = "http://127.0.0.1:19092/api/orders?scope=SANDBOX&pageSize=1"


class Callback(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass  # The callback URL contains a single-use authorization code.

    def do_GET(self):
        url = urlsplit(self.path)
        query = parse_qs(url.query)
        if url.path != "/callback" or query.get("state") != [self.server.state]:
            self.send_error(400)
            return
        self.server.code = query.get("code", [""])[0]
        self.send_response(200)
        self.send_header("Cache-Control", "no-store")
        self.send_header("Referrer-Policy", "no-referrer")
        self.end_headers()
        self.wfile.write(b"Return to the terminal to see the result.")


def main():
    verifier = secrets.token_urlsafe(48)
    challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest())
    client = dict(client_id="reference", redirect_uri=CALLBACK)
    with HTTPServer(("127.0.0.1", 19093), Callback) as server:
        server.state = secrets.token_urlsafe(32)
        server.code = None
        server.timeout = 1
        params = dict(client, response_type="code", scope="reference", state=server.state,
                      code_challenge_method="S256", code_challenge=challenge.decode().rstrip("="))
        url = ISSUER + "/oauth2/authorize?" + urlencode(params)
        print("Sign in to UAA in your browser within 3 minutes.", flush=True)
        if not webbrowser.open(url):
            print(url, flush=True)
        deadline = time.monotonic() + 180
        while server.code is None and time.monotonic() < deadline:
            server.handle_request()
        if not server.code:
            raise SystemExit("Login timed out or authorization was declined.")

    form = dict(client, grant_type="authorization_code", code=server.code, code_verifier=verifier)
    with urlopen(ISSUER + "/oauth2/token", urlencode(form).encode(), timeout=10) as response:
        token = json.load(response)["access_token"]
    request = Request(ORDERS, headers={"Authorization": "Bearer " + token})
    with urlopen(request, timeout=15) as response:
        print("SANDBOX orders: HTTP", response.status)


if __name__ == "__main__":
    try:
        main()
    except HTTPError as error:
        raise SystemExit(f"{urlsplit(error.url).path}: HTTP {error.code}") from None
