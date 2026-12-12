package es.uclm.esi.iso2.c5.cliente.net;

import com.sun.net.httpserver.HttpServer;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionResponseDTO;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpStudyExecutionApiClientTest {

    private static final String TEST_TOKEN = "jwt.doctor.token";
    private HttpServer server;
    private AppConfig config;
    private HttpStudyExecutionApiClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        URI baseUri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        config = new AppConfig(baseUri, Duration.ofSeconds(2), Duration.ofSeconds(5));
        client = new HttpStudyExecutionApiClient(config);
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("TC-DSK-05: recordExecution() 201 Created verifica Bearer token y deserializa respuesta")
    void recordExecution_201Created_deserializesAndSendsBearerToken() throws Exception {
        AtomicReference<String> capturedAuth = new AtomicReference<>();
        AtomicReference<String> capturedMethod = new AtomicReference<>();
        AtomicReference<String> capturedPath = new AtomicReference<>();

        server.createContext("/api/v1/appointments/5001/execution", exchange -> {
            capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            capturedMethod.set(exchange.getRequestMethod());
            capturedPath.set(exchange.getRequestURI().getPath());
            byte[] body = """
                    {"id":7001,"appointmentId":5001,"prescriptionId":1001,"dicomStudyUid":"1.2.840.1","status":"COMPLETED","hasIncidents":false,"executedAt":"2026-12-01T10:50:00","recordedBy":"dr.lopez"}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(201, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });

        StudyExecutionRequestDTO request = new StudyExecutionRequestDTO(
                "2026-12-01T10:50:00", false, null, "Notas", "1.2.840.1");

        StudyExecutionResponseDTO response = client.recordExecution(5001L, request, TEST_TOKEN);

        assertNotNull(response);
        assertEquals(7001L, response.id());
        assertEquals(5001L, response.appointmentId());
        assertEquals("COMPLETED", response.status());
        assertEquals("POST", capturedMethod.get());
        assertEquals("/api/v1/appointments/5001/execution", capturedPath.get());
        assertEquals("Bearer " + TEST_TOKEN, capturedAuth.get());
    }

    @Test
    @DisplayName("TC-DSK-06: recordExecution() mapea errores 400, 401, 403, 404, 409, 500 y JSON inválido")
    void recordExecution_httpErrors_throwMappedException() {
        int[] statuses = {400, 401, 403, 404, 409, 500};
        StudyExecutionApiException.Kind[] expectedKinds = {
                StudyExecutionApiException.Kind.VALIDATION_ERROR,
                StudyExecutionApiException.Kind.UNAUTHORIZED,
                StudyExecutionApiException.Kind.FORBIDDEN,
                StudyExecutionApiException.Kind.NOT_FOUND,
                StudyExecutionApiException.Kind.CONFLICT,
                StudyExecutionApiException.Kind.SERVER_ERROR
        };

        for (int i = 0; i < statuses.length; i++) {
            int status = statuses[i];
            String path = "/api/v1/appointments/" + (6000 + i) + "/execution";
            server.createContext(path, exchange -> {
                byte[] body = ("{\"message\":\"Error " + status + "\"}").getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });

            StudyExecutionRequestDTO req = new StudyExecutionRequestDTO(
                    "2026-12-01T10:50:00", false, null, null, "1.2.840.1");
            int idx = i;
            StudyExecutionApiException ex = assertThrows(StudyExecutionApiException.class,
                    () -> client.recordExecution((long) (6000 + idx), req, TEST_TOKEN));
            assertEquals(expectedKinds[i], ex.kind());
            assertEquals(status, ex.statusCode());
            assertEquals("Error " + status, ex.serverMessage());
        }

        server.createContext("/api/v1/appointments/7000/execution", exchange -> {
            byte[] body = "not-json".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        StudyExecutionRequestDTO req = new StudyExecutionRequestDTO(
                "2026-12-01T10:50:00", false, null, null, "1.2.840.1");
        StudyExecutionApiException jsonEx = assertThrows(StudyExecutionApiException.class,
                () -> client.recordExecution(7000L, req, TEST_TOKEN));
        assertEquals(StudyExecutionApiException.Kind.UNEXPECTED_RESPONSE, jsonEx.kind());
    }

    @Test
    @DisplayName("recordExecution() lanza CONNECTIVITY_ERROR cuando el servidor no responde")
    void recordExecution_serverDown_throwsConnectivityError() {
        server.stop(0);
        StudyExecutionRequestDTO req = new StudyExecutionRequestDTO(
                "2026-12-01T10:50:00", false, null, null, "1.2.840.1");

        StudyExecutionApiException ex = assertThrows(StudyExecutionApiException.class,
                () -> client.recordExecution(5001L, req, TEST_TOKEN));
        assertEquals(StudyExecutionApiException.Kind.CONNECTIVITY_ERROR, ex.kind());
        assertTrue(ex.getMessage().contains("conectar"));
    }
}
