package io.vpndetection.keycloak;

import jakarta.ws.rs.core.Response;

import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.Authenticator;
import org.keycloak.events.Errors;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;

/**
 * Looks up the address a login comes from and denies it, marks it for OTP, or lets it through, by the action the realm
 * set for each signal it raises. In front of a sign-up form it judges the address the form is opened from alone, so a
 * sign-up has {@link VPNDetectionSignUpCheck}.
 */
final class VPNDetectionAuthenticator implements Authenticator {
    static final String OTP_NOTE = "vpndetection.otp";

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        Settings settings = Settings.from(context.getAuthenticatorConfig());
        Judge.Verdict verdict = Check.run(settings, context.getConnection(), context.getEvent());
        switch (verdict.action()) {
            case DENY -> {
                Response page = context.form().setError(settings.denial(verdict.because()))
                        .createErrorPage(Response.Status.FORBIDDEN);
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
