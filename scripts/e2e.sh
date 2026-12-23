#!/bin/bash
# Installs the built jar in Keycloak's own image beside a stand-in for VPNDetection's API, and logs in and signs up
# from three addresses through a test realm whose flows run the checks: a clean one passes, Tor is denied with the
# realm's message, and a VPN set to "otp" goes to OTP setup. Keycloak runs with --proxy-headers
# xforwarded, so each request's X-Forwarded-For is the address the check sees.
#
#   scripts/e2e.sh [<keycloak version>]

set -euo pipefail

cd "$(dirname "$0")/.."
KEYCLOAK="${1:-26.8.3}"
PYTHON_IMAGE="python:3.12.16-slim-bookworm"
CURL_IMAGE="curlimages/curl:8.17.0"
jar="$(ls target/vpndetection-keycloak-*.jar | grep -v original | head -1)"
[ -f "$jar" ] || { echo "build the jar first: mvn package" >&2; exit 1; }
net="kc-e2e-$$"

function cleanup() {
    docker rm -f "${net}-kc" "${net}-stub" > /dev/null 2>&1 || true
    docker network rm "$net" > /dev/null 2>&1 || true
}
trap cleanup EXIT

docker network create "$net" > /dev/null
docker run -d --name "${net}-stub" --network "$net" -v "$PWD/e2e:/e2e:ro" "$PYTHON_IMAGE" python -u /e2e/stub.py > /dev/null
docker run -d --name "${net}-kc" --network "$net" \
    -e KC_BOOTSTRAP_ADMIN_USERNAME=admin -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin-test-password \
    -e JAVA_OPTS_APPEND="-Dvpndetection.api.url=http://${net}-stub:8080" \
    -v "$PWD/${jar}:/opt/keycloak/providers/vpndetection-keycloak.jar:ro" \
    -v "$PWD/e2e/realm.json:/opt/keycloak/data/import/realm.json:ro" \
    "quay.io/keycloak/keycloak:${KEYCLOAK}" start-dev --import-realm --proxy-headers xforwarded > /dev/null
timeout 300 sh -c "until docker logs ${net}-kc 2>&1 | grep -q 'Listening on'; do sleep 3; done"

function login() {
    docker run --rm --network "$net" -e KC="http://${net}-kc:8080" -v "$PWD/e2e:/e2e:ro" "$CURL_IMAGE" sh /e2e/login.sh "$1"
}

function signup() {
    docker run --rm --network "$net" "$CURL_IMAGE" -s -o /dev/null -w '%{http_code}' -H "X-Forwarded-For: $1" \
        "http://${net}-kc:8080/realms/test/protocol/openid-connect/registrations?client_id=test-client&response_type=code&scope=openid&redirect_uri=http://localhost/cb"
}

# Opens the sign-up form from $1 and sends it from $2, as the user $3.
function send_signup() {
    docker run --rm --network "$net" -e KC="http://${net}-kc:8080" -v "$PWD/e2e:/e2e:ro" "$PYTHON_IMAGE" \
        python /e2e/sign_up.py "$@"
}

failed=0
function expect() {
    if grep -q -- "$2" <<< "$3"; then
        echo "ok   $1"
    else
        echo "FAIL $1: wanted '$2', got: $3"
        failed=1
    fi
}

expect "a clean login passes" "302 http://localhost/cb?" "$(login 8.8.8.8)"
expect "a Tor login is denied with the message" "allowed here. Try again without it." "$(login 185.220.101.1)"
expect "a VPN login goes to OTP setup" "CONFIGURE_TOTP" "$(login 185.65.134.1)"
expect "a clean sign-up gets the form" "^200$" "$(signup 8.8.8.8)"
expect "a Tor sign-up is refused" "^403$" "$(signup 185.220.101.1)"
expect "and posting to the check gets no one past it" "^denied$" "$(docker run --rm --network "$net" \
    -e KC="http://${net}-kc:8080" -v "$PWD/e2e:/e2e:ro" "$PYTHON_IMAGE" python /e2e/past_denial.py 185.220.101.1)"
expect "a sign-up opened from a clean address and sent through Tor is denied" "^denied$" \
    "$(send_signup 8.8.8.8 185.220.101.1 carol)"
expect "which is an event" 'error="access_denied"' "$(docker logs "${net}-kc" 2>&1 | grep REGISTER_ERROR)"
expect "and makes no user, so a clean one takes the name" "^passed$" "$(send_signup 8.8.8.8 8.8.8.8 carol)"
expect "a denied sign-up with a taken name is told of the denial" "^denied$" "$(send_signup 8.8.8.8 185.220.101.1 carol)"
expect "and its event says so, whatever its error" 'vpndetection_action="deny"' \
    "$(docker logs "${net}-kc" 2>&1 | grep REGISTER_ERROR | tail -1)"
expect "a sign-up sent through a VPN has to set up OTP" "^otp$" "$(send_signup 8.8.8.8 185.65.134.1 dave)"
expect "a denied login is an event" 'error="access_denied"' "$(docker logs "${net}-kc" 2>&1 | grep LOGIN_ERROR)"
expect "the lookups name the extension first" "vpndetection-keycloak/" "$(docker logs "${net}-stub" 2>&1)"
exit "$failed"
