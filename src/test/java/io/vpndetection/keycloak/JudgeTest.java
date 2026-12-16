package io.vpndetection.keycloak;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import io.vpndetection.VPNDetection;

/** The SDK against a stand-in for VPNDetection's API, so each verdict comes from an answer as the API serves it.
 * Public addresses: the SDK answers a private or documentation one itself, as a bogon. */
class JudgeTest {
    private static final Map<String, String> ANSWERS = Map.of(
            "/8.8.8.8", "{\"ip\":\"8.8.8.8\",\"is_bogon\":false,\"is_vpn\":false,\"is_tor\":false,"
                    + "\"is_relay\":false,\"is_hosting\":false,\"is_resproxy\":false,\"is_dcproxy\":false}",
            "/185.220.101.1", "{\"ip\":\"185.220.101.1\",\"is_bogon\":false,\"is_vpn\":true,\"is_tor\":true,"
                    + "\"is_relay\":false,\"is_hosting\":true}",
            "/45.83.91.1", "{\"ip\":\"45.83.91.1\",\"is_bogon\":false,\"is_vpn\":false,\"is_tor\":false,"
                    + "\"is_relay\":false,\"is_hosting\":false,\"is_ispproxy\":true}",
            "/185.65.134.1", "{\"ip\":\"185.65.134.1\",\"is_bogon\":false,\"is_vpn\":true,\"is_tor\":false,\"is_relay\":false}");

    private static final List<String> USER_AGENTS = new CopyOnWriteArrayList<>();
    private static HttpServer server;
    private static VPNDetection client;

    @BeforeAll
    static void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            USER_AGENTS.add(exchange.getRequestHeaders().getFirst("User-Agent"));
            String body = ANSWERS.getOrDefault(exchange.getRequestURI().getPath(), "{\"error\":\"not found\"}");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(ANSWERS.containsKey(exchange.getRequestURI().getPath()) ? 200 : 404, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        System.setProperty(Lookups.API_URL_PROPERTY, "http://127.0.0.1:" + server.getAddress().getPort());
        client = Lookups.client(new Settings(null, Judge.DEFAULTS, Settings.DEFAULT_DENY_MESSAGE,
                Duration.ZERO));
    }

    @AfterAll
    static void stop() {
        server.stop(0);
        System.clearProperty(Lookups.API_URL_PROPERTY);
    }

    @Test
    void aCleanAddressGoesThrough() {
        Judge.Verdict verdict = Judge.judge(client.lookup("8.8.8.8"), Judge.DEFAULTS);
        assertEquals(Judge.Action.ALLOW, verdict.action());
        assertEquals("", verdict.raisedKeys());
    }

    @Test
    void torIsDeniedByDefaultAndTheStrongestActionWins() {
        Judge.Verdict verdict = Judge.judge(client.lookup("185.220.101.1"), Judge.DEFAULTS);
        assertEquals(Judge.Action.DENY, verdict.action());
        assertEquals(Judge.Signal.TOR, verdict.because());
        assertEquals("vpn,tor,hosting", verdict.raisedKeys());
    }

    @Test
    void anyKindOfProxyIsAProxy() {
        Map<Judge.Signal, Judge.Action> actions = new EnumMap<>(Judge.DEFAULTS);
        actions.put(Judge.Signal.PROXY, Judge.Action.OTP);
        Judge.Verdict verdict = Judge.judge(client.lookup("45.83.91.1"), actions);
        assertEquals(Judge.Action.OTP, verdict.action());
        assertEquals(Judge.Signal.PROXY, verdict.because());
    }

    @Test
    void aSignalTheKeyDoesNotAnswerRaisesNothing() {
        Map<Judge.Signal, Judge.Action> actions = new EnumMap<>(Judge.DEFAULTS);
        actions.put(Judge.Signal.HOSTING, Judge.Action.DENY);
        actions.put(Judge.Signal.PROXY, Judge.Action.DENY);
        Judge.Verdict verdict = Judge.judge(client.lookup("185.65.134.1"), actions);
        assertEquals(Judge.Action.ALLOW, verdict.action());
        assertEquals("vpn", verdict.raisedKeys());
    }

    @Test
    void theExtensionNamesItselfFirstInTheUserAgent() {
        client.lookup("8.8.8.8");
        assertTrue(USER_AGENTS.get(USER_AGENTS.size() - 1).startsWith("vpndetection-keycloak/"),
                USER_AGENTS.get(USER_AGENTS.size() - 1));
    }
}
