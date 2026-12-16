package io.vpndetection.keycloak;

import java.util.ArrayList;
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
        List<ProviderConfigProperty> properties = new ArrayList<>();
        ProviderConfigProperty key = new ProviderConfigProperty(Settings.API_KEY, "API key",
                "Your VPNDetection API key, from app.vpndetection.io/api/keys: a free key, with no card. Without one, "
                        + "the VPN check answers on some lookups only.",
                ProviderConfigProperty.PASSWORD, null);
        key.setSecret(true);
        properties.add(key);
        for (Judge.Signal signal : Judge.Signal.values()) {
            ProviderConfigProperty action = new ProviderConfigProperty(Settings.actionKey(signal),
                    "Through " + signal.label,
                    "What happens to a login or a sign-up through " + signal.label + ". 'otp' marks it for the "
                            + "'VPNDetection: Signal Requires OTP' condition, which runs OTP in a conditional "
                            + "sub-flow. A signal your key's answers don't cover changes nothing.",
                    ProviderConfigProperty.LIST_TYPE, Judge.DEFAULTS.get(signal).name().toLowerCase());
            action.setOptions(List.of("allow", "otp", "deny"));
            properties.add(action);
        }
        properties.add(new ProviderConfigProperty(Settings.DENY_MESSAGE, "Denial message",
                "What a denied user sees; {signal} names what they came through.",
                ProviderConfigProperty.STRING_TYPE, Settings.DEFAULT_DENY_MESSAGE));
        properties.add(new ProviderConfigProperty(Settings.CACHE_MINUTES, "Cache minutes",
                "How long an address's answer is reused on this node; 0 looks up every time.",
                ProviderConfigProperty.STRING_TYPE, "60"));
        return properties;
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
