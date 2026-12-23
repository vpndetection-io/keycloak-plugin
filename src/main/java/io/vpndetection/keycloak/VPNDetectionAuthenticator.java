package io.vpndetection.keycloak;

import jakarta.ws.rs.core.Response;

import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.Authenticator;
import org.keycloak.events.Errors;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;

import io.vpndetection.Result;
import io.vpndetection.VPNDetectionException;

/**
 * Looks up the address a login or a sign-up comes from and denies it, marks it for OTP, or lets it through, by the
 * action the realm set for each signal it raises. The verdict goes on the login event as details. Any failure of
 * the lookup lets the user through: a lookup never locks anyone out.
 */
final class VPNDetectionAuthenticator implements Authenticator {
    static final String OTP_NOTE = "vpndetection.otp";

    private static final Logger LOG = Logger.getLogger(VPNDetectionAuthenticator.class);

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        Settings settings = Settings.from(context.getAuthenticatorConfig());
        // Keycloak's own view of the client: behind a reverse proxy, its proxy-headers and proxy-trusted-addresses
        // options make this the address the proxy forwarded, and without them it never passes the header on.
        String address = context.getConnection().getRemoteAddr();

        Judge.Verdict verdict;
        try {
            Result result = Lookups.client(settings).lookup(address);
            verdict = Judge.judge(result, settings.actions());
        } catch (VPNDetectionException e) {
            LOG.warnf("VPNDetection lookup failed (%s), so the user goes through", e.kind());
            context.getEvent().detail("vpndetection_error", e.kind().name().toLowerCase());
            context.success();
            return;
        } catch (RuntimeException e) {
            LOG.warnf("VPNDetection lookup failed (%s), so the user goes through", e.getClass().getSimpleName());
            context.success();
            return;
        }

        context.getEvent()
                .detail("vpndetection_signals", verdict.raisedKeys())
                .detail("vpndetection_action", verdict.action().name().toLowerCase());
        switch (verdict.action()) {
            case DENY -> {
                String message = settings.denyMessage().replace("{signal}", verdict.because().label);
                Response page = context.form().setError(message).createErrorPage(Response.Status.FORBIDDEN);
                // Keycloak records nothing for a challenge, so a denial becomes an event here or nowhere.
                context.getEvent().user(context.getUser()).error(Errors.ACCESS_DENIED);
                // Never failureChallenge: before 26.6, Keycloak's brute force detection takes that for a wrong
                // password, and locks out a user whose password was right.
                context.forceChallenge(page);
            }
            case OTP -> {
                context.getAuthenticationSession().setAuthNote(OTP_NOTE, "true");
                context.success();
            }
            default -> context.success();
        }
    }

    /** A request posted back to this step, which has no form of its own: only a denied user can send one. */
    @Override
    public void action(AuthenticationFlowContext context) {
        authenticate(context);
    }

    @Override
    public boolean requiresUser() {
        return false;
    }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) {
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {
    }

    @Override
    public void close() {
    }
}
