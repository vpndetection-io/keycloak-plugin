package io.vpndetection.keycloak;

import java.util.ArrayList;
import java.util.List;

import org.keycloak.provider.ProviderConfigProperty;

/** The settings the admin console shows for a step: the same ones for a login and a sign-up, in each one's words. */
final class SettingsForm {
    private SettingsForm() {
    }

    /** {@code what} is what the step checks, such as "a sign-up", and {@code otp} what 'otp' does to one. */
    static List<ProviderConfigProperty> properties(String what, String otp) {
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
                    "What happens to " + what + " through " + signal.label + ". 'otp' " + otp + ". A signal your "
                            + "key's answers don't cover changes nothing.",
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
}
