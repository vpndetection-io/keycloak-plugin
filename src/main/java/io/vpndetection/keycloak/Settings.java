package io.vpndetection.keycloak;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

import org.keycloak.models.AuthenticatorConfigModel;

/** One execution's configuration, as the realm's admin set it, with a default for every blank. */
record Settings(String apiKey, Map<Judge.Signal, Judge.Action> actions, String denyMessage, Duration cacheTtl) {

    static final String API_KEY = "api_key";
    static final String DENY_MESSAGE = "deny_message";
    static final String CACHE_MINUTES = "cache_minutes";
    static final String DEFAULT_DENY_MESSAGE = "Access through {signal} isn't allowed here. Try again without it.";

    static String actionKey(Judge.Signal signal) {
        return signal.key + "_action";
    }

    static Settings from(AuthenticatorConfigModel model) {
        Map<String, String> config = model == null || model.getConfig() == null ? Map.of() : model.getConfig();
        String key = blankToNull(config.get(API_KEY));
        Map<Judge.Signal, Judge.Action> actions = new EnumMap<>(Judge.DEFAULTS);
        for (Judge.Signal signal : Judge.Signal.values()) {
            String value = blankToNull(config.get(actionKey(signal)));
            if (value != null) {
                try {
                    actions.put(signal, Judge.Action.valueOf(value.toUpperCase()));
                } catch (IllegalArgumentException ignored) {
                    // An unknown value keeps the default, never blocks a login.
                }
            }
        }
        String message = blankToNull(config.get(DENY_MESSAGE));
        long minutes = 60;
        try {
            String raw = blankToNull(config.get(CACHE_MINUTES));
            if (raw != null) {
                minutes = Math.max(0, Long.parseLong(raw.trim()));
            }
        } catch (NumberFormatException ignored) {
            // Keeps the hour.
        }
        return new Settings(key, actions, message == null ? DEFAULT_DENY_MESSAGE : message, Duration.ofMinutes(minutes));
    }

    /** What a user denied for this signal is told. */
    String denial(Judge.Signal signal) {
        return denyMessage.replace("{signal}", signal.label);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
