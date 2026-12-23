package io.vpndetection.keycloak;

import java.util.List;

import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;

public final class VPNDetectionAuthenticatorFactory implements AuthenticatorFactory {
    public static final String ID = "vpndetection-check";

    private static final VPNDetectionAuthenticator SINGLETON = new VPNDetectionAuthenticator();
    private static final AuthenticationExecutionModel.Requirement[] CHOICES = {
        AuthenticationExecutionModel.Requirement.REQUIRED, AuthenticationExecutionModel.Requirement.DISABLED,
    };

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
        return "Looks up the address a login or a sign-up comes from with VPNDetection, and denies it, requires OTP "
                + "for it, or lets it through, by the action set for each signal.";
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
        return SettingsForm.properties("a login or a sign-up", "marks it for the 'VPNDetection: Signal Requires OTP' "
                + "condition, which runs OTP in a conditional sub-flow");
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return SINGLETON;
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
