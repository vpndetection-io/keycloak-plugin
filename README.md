# [<img src="https://s3.vpndetection.io/vpndetection-public/brand/mark.svg" alt="VPNDetection" height="28"/>](https://vpndetection.io/?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin) VPNDetection for Keycloak

[![Maven Central](https://img.shields.io/maven-central/v/io.vpndetection/vpndetection-keycloak)](https://central.sonatype.com/artifact/io.vpndetection/vpndetection-keycloak)
[![license](https://img.shields.io/github/license/vpndetection-io/keycloak-plugin)](LICENSE)

A [Keycloak](https://www.keycloak.org) authenticator that looks up the address each login and sign-up comes from with the [VPNDetection](https://vpndetection.io/?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin) API. For a VPN, a proxy, Tor, a privacy relay or a hosting network, it lets the user through, requires OTP, or denies them with a message.

## Getting Started

Download `vpndetection-keycloak-<version>.jar` from the [latest release](https://github.com/vpndetection-io/keycloak-plugin/releases/latest) (it's also `io.vpndetection:vpndetection-keycloak` on Maven Central), copy it into Keycloak's `providers/` folder, and restart Keycloak (`bin/kc.sh build` first for an optimized server). Then, in the admin console:

1. Under **Authentication**, duplicate the **browser** flow. After **Username Password Form**, add the step **VPNDetection: Check the Address** as Required, and set its key and the action for each signal.
2. To require OTP, add a Conditional sub-flow after it holding **VPNDetection: Signal Requires OTP** and **OTP Form**, both Required.
3. Bind the flow as the browser flow.
4. For sign-ups, duplicate the **registration** flow, add the step of the same name at the end of its form, after **Registration User Profile Creation**, as Required. Set its key and actions, and bind that flow too.

Put the sign-up check inside the form, as in step 4. In front of the form it checks only the address the form is opened from, so someone could open it at home and send it through Tor.

Get a key at [app.vpndetection.io/api/keys](https://app.vpndetection.io/api/keys?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin): a free key, with no card, checks VPNs, Tor and privacy relays. Behind a reverse proxy, start Keycloak with `--proxy-headers xforwarded` and `--proxy-trusted-addresses` set to your proxies, so the check sees each user's address rather than the proxy's.

## Settings

| Setting | What it does |
|---|---|
| API key | Your VPNDetection key. Without one, the VPN check answers on some lookups only. |
| Through a VPN, a proxy, Tor, a privacy relay, a hosting network | `allow`, `otp` or `deny` for each. Tor is denied and the rest let through by default; for a login, `otp` needs the conditional sub-flow above, and for a sign-up it has the new user set up OTP. |
| Denial message | What a denied user sees, `{signal}` naming what they came through. |
| Cache minutes | How long an address's answer is reused on each node, 60 by default; 0 looks up every time. |

## How it decides

- When one address raises several signals, the strongest action wins: deny, then OTP, then allow.
- When the API doesn't answer within 3 seconds, or answers with an error, the user goes through: a lookup never locks anyone out.
- A signal your key's answers don't cover changes nothing, and a private or reserved address raises nothing.
- Each login or sign-up event carries the verdict as details, `vpndetection_signals` (such as `vpn,hosting`) and `vpndetection_action`. A denied login is an `access_denied` event. So is a denied sign-up, unless another part of its form was wrong too, and `vpndetection_action` is `deny` either way.

## What it sends

For each login or sign-up, the address it came from, with your key, to https://api.vpndetection.io, naming `vpndetection-keycloak/<version>` in the User-Agent. Nothing about the user leaves Keycloak. Our privacy policy is at [vpndetection.io/privacy](https://vpndetection.io/privacy?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin), and questions go to support@vpndetection.io.

## Development

`mvn package` builds the jar and runs the unit tests against a stand-in API. `scripts/e2e.sh [<keycloak version>]` installs the jar in Keycloak's own image and logs in and signs up from a clean address, a Tor node and a VPN. Both run in Docker or with Maven and Java 17 or later.

## Other Libraries

There are official VPNDetection client libraries available for many languages including PHP, Python, Go, Java, and Ruby. See our GitHub at https://github.com/vpndetection-io for more.

## About VPNDetection

VPN Detection API: Accurate anonymity detection identifying VPNs, residential proxies, hosting servers, Tor nodes, CDNs, relays and more.

[<picture><source media="(prefers-color-scheme: dark)" srcset="https://s3.vpndetection.io/vpndetection-public/brand/logo-dark.svg"><img src="https://s3.vpndetection.io/vpndetection-public/brand/logo.svg" alt="VPNDetection" height="40"/></picture>](https://vpndetection.io/?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin)

## License

This project is licensed under the [MIT License](LICENSE).
