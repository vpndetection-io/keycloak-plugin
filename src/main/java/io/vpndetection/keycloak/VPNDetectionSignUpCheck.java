package io.vpndetection.keycloak;

import java.util.List;

import org.keycloak.Config;
import org.keycloak.authentication.FormAction;
import org.keycloak.authentication.FormActionFactory;
import org.keycloak.authentication.FormContext;
import org.keycloak.authentication.ValidationContext;
import org.keycloak.events.Errors;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.AuthenticationExecutionModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.FormMessage;
import org.keycloak.provider.ProviderConfigProperty;

/**
 * The step in a sign-up form, which judges the address the form is sent from, as Keycloak's own reCAPTCHA step does its
 * token. A step in front of the form judges the address it's opened from, and Keycloak doesn't ask it again.
 */
public final class VPNDetectionSignUpCheck implements FormAction, FormActionFactory {
    public static final String ID = "vpndetection-signup-check";

    private static final AuthenticationExecutionModel.Requirement[] CHOICES = {
        AuthenticationExecutionModel.Requirement.REQUIRED, AuthenticationExecutionModel.Requirement.DISABLED,
    };

    @Override
    public void validate(ValidationContext context) {
        Settings settings = Settings.from(context.getAuthenticatorConfig());
        Judge.Verdict verdict = Check.run(settings, context.getConnection(), context.getEvent());
        context.getAuthenticationSession().removeAuthNote(VPNDetectionAuthenticator.OTP_NOTE);
        if (verdict.action() == Judge.Action.DENY) {
            context.error(Errors.ACCESS_DENIED);
            context.excludeOtherErrors();
            context.validationError(context.getHttpRequest().getDecodedFormParameters(),
                    List.of(new FormMessage(null, settings.denial(verdict.because()))));
            return;
        }
        if (verdict.action() == Judge.Action.OTP) {
            context.getAuthenticationSession().setAuthNote(VPNDetectionAuthenticator.OTP_NOTE, "true");
        }
        context.success();
    }

    @Override
    public void success(FormContext context) {
        if (!"true".equals(context.getAuthenticationSession().getAuthNote(VPNDetectionAuthenticator.OTP_NOTE))) {
            return;
        }
        // The user is made by a step of this form too, which an admin may have put after this one.
        if (context.getUser() != null) {
            context.getUser().addRequiredAction(UserModel.RequiredAction.CONFIGURE_TOTP);
        } else {
            context.getAuthenticationSession().addRequiredAction(UserModel.RequiredAction.CONFIGURE_TOTP);
        }
    }

    @Override
    public void buildPage(FormContext context, LoginFormsProvider form) {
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
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayType() {
        return "VPNDetection: Check the Address";
    }

    @Override
    public String getReferenceCategory() {
        return "vpndetection";
    }

    @Override
    public String getHelpText() {
        return "Looks up the address a sign-up is sent from with VPNDetection, and denies it, has the new user set up "
                + "OTP, or lets it through, by the action set for each signal.";
    }

    @Override
    public boolean isConfigurable() {
        return true;
    }

    @Override
    public AuthenticationExecutionModel.Requirement[] getRequirementChoices() {
        return CHOICES;
    }

    @Override
    public boolean isUserSetupAllowed() {
        return false;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return SettingsForm.properties("a sign-up", "has the new user set up OTP before they go on");
    }

    @Override
    public FormAction create(KeycloakSession session) {
        return this;
    }

    @Override
    public void init(Config.Scope config) {
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }
}
