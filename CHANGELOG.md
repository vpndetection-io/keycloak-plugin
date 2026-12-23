# Changelog

What each release changed for you, newest first. Each line is a commit's summary, linked to its full description and diff.

## 1.0.1 - 2026-12-23

### Fixes

- Deny a user who posts past a denial, which let them go on to log in or sign up ([`6916df5`](https://github.com/vpndetection-io/keycloak-plugin/commit/6916df58c87d655282be72ebcca0d890c60b2e3f))
- Record each denial as an `access_denied` event, with the user it stopped ([`148f003`](https://github.com/vpndetection-io/keycloak-plugin/commit/148f0037bbf780b88401134a72b0483c1ce66871))
- Stop counting a denial as a wrong password, which locked users out before Keycloak 26.6 ([`6916df5`](https://github.com/vpndetection-io/keycloak-plugin/commit/6916df58c87d655282be72ebcca0d890c60b2e3f))

## 1.0.0 - 2026-12-16

### Features

- Deny a login or a sign-up through a VPN, a proxy or Tor, or require OTP for it, in Keycloak ([`5f91652`](https://github.com/vpndetection-io/keycloak-plugin/commit/5f91652f263b409e5cc2bc54dde0e1c10d705dda))
