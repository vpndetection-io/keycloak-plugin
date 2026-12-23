package io.vpndetection.keycloak;

import java.util.List;
import java.util.Locale;

import org.jboss.logging.Logger;
import org.keycloak.common.ClientConnection;
import org.keycloak.events.EventBuilder;

import io.vpndetection.Result;
import io.vpndetection.VPNDetectionException;

/**
 * One address looked up and judged, for the login step and the sign-up step alike. The verdict goes on the event as
 * details. Any failure of the lookup lets the user through: a lookup never locks anyone out.
 */
final class Check {
    private static final Logger LOG = Logger.getLogger(Check.class);
    private static final Judge.Verdict UNCHECKED = new Judge.Verdict(Judge.Action.ALLOW, null, List.of());

    private Check() {
    }

    static Judge.Verdict run(Settings settings, ClientConnection connection, EventBuilder event) {
        Judge.Verdict verdict;
        try {
            // Keycloak's own view of the client: behind a reverse proxy, its proxy-headers and proxy-trusted-addresses
            // options make this the address the proxy forwarded, and without them it never passes the header on.
            Result result = Lookups.client(settings).lookup(connection.getRemoteAddr());
            verdict = Judge.judge(result, settings.actions());
        } catch (VPNDetectionException e) {
            LOG.warnf("VPNDetection lookup failed (%s), so the user goes through", e.kind());
            event.detail("vpndetection_error", e.kind().name().toLowerCase(Locale.ROOT));
            return UNCHECKED;
        } catch (RuntimeException e) {
            LOG.warnf("VPNDetection lookup failed (%s), so the user goes through", e.getClass().getSimpleName());
            return UNCHECKED;
        }
        event.detail("vpndetection_signals", verdict.raisedKeys())
                .detail("vpndetection_action", verdict.action().name().toLowerCase(Locale.ROOT));
        return verdict;
    }
}
