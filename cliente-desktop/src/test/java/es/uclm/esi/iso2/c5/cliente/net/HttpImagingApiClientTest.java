package es.uclm.esi.iso2.c5.cliente.net;

import com.sun.net.httpserver.HttpServer;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.cliente.model.ImagingStudySummaryDTO;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpImagingApiClientTest {

    private static final String TEST_TOKEN = "jwt.doctor.token";

    private HttpServer server;
    private AppConfig config;
    private StubTokenStore tokenStore;
    private HttpImagingApiClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        URI baseUri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        config = new AppConfig(baseUri, Duration.ofSeconds(2), Duration.ofSeconds(5));
        tokenStore = new StubTokenStore(new SessionToken(
                TEST_TOKEN, "DOCTOR", "Dr. García", 1L, 3600000L));
        client = new HttpImagingApiClient(config, tokenStore);
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("TC-DSK-05: getPatientImagingStudies() 200 verifica Bearer token y deserializa la lista")
    void getPatientImagingStudies_200_deserializesAndSendsBearerToken() throws Exception {
        AtomicReference<String> capturedAuth = new AtomicReference<>();
        AtomicReference<String> capturedMethod = new AtomicReference<>();
        AtomicReference<String> capturedPath = new AtomicReference<>();

        server.createContext("/api/v1/patients/101/imaging-studies", exchange -> {
            capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            capturedMethod.set(exchange.getRequestMethod());
            capturedPath.set(exchange.getRequestURI().getPath());
            byte[] body = """
                    [{"studyUid":"1.2.840.1","appointmentId":5001,"prescriptionId":1001,"testTypeName":"Angio-TAC Torácico","studyDate":"2026-12-01T10:50:00","reportId":8001,"reportStatus":"SIGNED","reportSummary":"Sin hallazgos","dicomImageCount":124}]
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });

        List<ImagingStudySummaryDTO> studies = client.getPatientImagingStudies(101L);

        assertEquals(1, studies.size());
        ImagingStudySummaryDTO study = studies.get(0);
        assertEquals("1.2.840.1", study.studyUid());
        assertEquals(5001L, study.appointmentId());
        assertEquals(1001L, study.prescriptionId());
        assertEquals("Angio-TAC Torácico", study.testTypeName());
        assertEquals("SIGNED", study.reportStatus());
        assertEquals(124, study.dicomImageCount());
        assertEquals("GET", capturedMethod.get());
        assertEquals("/api/v1/patients/101/imaging-studies", capturedPath.get());
        assertEquals("Bearer " + TEST_TOKEN, capturedAuth.get());
    }

    @Test
    @DisplayName("TC-DSK-05b: getPatientImagingStudies() 200 con lista vacía devuelve lista vacía")
    void getPatientImagingStudies_emptyList_returnsEmptyList() throws Exception {
        server.createContext("/api/v1/patients/102/imaging-studies", exchange -> {
            byte[] body = "[]".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });

        List<ImagingStudySummaryDTO> studies = client.getPatientImagingStudies(102L);

        assertTrue(studies.isEmpty());
    }

    @Test
    @DisplayName("TC-DSK-06: getDicomStudyDetail() 200 deserializa metadatos, instancias e informe")
    void getDicomStudyDetail_200_deserializesDetail() throws Exception {
        AtomicReference<String> capturedMethod = new AtomicReference<>();
        AtomicReference<String> capturedPath = new AtomicReference<>();

        server.createContext("/api/v1/imaging-studies/1.2.840.1/dicom", exchange -> {
            capturedMethod.set(exchange.getRequestMethod());
            capturedPath.set(exchange.getRequestURI().getPath());
            byte[] body = """
                    {"studyUid":"1.2.840.1","patientId":101,"modality":"CT","seriesCount":3,"instanceUrls":["/api/v1/pacs/wado?instance=1","/api/v1/pacs/wado?instance=2","/api/v1/pacs/wado?instance=3"],"reportText":"Estudio sin defectos de repleción.","signedBy":"dr.martinez","signedAt":"2026-12-01T14:20:00Z"}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });

        DicomStudyDetailDTO detail = client.getDicomStudyDetail("1.2.840.1");

        assertEquals("1.2.840.1", detail.studyUid());
        assertEquals(101L, detail.patientId());
        assertEquals("CT", detail.modality());
        assertEquals(3, detail.seriesCount());
        assertEquals(3, detail.instanceUrls().size());
        assertEquals("Estudio sin defectos de repleción.", detail.reportText());
        assertEquals("dr.martinez", detail.signedBy());
        assertEquals("2026-12-01T14:20:00Z", detail.signedAt());
        assertEquals("GET", capturedMethod.get());
        assertEquals("/api/v1/imaging-studies/1.2.840.1/dicom", capturedPath.get());
    }

    @Test
    @DisplayName("TC-DSK-06b: getDicomStudyDetail() 502 lanza ImagingApiException(502)")
    void getDicomStudyDetail_502_throwsPacsUnavailableException() {
        server.createContext("/api/v1/imaging-studies/9.9.9/dicom", exchange -> {
            byte[] body = "{\"message\":\"PACS no disponible\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(502, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });

        ImagingApiException ex = assertThrows(ImagingApiException.class,
                () -> client.getDicomStudyDetail("9.9.9"));

        assertEquals(ImagingApiException.Kind.SERVER_ERROR, ex.kind());
        assertEquals(502, ex.statusCode());
        assertEquals("PACS no disponible", ex.serverMessage());
        assertEquals("PACS no disponible", ex.getMessage());
    }

    @Test
    @DisplayName("Mapea errores 400, 401, 403, 404 y 500 a su Kind correspondiente")
    void getPatientImagingStudies_httpErrors_throwMappedException() {
        int[] statuses = {400, 401, 403, 404, 500};
        ImagingApiException.Kind[] expectedKinds = {
                ImagingApiException.Kind.VALIDATION_ERROR,
                ImagingApiException.Kind.UNAUTHORIZED,
                ImagingApiException.Kind.FORBIDDEN,
                ImagingApiException.Kind.NOT_FOUND,
                ImagingApiException.Kind.SERVER_ERROR
        };

        for (int i = 0; i < statuses.length; i++) {
            int status = statuses[i];
            long patientId = 400L + i;
            server.createContext("/api/v1/patients/" + patientId + "/imaging-studies", exchange -> {
                byte[] body = ("{\"message\":\"Error " + status + "\"}").getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });

            int index = i;
            ImagingApiException ex = assertThrows(ImagingApiException.class,
                    () -> client.getPatientImagingStudies(400L + index));
            assertEquals(expectedKinds[i], ex.kind());
            assertEquals(status, ex.statusCode());
            assertEquals("Error " + status, ex.serverMessage());
        }
    }

    @Test
    @DisplayName("Un cuerpo 200 no JSON produce UNEXPECTED_RESPONSE")
    void corruptJson_throwsUnexpectedResponse() {
        server.createContext("/api/v1/patients/999/imaging-studies", exchange -> {
            byte[] body = "not-json".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });

        ImagingApiException ex = assertThrows(ImagingApiException.class,
                () -> client.getPatientImagingStudies(999L));
        assertEquals(ImagingApiException.Kind.UNEXPECTED_RESPONSE, ex.kind());
        assertEquals(200, ex.statusCode());
    }

    @Test
    @DisplayName("Sin sesión no se envía cabecera Authorization")
    void noSession_sendsRequestWithoutAuthorization() throws Exception {
        tokenStore.session = null;
        AtomicReference<String> capturedAuth = new AtomicReference<>();

        server.createContext("/api/v1/patients/103/imaging-studies", exchange -> {
            capturedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = "[]".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });

        client.getPatientImagingStudies(103L);

        assertNull(capturedAuth.get());
    }

    @Test
    @DisplayName("Un timeout de lectura produce CONNECTIVITY_ERROR")
    void readTimeout_throwsConnectivityError() {
        AppConfig shortTimeout = new AppConfig(
                config.baseUri(), Duration.ofSeconds(1), Duration.ofMillis(150));
        HttpImagingApiClient fastClient = new HttpImagingApiClient(shortTimeout, tokenStore);

        server.createContext("/api/v1/patients/777/imaging-studies", exchange -> {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
        });

        ImagingApiException ex = assertThrows(ImagingApiException.class,
                () -> fastClient.getPatientImagingStudies(777L));
        assertEquals(ImagingApiException.Kind.CONNECTIVITY_ERROR, ex.kind());
    }

    @Test
    @DisplayName("Un servidor caído produce CONNECTIVITY_ERROR")
    void serverDown_throwsConnectivityError() {
        server.stop(0);

        ImagingApiException ex = assertThrows(ImagingApiException.class,
                () -> client.getPatientImagingStudies(101L));
        assertEquals(ImagingApiException.Kind.CONNECTIVITY_ERROR, ex.kind());
        assertTrue(ex.getMessage().contains("conectar"));
    }

    private static final class StubTokenStore implements TokenStore {
        SessionToken session;

        StubTokenStore(SessionToken session) {
            this.session = session;
        }

        @Override
        public void save(SessionToken token) {
            this.session = token;
        }

        @Override
        public Optional<SessionToken> load() {
            return Optional.ofNullable(session);
        }

        @Override
        public void clear() {
            this.session = null;
        }
    }
}
