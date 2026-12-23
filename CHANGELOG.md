# Changelog

What each release changed for you, newest first. Each line is a commit's summary, linked to its full description and diff.

## 1.1.0 - 2026-12-23

### Features

- Check a sign-up from inside its form, on the address it is sent from ([`6a3bba1`](https://github.com/vpndetection-io/keycloak-plugin/commit/6a3bba17c859981a64d39a8c11a7e3fdf1cd3a42))
  - If your realm checks sign-ups, move the check into the registration form, as step 4 of the README says. In front of the form it checks only the address the form is opened from, so someone could open it at home and send it through Tor.
  - `otp` on a sign-up has the new user set up OTP.

## 1.0.1 - 2026-12-23

### Fixes

- Deny a user who posts past a denial, which let them go on to log in or sign up ([`6916df5`](https://github.com/vpndetection-io/keycloak-plugin/commit/6916df58c87d655282be72ebcca0d890c60b2e3f))
- Record each denial as an `access_denied` event, with the user it stopped ([`148f003`](https://github.com/vpndetection-io/keycloak-plugin/commit/148f0037bbf780b88401134a72b0483c1ce66871))
- Stop counting a denial as a wrong password, which locked users out before Keycloak 26.6 ([`6916df5`](https://github.com/vpndetection-io/keycloak-plugin/commit/6916df58c87d655282be72ebcca0d890c60b2e3f))

## 1.0.0 - 2026-12-16

### Features

- Deny a login or a sign-up through a VPN, a proxy or Tor, or require OTP for it, in Keycloak ([`5f91652`](https://github.com/vpndetection-io/keycloak-plugin/commit/5f91652f263b409e5cc2bc54dde0e1c10d705dda))
