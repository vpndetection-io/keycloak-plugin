"""Tries to sign up past a denial from the address in argv[1], and prints `denied`, `past` or what else came back.

A denied user can post to the check itself, with the session code of the login page they can open and the check's
ID, which Keycloak's own page-expired page links.
"""
import html
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from http.cookiejar import CookieJar, DefaultCookiePolicy

REALM = os.environ["KC"] + "/realms/test"


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


# Keycloak marks its cookies Secure on plain HTTP too, which a browser on localhost lets by.
JAR = CookieJar(policy=DefaultCookiePolicy(secure_protocols=("http", "https")))
OPENER = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(JAR), NoRedirect)


def request(url, form=None):
    data = None if form is None else urllib.parse.urlencode(form).encode()
    try:
        answer = OPENER.open(urllib.request.Request(url, data=data, headers={"X-Forwarded-For": sys.argv[1]}))
    except urllib.error.HTTPError as error:
        answer = error
    return answer.headers.get("Location") or "", html.unescape(answer.read().decode()), answer.status


page = request(f"{REALM}/protocol/openid-connect/auth?client_id=test-client&response_type=code&scope=openid"
               "&redirect_uri=http://localhost/cb")[1]
login = re.search(r'action="([^"]*authenticate[^"]*)"', page).group(1)
query = dict(urllib.parse.parse_qsl(urllib.parse.urlsplit(login).query))
sign_up = f"{REALM}/login-actions/registration?"
request(sign_up + urllib.parse.urlencode({k: query[k] for k in ("client_id", "tab_id")}))
stale = {k: v for k, v in query.items() if k != "session_code"} | {"execution": "0" * 8}
expired = request(sign_up + urllib.parse.urlencode(stale))[1]
check = re.search(r"execution=([0-9a-f-]{36})", expired).group(1)
location, page, status = request(sign_up + urllib.parse.urlencode(query | {"execution": check}), form={})
if location.startswith(os.environ["KC"]):
    location, page, status = request(location)
if "kc-register-form" in page:
    print("past")
elif status == 403 and "allowed here. Try again without it." in page:
    print("denied")
else:
    print(f"neither: {status} {location} {page[:300]}")
