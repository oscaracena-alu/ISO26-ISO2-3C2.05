package es.uclm.esi.iso2.c5.cliente.net;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.PrescriptionCreateRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.PrescriptionResponseDTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpPrescriptionApiClientTest {

    private static final String TEST_TOKEN = "jwt.doctor.token.test";
    private HttpServer server;
    private AppConfig config;
    private HttpPrescriptionApiClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        URI baseUri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        config = new AppConfig(baseUri, Duration.ofSeconds(2), Duration.ofSeconds(5));
        client = new HttpPrescriptionApiClient(config);
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("TC-DSK-06: 201 Created envía Bearer, serializa petición y deserializa respuesta")
    void createPrescriptionReturnsResponseOn201() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> auth = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        respond("/api/v1/prescriptions", exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            send(exchange, 201, """
                    {
                      "id": 77,
                      "patientId": 101,
                      "doctorId": 12,
                      "testTypeId": 3,
                      "priority": "URGENT",
                      "status": "PENDING_APPOINTMENT",
                      "clinicalData": "Dolor torácico agudo con disnea",
                      "medicalJustification": "Descartar patología cardiopulmonar",
                      "observations": "Ninguna",
                      "createdAt": "2026-12-04T10:15:30"
                    }
                    """);
        });

        PrescriptionCreateRequestDTO request = new PrescriptionCreateRequestDTO(
                101L, 3L, "URGENT",
                "Dolor torácico agudo con disnea",
                "Descartar patología cardiopulmonar",
                "Ninguna");

        PrescriptionResponseDTO response = client.createPrescription(request, TEST_TOKEN);

        assertAll(
                () -> assertEquals("POST", method.get()),
                () -> assertEquals("/api/v1/prescriptions", path.get()),
                () -> assertEquals("Bearer " + TEST_TOKEN, auth.get()),
                () -> assertTrue(contentType.get().startsWith("application/json")),
                () -> assertTrue(body.get().contains("\"patientId\":101")),
                () -> assertTrue(body.get().contains("\"testTypeId\":3")),
                () -> assertTrue(body.get().contains("\"priority\":\"URGENT\"")),
                () -> assertNotNull(response),
                () -> assertEquals(77L, response.id()),
                () -> assertEquals(101L, response.patientId()),
                () -> assertEquals(12L, response.doctorId()),
                () -> assertEquals(3L, response.testTypeId()),
                () -> assertEquals("URGENT", response.priority()),
                () -> assertEquals("PENDING_APPOINTMENT", response.status()),
                () -> assertEquals("2026-12-04T10:15:30", response.createdAt())
        );
    }

    @Test
    @DisplayName("TC-DSK-07: errores 400 y 401 se mapean a PrescriptionApiException con status")
    void maps400And401Errors() {
        respond("/api/v1/prescriptions", exchange -> send(exchange, 400, "{\"message\":\"Datos inválidos\"}"));
        PrescriptionApiException badRequest = assertThrows(PrescriptionApiException.class,
                () -> client.createPrescription(validRequest(), TEST_TOKEN));
        assertAll(
                () -> assertEquals(PrescriptionApiException.Kind.VALIDATION_ERROR, badRequest.kind()),
                () -> assertEquals(400, badRequest.statusCode()),
                () -> assertTrue(badRequest.getMessage().contains("Datos inválidos"))
        );

        server.removeContext("/api/v1/prescriptions");
        respond("/api/v1/prescriptions", exchange -> send(exchange, 401, "{\"message\":\"Token expirado\"}"));
        PrescriptionApiException unauthorized = assertThrows(PrescriptionApiException.class,
                () -> client.createPrescription(validRequest(), TEST_TOKEN));
        assertAll(
                () -> assertEquals(PrescriptionApiException.Kind.UNAUTHORIZED, unauthorized.kind()),
                () -> assertEquals(401, unauthorized.statusCode()),
                () -> assertTrue(unauthorized.getMessage().contains("Token expirado"))
        );
    }

    @Test
    @DisplayName("Mapea 403, 404, 500 y respuestas inesperadas")
    void mapsOtherHttpErrors() throws IOException {
        assertMappedError(403, "{\"message\":\"Sin permisos\"}", PrescriptionApiException.Kind.FORBIDDEN);
        assertMappedError(404, "{\"message\":\"No encontrado\"}", PrescriptionApiException.Kind.NOT_FOUND);
        assertMappedError(500, "{\"message\":\"Fallo interno\"}", PrescriptionApiException.Kind.SERVER_ERROR);
        assertMappedError(418, "{\"message\":\"Tetera\"}", PrescriptionApiException.Kind.UNEXPECTED_RESPONSE);
    }

    @Test
    @DisplayName("JSON inválido en 201 se reporta como UNEXPECTED_RESPONSE")
    void invalidJsonOnSuccessIsUnexpectedResponse() {
        respond("/api/v1/prescriptions", exchange -> send(exchange, 201, "no-json"));
        PrescriptionApiException ex = assertThrows(PrescriptionApiException.class,
                () -> client.createPrescription(validRequest(), TEST_TOKEN));
        assertAll(
                () -> assertEquals(PrescriptionApiException.Kind.UNEXPECTED_RESPONSE, ex.kind()),
                () -> assertEquals(201, ex.statusCode())
        );
    }

    @Test
    @DisplayName("Error de conectividad cuando el servidor no está disponible")
    void connectionRefusedMapsToConnectivityError() {
        int port = server.getAddress().getPort();
        server.stop(0);
        server = null;

        AppConfig offlineConfig = new AppConfig(
                URI.create("http://127.0.0.1:" + port),
                Duration.ofSeconds(1), Duration.ofSeconds(1));
        HttpPrescriptionApiClient offlineClient = new HttpPrescriptionApiClient(offlineConfig);

        PrescriptionApiException ex = assertThrows(PrescriptionApiException.class,
                () -> offlineClient.createPrescription(validRequest(), TEST_TOKEN));
        assertEquals(PrescriptionApiException.Kind.CONNECTIVITY_ERROR, ex.kind());
    }

    @Test
    @DisplayName("Request nulo lanza NullPointerException")
    void createRejectsNullRequest() {
        assertThrows(NullPointerException.class, () -> client.createPrescription(null, TEST_TOKEN));
    }

    @Test
    @DisplayName("Sin token no envía cabecera Authorization")
    void createWithoutTokenOmitsAuthorization() throws Exception {
        AtomicReference<String> auth = new AtomicReference<>("present");
        respond("/api/v1/prescriptions", exchange -> {
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            send(exchange, 201, minimalResponseJson());
        });

        client.createPrescription(validRequest(), "   ");
        assertNull(auth.get());
    }

    @Test
    @DisplayName("Mensajes por defecto y metadatos de PrescriptionApiException")
    void exceptionDefaultsAndMetadata() {
        PrescriptionApiException simple = new PrescriptionApiException(
                PrescriptionApiException.Kind.CONNECTIVITY_ERROR, "Sin red");
        PrescriptionApiException withCause = new PrescriptionApiException(
                PrescriptionApiException.Kind.CONNECTIVITY_ERROR, "Sin red", new IOException("x"));
        PrescriptionApiException withServer = new PrescriptionApiException(
                PrescriptionApiException.Kind.NOT_FOUND, 404, "No existe");
        PrescriptionApiException defaultMsg = new PrescriptionApiException(
                PrescriptionApiException.Kind.FORBIDDEN, 403, (String) null);

        assertAll(
                () -> assertEquals(0, simple.statusCode()),
                () -> assertNull(simple.serverMessage()),
                () -> assertNotNull(withCause.getCause()),
                () -> assertEquals("No existe", withServer.getMessage()),
                () -> assertTrue(defaultMsg.getMessage().contains("HTTP 403")),
                () -> assertThrows(NullPointerException.class,
                        () -> new PrescriptionApiException(null, "msg"))
        );
    }

    private void assertMappedError(int status, String body, PrescriptionApiException.Kind kind) throws IOException {
        HttpServer localServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        localServer.start();
        try {
            localServer.createContext("/api/v1/prescriptions", exchange -> {
                try (exchange) {
                    send(exchange, status, body);
                }
            });
            HttpPrescriptionApiClient c = new HttpPrescriptionApiClient(new AppConfig(
                    URI.create("http://127.0.0.1:" + localServer.getAddress().getPort()),
                    Duration.ofSeconds(2), Duration.ofSeconds(5)));
            PrescriptionApiException ex = assertThrows(PrescriptionApiException.class,
                    () -> c.createPrescription(validRequest(), TEST_TOKEN));
            assertAll(
                    () -> assertEquals(kind, ex.kind()),
                    () -> assertEquals(status, ex.statusCode())
            );
        } finally {
            localServer.stop(0);
        }
    }

    private static PrescriptionCreateRequestDTO validRequest() {
        return new PrescriptionCreateRequestDTO(101L, 3L, "URGENT",
                "Datos clínicos válidos", "Justificación médica válida", "Obs");
    }

    private static String minimalResponseJson() {
        return """
                {"id":1,"patientId":101,"doctorId":12,"testTypeId":3,"priority":"URGENT","status":"PENDING_APPOINTMENT","clinicalData":"c","medicalJustification":"j","observations":"","createdAt":"2026-12-04T10:15:30"}
                """;
    }

    private void respond(String path, ExchangeHandler handler) {
        server.createContext(path, exchange -> {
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
