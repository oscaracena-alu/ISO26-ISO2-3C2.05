package es.uclm.esi.iso2.c5.cliente.net;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.uclm.esi.iso2.c5.cliente.model.AuthResponse;
import es.uclm.esi.iso2.c5.cliente.model.LoginRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpAuthApiClientTest {

    private HttpServer server;
    private URI endpoint;
    private HttpAuthApiClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort()
                + "/api/v1/auth/login");
        client = new HttpAuthApiClient(endpoint, Duration.ofSeconds(2), Duration.ofSeconds(5));
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsAgreedRequestAndParsesSuccessfulResponse() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        AtomicReference<String> accept = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        respond(exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            accept.set(exchange.getRequestHeaders().getFirst("Accept"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            send(exchange, 200, "{\"token\":\"jwt.token.value\",\"role\":\"DOCTOR\",\"name\":\"Dra. García\"}");
        });

        AuthResponse response = client.login(new LoginRequest("doctor.garcia", "secret123"));

        assertEquals("POST", method.get());
        assertEquals("/api/v1/auth/login", path.get());
        assertTrue(contentType.get().startsWith("application/json"));
        assertTrue(accept.get().startsWith("application/json"));
        assertTrue(body.get().contains("\"username\":\"doctor.garcia\""));
        assertTrue(body.get().contains("\"password\":\"secret123\""));
        assertEquals("jwt.token.value", response.token());
        assertEquals("DOCTOR", response.role());
        assertEquals("Dra. García", response.name());
    }

    @Test
    void mapsUnauthorizedToInvalidCredentials() {
        respond(exchange -> send(exchange, 401, "{\"message\":\"Credenciales incorrectas\"}"));

        AuthException ex = assertThrows(AuthException.class,
                () -> client.login(new LoginRequest("doctor.garcia", "wrong")));

        assertEquals(AuthException.Kind.INVALID_CREDENTIALS, ex.getKind());
        assertEquals(401, ex.getHttpStatus());
        assertEquals("Credenciales incorrectas", ex.getMessage());
    }

    @Test
    void mapsForbiddenToAccountLockedWithDefaultMessage() {
        respond(exchange -> send(exchange, 403, ""));

        AuthException ex = assertThrows(AuthException.class,
                () -> client.login(new LoginRequest("doctor.garcia", "secret123")));

        assertEquals(AuthException.Kind.ACCOUNT_LOCKED, ex.getKind());
        assertEquals(403, ex.getHttpStatus());
        assertTrue(ex.getMessage().contains("bloqueada o inactiva"));
    }

    @Test
    void mapsBadRequestToValidationErrorJoiningFieldMessages() {
        respond(exchange -> send(exchange, 400,
                "{\"message\":\"Error de validación\","
                        + "\"validationErrors\":{"
                        + "\"username\":\"El usuario es obligatorio\","
                        + "\"password\":\"La contraseña es obligatoria\"}}"));

        AuthException ex = assertThrows(AuthException.class,
                () -> client.login(new LoginRequest("", "")));

        assertEquals(AuthException.Kind.VALIDATION_ERROR, ex.getKind());
        assertEquals(400, ex.getHttpStatus());
        assertEquals("El usuario es obligatorio La contraseña es obligatoria", ex.getMessage());
    }

    @Test
    void mapsServerErrorToServerErrorKind() {
        respond(exchange -> send(exchange, 503, "{\"message\":\"Servicio no disponible\"}"));

        AuthException ex = assertThrows(AuthException.class,
                () -> client.login(new LoginRequest("doctor.garcia", "secret123")));

        assertEquals(AuthException.Kind.SERVER_ERROR, ex.getKind());
        assertEquals(503, ex.getHttpStatus());
        assertEquals("Servicio no disponible", ex.getMessage());
    }

    @Test
    void mapsUnexpectedStatusToUnexpectedResponse() {
        respond(exchange -> send(exchange, 418, ""));

        AuthException ex = assertThrows(AuthException.class,
                () -> client.login(new LoginRequest("doctor.garcia", "secret123")));

        assertEquals(AuthException.Kind.UNEXPECTED_RESPONSE, ex.getKind());
        assertEquals(418, ex.getHttpStatus());
        assertTrue(ex.getMessage().contains("418"));
    }

    @Test
    void rejectsEmptySuccessBody() {
        respond(exchange -> send(exchange, 200, ""));

        AuthException ex = assertThrows(AuthException.class,
                () -> client.login(new LoginRequest("doctor.garcia", "secret123")));

        assertEquals(AuthException.Kind.UNEXPECTED_RESPONSE, ex.getKind());
        assertTrue(ex.getMessage().contains("vacía"));
    }

    @Test
    void rejectsMalformedSuccessBody() {
        respond(exchange -> send(exchange, 200, "esto no es json"));

        AuthException ex = assertThrows(AuthException.class,
                () -> client.login(new LoginRequest("doctor.garcia", "secret123")));

        assertEquals(AuthException.Kind.UNEXPECTED_RESPONSE, ex.getKind());
    }

    @Test
    void rejectsSuccessWithoutToken() {
        respond(exchange -> send(exchange, 200, "{\"token\":\"  \",\"role\":\"DOCTOR\"}"));

        AuthException ex = assertThrows(AuthException.class,
                () -> client.login(new LoginRequest("doctor.garcia", "secret123")));

        assertEquals(AuthException.Kind.UNEXPECTED_RESPONSE, ex.getKind());
        assertTrue(ex.getMessage().contains("token"));
    }

    @Test
    void mapsConnectionRefusedToConnectivityError() {
        int port = server.getAddress().getPort();
        server.stop(0);
        server = null;

        HttpAuthApiClient offlineClient = new HttpAuthApiClient(
                URI.create("http://127.0.0.1:" + port + "/api/v1/auth/login"),
                Duration.ofSeconds(1),
                Duration.ofSeconds(2));

        AuthException ex = assertThrows(AuthException.class,
                () -> offlineClient.login(new LoginRequest("doctor.garcia", "secret123")));

        assertEquals(AuthException.Kind.CONNECTIVITY_ERROR, ex.getKind());
    }

    @Test
    void rejectsRelativeEndpoint() {
        assertThrows(IllegalArgumentException.class, () -> new HttpAuthApiClient(
                URI.create("/api/v1/auth/login"),
                Duration.ofSeconds(1),
                Duration.ofSeconds(1)));
    }

    private void respond(ExchangeHandler handler) {
        server.createContext("/api/v1/auth/login", exchange -> {
            try (exchange) {
                handler.handle(exchange);
            }
        });
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        if (bytes.length == 0) {
            exchange.sendResponseHeaders(status, -1);
        } else {
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    @FunctionalInterface
    private interface ExchangeHandler {
        void handle(HttpExchange exchange) throws IOException;
    }
}
