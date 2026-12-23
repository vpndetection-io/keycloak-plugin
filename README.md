# [<img src="https://s3.vpndetection.io/vpndetection-public/brand/mark.svg" alt="VPNDetection" height="28"/>](https://vpndetection.io/?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin) VPNDetection for Keycloak

[![Maven Central](https://img.shields.io/maven-central/v/io.vpndetection/vpndetection-keycloak)](https://central.sonatype.com/artifact/io.vpndetection/vpndetection-keycloak)
[![license](https://img.shields.io/github/license/vpndetection-io/keycloak-plugin)](LICENSE)

Make Keycloak ask for a one-time code, or say no, when someone signs in through a VPN, a proxy or Tor: one jar and one step in a flow. The step looks the person's IP address up with [VPNDetection](https://vpndetection.io/?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin), and sign-ups have a step like it.

## Getting Started

Somebody types the right password through Tor, and in place of your app they get:

> Access through Tor isn't allowed here. Try again without it.

Keycloak's log has the reason (shortened here):

```text
type="LOGIN_ERROR", ipAddress="109.70.100.1", error="access_denied", vpndetection_action="deny", vpndetection_signals="tor", username="bob"
```

To get there, on Keycloak 26:

1. Download `vpndetection-keycloak-<version>.jar` from the [latest release](https://github.com/vpndetection-io/keycloak-plugin/releases/latest), or `io.vpndetection:vpndetection-keycloak` from Maven Central, into Keycloak's `providers/` folder. Restart it, after `bin/kc.sh build` if your server is an optimized one.
2. Make a free key, with no card, at [app.vpndetection.io/api/keys](https://app.vpndetection.io/api/keys?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin).
3. In the admin console, open **Authentication**, then the **browser** flow, and choose **Action** > **Duplicate**. Go back to the list and open your copy, since the page goes on showing the original.
4. Press **+** on the copy's **forms** sub-flow (your name for the copy stands in front of it), choose **Add execution**, and pick **VPNDetection: Check the Address**. Drag it to sit right under **Username Password Form** and set it to **Required**.
5. Open the step's settings, the gear on its row. Type any **Alias**, which Keycloak insists on, paste the key and save.
6. Choose **Action** > **Bind flow** and bind the copy as the browser flow.

Tor is now denied and everyone else gets in as before.

## Make sure it sees the person and not your proxy

Behind a reverse proxy, start Keycloak with both of these, the second naming your proxies:

```bash
bin/kc.sh start --proxy-headers xforwarded --proxy-trusted-addresses 10.0.0.0/8
```

Then have the proxy replace `X-Forwarded-For`, never add to it. Keycloak believes the left end of that header, and behind a proxy that adds, the left end is whatever the visitor sent, so somebody on Tor can hand you a clean address. In nginx the line is `proxy_set_header X-Forwarded-For $remote_addr;`, and [the docs](https://docs.vpndetection.io/get-started/visitor-address?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin) have other proxies and CDNs. The `ipAddress` on each event is the address that was judged. When it is a private one of your own, nobody is checked, and the options above are missing or don't name that proxy.

## Ask for a code

Each kind of address has its own action: `allow`, `otp` or `deny`. For `otp` to do anything at a login, press **+** on **forms** again, choose **Add sub-flow**, and drag it to sit right under the check. Set it to **Conditional**, and put **VPNDetection: Signal Requires OTP** and **OTP Form** in it, in that order, both **Required**. Both are under **Add execution**, the first one too, though it is a condition.

**A code stops a thief only on an account that already has one.** Someone with none is asked to set it up there and then, whoever they are. Have people enroll first (under **Authentication** > **Required actions**, set **Configure OTP** as a default action, and new users do), or choose `deny`.

People who do have a code are asked for it twice, by your sub-flow and by Keycloak's own **Browser - Conditional 2FA**, and the same code won't pass a second time. To ask once, press **+** > **Add condition** on Keycloak's sub-flow, pick **Condition - sub-flow executed**, and set it to **Required**, its **Flow name** to your sub-flow's and its **Check result** to `not-executed`. Keycloak has that condition from 26.1.

## Check sign-ups where they are sent

Duplicate the **registration** flow, add the step of the same name inside its form, right after **Registration User Profile Creation**, and set it to **Required**. It has settings of its own, the key included. Bind the copy as the registration flow. Here `otp` has the new user set up a code before they go on.

It belongs inside the form. A step in front of it judges the address that opens the page, so somebody could open it at home and send it through Tor.

## Choose an action for each

| Through | At first | Worth knowing |
| --- | --- | --- |
| Tor | `deny` | `otp` is the softer choice where some of your people use it |
| a VPN | `allow` | many work from one, so `otp` before `deny` |
| a proxy | `allow` | takes [a paid plan](https://vpndetection.io/pricing?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin) that answers it, and `otp` rather than `deny` |
| a privacy relay | `allow` | iPhone users and people at the office: leave it |
| a hosting network | `allow` | as for a proxy, and a poor reason to `deny` anybody |

An action on something your key's answers leave out does nothing. When one address is several of these, the strongest action wins, and `allow` for a relay doesn't protect the person behind it. Many relay addresses are also on a hosting network and some are also in a proxy network, so `deny` on either of those turns iPhone users away.

The step has two more settings. **Denial message** is what a denied person reads, with `{signal}` standing for what they came through. **Cache minutes** is how long each Keycloak node remembers an answer: an hour at first, and `0` to look up every time.

## Sign-ins it doesn't see

- **A session that is still open.** The browser flow lets its cookie in before the check, so an address is judged when somebody signs in and not after.
- **Google, or any other identity provider.** Make a flow with the check alone, and choose it as that provider's **Post login flow**.
- **A password sent straight to the token endpoint.** Turn off **Direct access grants** on clients that don't need it.

## When no answer comes

After 3 seconds, or on any error, the person goes through, since a lookup should never lock everyone out. The log then says `VPNDetection lookup failed (QUOTA_EXCEEDED), so the user goes through`, or names another reason, and the event has it as `vpndetection_error`. Have something watch for that line. With a wrong key it is the one sign that nobody is being checked.

## Read the verdict later

`vpndetection_signals` (such as `vpn,hosting`) and `vpndetection_action` are on the event of each login and sign-up the check judged. An address that is none of the five has the action alone. A login that went on to ask for a code has neither, since Keycloak writes that event in a later request. And a denied sign-up whose form had another mistake shows that mistake as its error, so go by `vpndetection_action`. Keycloak's log has only the denied ones. For the rest, turn on saving events under **Realm settings** > **Events**, and read them in the admin console.

## What it sends

The address, with your key, to `https://api.vpndetection.io`, naming `vpndetection-keycloak/<version>` as the caller. Nothing about the user leaves Keycloak ([privacy policy](https://vpndetection.io/privacy?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin)). Write to support@vpndetection.io about anything here.

## Development

Build with `mvn package`, on Java 17 or newer, which also runs the unit tests. Then `scripts/e2e.sh [<keycloak version>]` tries the jar in Keycloak's own Docker image, signing in and up from a clean address, a Tor node and a VPN, with a stand-in for our API.

## Other Libraries

There are official VPNDetection client libraries available for many languages including PHP, Python, Go, Java, and Ruby. See our GitHub at https://github.com/vpndetection-io for more.

## About VPNDetection

VPN Detection API: Accurate anonymity detection identifying VPNs, residential proxies, hosting servers, Tor nodes, CDNs, relays and more.

[<picture><source media="(prefers-color-scheme: dark)" srcset="https://s3.vpndetection.io/vpndetection-public/brand/logo-dark.svg"><img src="https://s3.vpndetection.io/vpndetection-public/brand/logo.svg" alt="VPNDetection" height="40"/></picture>](https://vpndetection.io/?utm_source=readme&utm_medium=referral&utm_campaign=keycloak-plugin)

## License

This project is licensed under the [MIT License](LICENSE).
