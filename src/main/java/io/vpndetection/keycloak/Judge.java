package io.vpndetection.keycloak;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import io.vpndetection.Result;

/**
 * What a login or a sign-up from one address gets: for each signal the answer raises, the action the realm set for
 * it, and the strongest of those wins (deny, then OTP, then allow). A flag the key's plan doesn't answer is unknown,
 * never false, and raises nothing; a private or reserved address raises nothing.
 */
final class Judge {
    enum Action { ALLOW, OTP, DENY }

    enum Signal {
        VPN("vpn", "a VPN", r -> any(r.isVpn())),
        PROXY("proxy", "a proxy", r -> any(r.isResproxy(), r.isDcproxy(), r.isIspproxy(), r.isMobproxy(), r.isPubproxy())),
        TOR("tor", "Tor", r -> any(r.isTor())),
        RELAY("relay", "a privacy relay", r -> any(r.isRelay())),
        HOSTING("hosting", "a hosting network", r -> any(r.isHosting()));

        final String key;
        final String label;
        private final Function<Result, Boolean> raisedBy;

        Signal(String key, String label, Function<Result, Boolean> raisedBy) {
            this.key = key;
            this.label = label;
            this.raisedBy = raisedBy;
        }
    }

    record Verdict(Action action, Signal because, List<Signal> raised) {
        String raisedKeys() {
            return String.join(",", raised.stream().map(signal -> signal.key).toList());
        }
    }

    static final Map<Signal, Action> DEFAULTS = new EnumMap<>(Map.of(
            Signal.VPN, Action.ALLOW,
            Signal.PROXY, Action.ALLOW,
            Signal.TOR, Action.DENY,
            Signal.RELAY, Action.ALLOW,
            Signal.HOSTING, Action.ALLOW));

    private Judge() {
    }

    static Verdict judge(Result result, Map<Signal, Action> actions) {
        List<Signal> raised = new ArrayList<>();
        if (!result.isBogon()) {
            for (Signal signal : Signal.values()) {
                if (Boolean.TRUE.equals(signal.raisedBy.apply(result))) {
                    raised.add(signal);
                }
            }
        }
        Action strongest = Action.ALLOW;
        Signal because = null;
        for (Signal signal : raised) {
            Action action = actions.getOrDefault(signal, DEFAULTS.get(signal));
            if (action.ordinal() > strongest.ordinal()) {
                strongest = action;
                because = signal;
            }
        }
        return new Verdict(strongest, because, List.copyOf(raised));
    }

    @SafeVarargs
    private static Boolean any(Optional<Boolean>... flags) {
        for (Optional<Boolean> flag : flags) {
            if (flag.orElse(false)) {
                return true;
            }
        }
        return false;
    }
}
