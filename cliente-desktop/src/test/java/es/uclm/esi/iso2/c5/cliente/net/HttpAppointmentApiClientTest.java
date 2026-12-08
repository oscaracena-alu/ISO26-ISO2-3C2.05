package es.uclm.esi.iso2.c5.cliente.net;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentCreateRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;

class HttpAppointmentApiClientTest {

    private static final String TEST_TOKEN = "jwt.admission.token.test";
    private HttpServer server;
    private AppConfig config;
    private HttpAppointmentApiClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        URI baseUri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        config = new AppConfig(baseUri, Duration.ofSeconds(2), Duration.ofSeconds(5));
        client = new HttpAppointmentApiClient(config);
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("TC-DSK-05: 201 Created envía Bearer, serializa petición y deserializa respuesta")
    void assignAppointmentReturnsResponseOn201() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> auth = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        respond("/api/v1/appointments", exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            send(exchange, 201, """
                    {
                      "id": 5001,
                      "prescriptionId": 1001,
                      "patientId": 101,
                      "roomId": 5,
                      "scheduledStart": "2026-12-07T10:30:00",
                      "scheduledEnd": "2026-12-07T10:45:00",
                      "status": "SCHEDULED",
                      "notes": "Paciente requiere acceso en silla de ruedas.",
                      "createdAt": "2026-12-07T07:00:00",
                      "assignedBy": "admission1"
                    }
                    """);
        });

        AppointmentCreateRequestDTO request = new AppointmentCreateRequestDTO(
                1001L, 5L, "2026-12-07T10:30:00",
                "Paciente requiere acceso en silla de ruedas.");

        AppointmentResponseDTO response = client.assignAppointment(request, TEST_TOKEN);

        assertAll(
                () -> assertEquals("POST", method.get()),
                () -> assertEquals("/api/v1/appointments", path.get()),
                () -> assertEquals("Bearer " + TEST_TOKEN, auth.get()),
                () -> assertTrue(contentType.get().startsWith("application/json")),
                () -> assertTrue(body.get().contains("\"prescriptionId\":1001")),
                () -> assertTrue(body.get().contains("\"roomId\":5")),
                () -> assertTrue(body.get().contains("\"scheduledStart\":\"2026-12-07T10:30:00\"")),
                () -> assertNotNull(response),
                () -> assertEquals(5001L, response.id()),
                () -> assertEquals(1001L, response.prescriptionId()),
                () -> assertEquals(101L, response.patientId()),
                () -> assertEquals(5L, response.roomId()),
                () -> assertEquals("2026-12-07T10:30:00", response.scheduledStart()),
                () -> assertEquals("2026-12-07T10:45:00", response.scheduledEnd()),
                () -> assertEquals("SCHEDULED", response.status()),
                () -> assertEquals("admission1", response.assignedBy())
        );
    }

    @Test
    @DisplayName("TC-DSK-06: errores 400 y 409 se mapean con su código HTTP")
    void maps400And409Errors() {
        respond("/api/v1/appointments",
                exchange -> send(exchange, 400, "{\"message\":\"Datos inválidos\"}"));
        AppointmentApiException badRequest = assertThrows(AppointmentApiException.class,
                () -> client.assignAppointment(validRequest(), TEST_TOKEN));
        assertAll(
                () -> assertEquals(AppointmentApiException.Kind.VALIDATION_ERROR, badRequest.kind()),
                () -> assertEquals(400, badRequest.statusCode()),
                () -> assertTrue(badRequest.getMessage().contains("Datos inválidos"))
        );

        server.removeContext("/api/v1/appointments");
        respond("/api/v1/appointments",
                exchange -> send(exchange, 409, "{\"message\":\"Horario solapado\"}"));
        AppointmentApiException conflict = assertThrows(AppointmentApiException.class,
                () -> client.assignAppointment(validRequest(), TEST_TOKEN));
        assertAll(
                () -> assertEquals(AppointmentApiException.Kind.CONFLICT, conflict.kind()),
                () -> assertEquals(409, conflict.statusCode()),
                () -> assertTrue(conflict.getMessage().contains("Horario solapado"))
        );
    }

    @Test
    @DisplayName("Mapea 401, 403, 404, 500 y respuestas inesperadas")
    void mapsOtherHttpErrors() throws IOException {
        assertMappedError(401, "{\"message\":\"Token expirado\"}", AppointmentApiException.Kind.UNAUTHORIZED);
        assertMappedError(403, "{\"message\":\"Sin permisos\"}", AppointmentApiException.Kind.FORBIDDEN);
        assertMappedError(404, "{\"message\":\"No encontrado\"}", AppointmentApiException.Kind.NOT_FOUND);
        assertMappedError(500, "{\"message\":\"Fallo interno\"}", AppointmentApiException.Kind.SERVER_ERROR);
        assertMappedError(418, "{\"message\":\"Tetera\"}", AppointmentApiException.Kind.UNEXPECTED_RESPONSE);
    }

    @Test
    @DisplayName("Extrae errores de validación del cuerpo del servidor")
    void extractsValidationErrors() {
        respond("/api/v1/appointments", exchange -> send(exchange, 400, """
                {"validationErrors":{"scheduledStart":"La fecha debe ser futura","notes":"Notas demasiado largas"}}
                """));

        AppointmentApiException ex = assertThrows(AppointmentApiException.class,
                () -> client.assignAppointment(validRequest(), TEST_TOKEN));

        assertAll(
                () -> assertEquals(AppointmentApiException.Kind.VALIDATION_ERROR, ex.kind()),
                () -> assertTrue(ex.getMessage().contains("La fecha debe ser futura")),
                () -> assertTrue(ex.getMessage().contains("Notas demasiado largas"))
        );
    }

    @Test
    @DisplayName("JSON inválido en 201 se reporta como UNEXPECTED_RESPONSE")
    void invalidJsonOnSuccessIsUnexpectedResponse() {
        respond("/api/v1/appointments", exchange -> send(exchange, 201, "no-json"));
        AppointmentApiException ex = assertThrows(AppointmentApiException.class,
                () -> client.assignAppointment(validRequest(), TEST_TOKEN));
        assertAll(
                () -> assertEquals(AppointmentApiException.Kind.UNEXPECTED_RESPONSE, ex.kind()),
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
        HttpAppointmentApiClient offlineClient = new HttpAppointmentApiClient(offlineConfig);

        AppointmentApiException ex = assertThrows(AppointmentApiException.class,
                () -> offlineClient.assignAppointment(validRequest(), TEST_TOKEN));
        assertEquals(AppointmentApiException.Kind.CONNECTIVITY_ERROR, ex.kind());
    }

    @Test
    @DisplayName("Request nulo lanza NullPointerException")
    void assignRejectsNullRequest() {
        assertThrows(NullPointerException.class, () -> client.assignAppointment(null, TEST_TOKEN));
    }

    @Test
    @DisplayName("Sin token no envía cabecera Authorization")
    void assignWithoutTokenOmitsAuthorization() throws Exception {
        AtomicReference<String> auth = new AtomicReference<>("present");
        respond("/api/v1/appointments", exchange -> {
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            send(exchange, 201, minimalResponseJson());
        });

        client.assignAppointment(validRequest(), "   ");
        assertNull(auth.get());
    }

    @Test
    @DisplayName("Valores nulos de respuesta se normalizan a cadena vacía")
    void normalizesNullResponseFields() throws Exception {
        respond("/api/v1/appointments", exchange -> send(exchange, 201, """
                {"id":1,"prescriptionId":1001,"roomId":5}
                """));

        AppointmentResponseDTO response = client.assignAppointment(validRequest(), TEST_TOKEN);

        assertAll(
                () -> assertEquals("", response.scheduledStart()),
                () -> assertEquals("", response.scheduledEnd()),
                () -> assertEquals("", response.status()),
                () -> assertEquals("", response.notes()),
                () -> assertEquals("", response.createdAt()),
                () -> assertEquals("", response.assignedBy())
        );
    }

    @Test
    @DisplayName("Mensajes por defecto y metadatos de AppointmentApiException")
    void exceptionDefaultsAndMetadata() {
        AppointmentApiException simple = new AppointmentApiException(
                AppointmentApiException.Kind.CONNECTIVITY_ERROR, "Sin red");
        AppointmentApiException withCause = new AppointmentApiException(
                AppointmentApiException.Kind.CONNECTIVITY_ERROR, "Sin red", new IOException("x"));
        AppointmentApiException withServer = new AppointmentApiException(
                AppointmentApiException.Kind.NOT_FOUND, 404, "No existe");
        AppointmentApiException conflict = new AppointmentApiException(
                AppointmentApiException.Kind.CONFLICT, 409, (String) null);

        assertAll(
                () -> assertEquals(0, simple.statusCode()),
                () -> assertNull(simple.serverMessage()),
                () -> assertNotNull(withCause.getCause()),
                () -> assertEquals("No existe", withServer.getMessage()),
                () -> assertTrue(conflict.getMessage().contains("HTTP 409")),
                () -> assertThrows(NullPointerException.class,
                        () -> new AppointmentApiException(null, "msg"))
        );
    }

    private void assertMappedError(int status, String body, AppointmentApiException.Kind kind)
            throws IOException {
        HttpServer localServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        localServer.start();
        try {
            localServer.createContext("/api/v1/appointments", exchange -> {
                try (exchange) {
                    send(exchange, status, body);
                }
            });
            HttpAppointmentApiClient c = new HttpAppointmentApiClient(new AppConfig(
                    URI.create("http://127.0.0.1:" + localServer.getAddress().getPort()),
                    Duration.ofSeconds(2), Duration.ofSeconds(5)));
            AppointmentApiException ex = assertThrows(AppointmentApiException.class,
                    () -> c.assignAppointment(validRequest(), TEST_TOKEN));
            assertAll(
                    () -> assertEquals(kind, ex.kind()),
                    () -> assertEquals(status, ex.statusCode())
            );
        } finally {
            localServer.stop(0);
        }
    }

    private static AppointmentCreateRequestDTO validRequest() {
        return new AppointmentCreateRequestDTO(
                1001L, 5L, "2026-12-07T10:30:00",
                "Paciente requiere acceso en silla de ruedas.");
    }

    private static String minimalResponseJson() {
        return """
                {"id":1,"prescriptionId":1001,"patientId":101,"roomId":5,"scheduledStart":"2026-12-07T10:30:00","scheduledEnd":"2026-12-07T10:45:00","status":"SCHEDULED","notes":"","createdAt":"2026-12-07T07:00:00","assignedBy":"admission1"}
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

    @Test
    @DisplayName("TC-DSK-04: 200 OK en reschedule envía PUT y Bearer y deserializa respuesta")
    void rescheduleAppointmentReturnsResponseOn200() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> auth = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        respond("/api/v1/appointments/5001/reschedule", exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            send(exchange, 200, """
                    {
                      "id": 5001,
                      "prescriptionId": 1001,
                      "patientId": 101,
                      "roomId": 6,
                      "scheduledStart": "2026-12-09T11:00:00",
                      "scheduledEnd": "2026-12-09T11:15:00",
                      "status": "SCHEDULED",
                      "notes": "Paciente requiere acceso en silla de ruedas.",
                      "createdAt": "2026-11-24T12:00:00",
                      "assignedBy": "admission1"
                    }
                    """);
        });

        var request = new es.uclm.esi.iso2.c5.cliente.model.AppointmentRescheduleRequest(
                6L,
                "2026-12-09T11:00:00",
                "Mantenimiento preventivo programado en la sala original."
        );

        AppointmentResponseDTO response = client.rescheduleAppointment(5001L, request, TEST_TOKEN);

        assertAll(
                () -> assertEquals("PUT", method.get()),
                () -> assertEquals("/api/v1/appointments/5001/reschedule", path.get()),
                () -> assertEquals("Bearer " + TEST_TOKEN, auth.get()),
                () -> assertTrue(body.get().contains("\"newRoomId\":6")),
                () -> assertTrue(body.get().contains("Mantenimiento preventivo")),
                () -> assertNotNull(response),
                () -> assertEquals(5001L, response.id()),
                () -> assertEquals(6L, response.roomId()),
                () -> assertEquals("SCHEDULED", response.status())
        );
    }

    @Test
    @DisplayName("TC-DSK-05: 409 Conflict en reschedule se mapea a AppointmentApiException")
    void rescheduleAppointmentMaps409Conflict() {
        respond("/api/v1/appointments/5001/reschedule",
                exchange -> send(exchange, 409, "{\"message\":\"Solapamiento en sala\"}"));

        var request = new es.uclm.esi.iso2.c5.cliente.model.AppointmentRescheduleRequest(
                6L,
                "2026-12-09T11:00:00",
                "Mantenimiento preventivo programado en la sala original."
        );

        AppointmentApiException ex = assertThrows(AppointmentApiException.class,
                () -> client.rescheduleAppointment(5001L, request, TEST_TOKEN));

        assertAll(
                () -> assertEquals(AppointmentApiException.Kind.CONFLICT, ex.kind()),
                () -> assertEquals(409, ex.statusCode()),
                () -> assertTrue(ex.getMessage().contains("Solapamiento en sala"))
        );
    }

    @Test
    @DisplayName("reschedule con appointmentId inválido o JSON inválido en 200 lanza excepción")
    void rescheduleInvalidIdAndInvalidJson() {
        var request = new es.uclm.esi.iso2.c5.cliente.model.AppointmentRescheduleRequest(
                6L,
                "2026-12-09T11:00:00",
                "Mantenimiento preventivo programado en la sala original."
        );

        assertThrows(IllegalArgumentException.class,
                () -> client.rescheduleAppointment(0L, request, TEST_TOKEN));
        assertThrows(IllegalArgumentException.class,
                () -> client.rescheduleAppointment(null, request, TEST_TOKEN));

        respond("/api/v1/appointments/5001/reschedule", exchange -> send(exchange, 200, "no-json"));
        AppointmentApiException ex = assertThrows(AppointmentApiException.class,
                () -> client.rescheduleAppointment(5001L, request, TEST_TOKEN));
        assertAll(
                () -> assertEquals(AppointmentApiException.Kind.UNEXPECTED_RESPONSE, ex.kind()),
                () -> assertEquals(200, ex.statusCode())
        );
    }
}
