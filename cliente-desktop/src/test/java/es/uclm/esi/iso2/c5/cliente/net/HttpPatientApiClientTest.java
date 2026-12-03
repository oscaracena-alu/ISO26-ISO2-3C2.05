package es.uclm.esi.iso2.c5.cliente.net;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest;
import es.uclm.esi.iso2.c5.cliente.model.PatientDetailModel;
import es.uclm.esi.iso2.c5.cliente.model.PatientResponse;
import es.uclm.esi.iso2.c5.cliente.model.PatientSearchCriteria;
import es.uclm.esi.iso2.c5.cliente.model.PatientSummaryModel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpPatientApiClientTest {

    private static final String TOKEN = "jwt.token.value";

    private HttpServer server;
    private URI endpoint;
    private HttpPatientApiClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort()
                + "/api/v1/patients");
        client = new HttpPatientApiClient(endpoint, Duration.ofSeconds(2), Duration.ofSeconds(5));
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsAgreedRequestAndParsesCreatedPatient() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        AtomicReference<String> accept = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        respond(exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            accept.set(exchange.getRequestHeaders().getFirst("Accept"));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            send(exchange, 201, "{\"id\":42,\"dni\":\"12345678Z\",\"sip\":\"1234567890\","
                    + "\"firstName\":\"Ana\",\"lastName\":\"López Martín\","
                    + "\"birthDate\":\"1990-05-17\",\"gender\":\"FEMALE\","
                    + "\"phone\":\"600123456\",\"email\":\"ana@example.org\","
                    + "\"address\":\"Calle Mayor 1\",\"active\":true,"
                    + "\"createdAt\":\"2026-11-17T10:00:00Z\",\"campoNuevo\":\"ignorado\"}");
        });

        PatientResponse response = client.createPatient(fullRequest(), TOKEN);

        assertEquals("POST", method.get());
        assertEquals("/api/v1/patients", path.get());
        assertTrue(contentType.get().startsWith("application/json"));
        assertTrue(accept.get().startsWith("application/json"));
        assertEquals("Bearer " + TOKEN, authorization.get());
        assertTrue(body.get().contains("\"dni\":\"12345678Z\""));
        assertTrue(body.get().contains("\"sip\":\"1234567890\""));
        assertTrue(body.get().contains("\"firstName\":\"Ana\""));
        assertTrue(body.get().contains("\"lastName\":\"López Martín\""));
        assertTrue(body.get().contains("\"birthDate\":\"1990-05-17\""));
        assertTrue(body.get().contains("\"gender\":\"FEMALE\""));
        assertTrue(body.get().contains("\"phone\":\"600123456\""));
        assertTrue(body.get().contains("\"email\":\"ana@example.org\""));
        assertTrue(body.get().contains("\"address\":\"Calle Mayor 1\""));

        assertEquals("42", response.id());
        assertEquals("12345678Z", response.dni());
        assertEquals("Ana", response.firstName());
        assertEquals("1990-05-17", response.birthDate());
        assertTrue(response.active());
        assertEquals("2026-11-17T10:00:00Z", response.createdAt());
    }

    @Test
    void omitsOptionalFieldsThatAreNull() throws Exception {
        AtomicReference<String> body = new AtomicReference<>();

        respond(exchange -> {
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            send(exchange, 201, "{\"id\":\"7\",\"dni\":\"12345678Z\"}");
        });

        client.createPatient(new CreatePatientRequest(
                "12345678Z", "1234567890", "Ana", "López", "1990-05-17", "FEMALE",
                null, null, null), TOKEN);

        assertFalse(body.get().contains("\"phone\""));
        assertFalse(body.get().contains("\"email\""));
        assertFalse(body.get().contains("\"address\""));
    }

    @Test
    void mapsBadRequestToValidationErrorWithFieldMessages() {
        respond(exchange -> send(exchange, 400,
                "{\"message\":\"Datos inválidos\",\"validationErrors\":"
                        + "{\"dni\":\"DNI inválido\",\"email\":\"Correo inválido\"}}"));

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.VALIDATION_ERROR, ex.getKind());
        assertEquals(400, ex.getHttpStatus());
        assertEquals("Datos inválidos", ex.getMessage());
        assertEquals(Map.of("dni", "DNI inválido", "email", "Correo inválido"),
                ex.getFieldErrors());
    }

    @Test
    void badRequestWithoutBodyUsesDefaultMessageAndNoFieldErrors() {
        respond(exchange -> send(exchange, 400, ""));

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.VALIDATION_ERROR, ex.getKind());
        assertTrue(ex.getFieldErrors().isEmpty());
        assertTrue(ex.getMessage().contains("no son válidos"));
    }

    @Test
    void mapsUnauthorizedToUnauthorizedKind() {
        respond(exchange -> send(exchange, 401, "{\"message\":\"Token caducado\"}"));

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.UNAUTHORIZED, ex.getKind());
        assertEquals(401, ex.getHttpStatus());
        assertEquals("Token caducado", ex.getMessage());
    }

    @Test
    void mapsForbiddenToForbiddenKind() {
        respond(exchange -> send(exchange, 403, ""));

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.FORBIDDEN, ex.getKind());
        assertEquals(403, ex.getHttpStatus());
    }

    @Test
    void mapsConflictToDuplicatePatient() {
        respond(exchange -> send(exchange, 409, "{\"message\":\"DNI duplicado\"}"));

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.DUPLICATE_PATIENT, ex.getKind());
        assertEquals(409, ex.getHttpStatus());
        assertEquals("DNI duplicado", ex.getMessage());
    }

    @Test
    void mapsServerErrorToServerErrorKind() {
        respond(exchange -> send(exchange, 503, "{\"message\":\"Servicio no disponible\"}"));

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.SERVER_ERROR, ex.getKind());
        assertEquals(503, ex.getHttpStatus());
    }

    @Test
    void mapsUnexpectedStatusToUnexpectedResponse() {
        respond(exchange -> send(exchange, 418, ""));

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.UNEXPECTED_RESPONSE, ex.getKind());
        assertEquals(418, ex.getHttpStatus());
    }

    @Test
    void rejectsEmptySuccessBody() {
        respond(exchange -> send(exchange, 201, ""));

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.UNEXPECTED_RESPONSE, ex.getKind());
    }

    @Test
    void rejectsMalformedSuccessBody() {
        respond(exchange -> send(exchange, 201, "esto no es json"));

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.UNEXPECTED_RESPONSE, ex.getKind());
    }

    @Test
    void rejectsSuccessWithoutPatientId() {
        respond(exchange -> send(exchange, 201, "{\"dni\":\"12345678Z\"}"));

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.UNEXPECTED_RESPONSE, ex.getKind());
    }

    @Test
    void mapsConnectionRefusedToConnectivityError() {
        server.stop(0);

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), TOKEN));

        assertEquals(PatientApiException.Kind.CONNECTIVITY_ERROR, ex.getKind());
    }

    @Test
    void withoutTokenFailsAsUnauthorizedWithoutCallingTheServer() {
        AtomicBoolean called = new AtomicBoolean(false);
        respond(exchange -> {
            called.set(true);
            send(exchange, 201, "{\"id\":\"1\"}");
        });

        PatientApiException ex = assertThrows(PatientApiException.class,
                () -> client.createPatient(fullRequest(), "  "));

        assertEquals(PatientApiException.Kind.UNAUTHORIZED, ex.getKind());
        assertFalse(called.get());
    }

    @Test
    void rejectsRelativeEndpoint() {
        assertThrows(IllegalArgumentException.class, () -> new HttpPatientApiClient(
                URI.create("/api/v1/patients"), Duration.ofSeconds(2), Duration.ofSeconds(5)));
    }

    @Test
    void searchesPatientsWithQueryParamsAndParsesList() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> query = new AtomicReference<>();

        respond(exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            query.set(exchange.getRequestURI().getQuery());
            send(exchange, 200, "[{\"id\":1,\"dni\":\"12345678Z\",\"sip\":\"1234567890\","
                    + "\"firstName\":\"Ana\",\"lastName\":\"López\",\"birthDate\":\"1990-05-17\","
                    + "\"gender\":\"FEMALE\",\"phone\":\"600123456\",\"active\":true}]");
        });

        List<PatientSummaryModel> results = client.searchPatients(
                new PatientSearchCriteria("12345678Z", null, "Ana", "1990-05-17", true), TOKEN);

        assertEquals("GET", method.get());
        assertEquals("/api/v1/patients", path.get());
        assertTrue(query.get().contains("dni=12345678Z"));
        assertTrue(query.get().contains("name=Ana"));
        assertTrue(query.get().contains("birthDate=1990-05-17"));
        assertTrue(query.get().contains("active=true"));
        assertFalse(query.get().contains("sip="));
        assertEquals(1, results.size());
        assertEquals("Ana", results.get(0).firstName());
    }

    @Test
    void getsPatientByIdDniAndSip() throws Exception {
        AtomicReference<String> lastPath = new AtomicReference<>();
        respond(exchange -> {
            lastPath.set(exchange.getRequestURI().getPath());
            send(exchange, 200, "{\"id\":42,\"dni\":\"12345678Z\",\"sip\":\"1234567890\","
                    + "\"firstName\":\"Ana\",\"lastName\":\"López\",\"birthDate\":\"1990-05-17\","
                    + "\"gender\":\"FEMALE\",\"phone\":\"600123456\",\"email\":\"ana@example.org\","
                    + "\"address\":\"Calle Mayor 1\",\"active\":true}");
        });

        PatientDetailModel byId = client.getPatientById(42L, TOKEN);
        assertEquals("/api/v1/patients/42", lastPath.get());
        assertEquals(42L, byId.id());

        PatientDetailModel byDni = client.getPatientByDni("12345678Z", TOKEN);
        assertEquals("/api/v1/patients/by-dni/12345678Z", lastPath.get());
        assertEquals("12345678Z", byDni.dni());

        PatientDetailModel bySip = client.getPatientBySip("1234567890", TOKEN);
        assertEquals("/api/v1/patients/by-sip/1234567890", lastPath.get());
        assertEquals("1234567890", bySip.sip());
    }

    @Test
    void mapsNotFoundAndForbiddenOnPatientQuery() {
        AtomicInteger status = new AtomicInteger(404);
        respond(exchange -> send(exchange, status.get(),
                status.get() == 404 ? "{\"message\":\"Paciente no encontrado\"}" : "{\"message\":\"Acceso denegado\"}"));

        PatientApiException notFound = assertThrows(PatientApiException.class,
                () -> client.getPatientById(999L, TOKEN));
        assertEquals(PatientApiException.Kind.NOT_FOUND, notFound.getKind());

        status.set(403);
        PatientApiException forbidden = assertThrows(PatientApiException.class,
                () -> client.searchPatients(PatientSearchCriteria.empty(), TOKEN));
        assertEquals(PatientApiException.Kind.FORBIDDEN, forbidden.getKind());
    }

    private static CreatePatientRequest fullRequest() {
        return new CreatePatientRequest(
                "12345678Z", "1234567890", "Ana", "López Martín", "1990-05-17", "FEMALE",
                "600123456", "ana@example.org", "Calle Mayor 1");
    }

    private void respond(ExchangeHandler handler) {
        server.createContext("/api/v1/patients", exchange -> {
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
