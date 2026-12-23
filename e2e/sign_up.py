"""Opens the sign-up form from the address in argv[1], sends it from the one in argv[2] as the user in argv[3], and
prints `passed`, `denied`, `otp` or what else came back.
"""
import html
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from http.cookiejar import CookieJar, DefaultCookiePolicy


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


# Keycloak marks its cookies Secure on plain HTTP too, which a browser on localhost lets by.
JAR = CookieJar(policy=DefaultCookiePolicy(secure_protocols=("http", "https")))
OPENER = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(JAR), NoRedirect)


def request(url, address, form=None):
    data = None if form is None else urllib.parse.urlencode(form).encode()
    try:
        answer = OPENER.open(urllib.request.Request(url, data=data, headers={"X-Forwarded-For": address}))
    except urllib.error.HTTPError as error:
        answer = error
    return answer.headers.get("Location") or "", answer.read().decode(), answer.status


opened_from, sent_from, user = sys.argv[1:]
page = request(f"{os.environ['KC']}/realms/test/protocol/openid-connect/registrations?client_id=test-client"
               "&response_type=code&scope=openid&redirect_uri=http://localhost/cb", opened_from)[1]
send = html.unescape(re.search(r'<form[^>]*action="([^"]*)"', page).group(1))
location, page, status = request(send, sent_from, {
    "username": user, "email": f"{user}@example.test", "firstName": user, "lastName": "Test",
    "password": f"{user}-test-password", "password-confirm": f"{user}-test-password",
})
if location.startswith("http://localhost/cb?") and "code=" in location:
    print("passed")
elif "CONFIGURE_TOTP" in location + page:
    print("otp")
elif "allowed here. Try again without it." in html.unescape(page):
    print("denied")
else:
    print(f"neither: {status} {location} {page[:300]}")
