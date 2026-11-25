package es.uclm.esi.iso2.c5.cliente.net;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureFilter;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureModel;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureUpdateRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de integración de {@link HttpProcedureApiClient} contra un servidor
 * HTTP embebido de la JDK.
 *
 * <p>Se comprueban los endpoints, las cabeceras, la serialización JSON, la
 * traducción de códigos de error y los fallos de conectividad.</p>
 */
class HttpProcedureApiClientTest {

    private static final String TEST_TOKEN = "jwt.admin.token.test";

    private HttpServer server;
    private AppConfig config;
    private HttpProcedureApiClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();

        URI baseUri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        config = new AppConfig(baseUri, Duration.ofSeconds(2), Duration.ofSeconds(5));
        client = new HttpProcedureApiClient(config);
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    // ------------------------------------------------------------------
    // Listado y filtros
    // ------------------------------------------------------------------

    @Test
    @DisplayName("listProcedures sin filtros consulta el catálogo y envía el token Bearer")
    void listWithoutFiltersUsesBaseEndpointAndParsesJson() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> accept = new AtomicReference<>();

        respond("/api/v1/procedures", exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            accept.set(exchange.getRequestHeaders().getFirst("Accept"));
            send(exchange, 200, """
                    [
                      {
                        "id": 1,
                        "name": "Tórax",
                        "type": "Radiografía convencional",
                        "estimatedDuration": 15,
                        "priorPreparation": "Ayuno no necesario",
                        "requiresContrast": false,
                        "requiresConsent": false,
                        "active": true
                      },
                      {
                        "id": 2,
                        "name": "TAC craneal",
                        "type": "Tomografía",
                        "estimatedDuration": 30,
                        "priorPreparation": "Retirar objetos metálicos",
                        "requiresContrast": true,
                        "requiresConsent": true,
                        "active": false
                      }
                    ]
                    """);
        });

        List<ProcedureModel> procedures = client.listProcedures(ProcedureFilter.empty(), TEST_TOKEN);

        assertAll(
                () -> assertEquals("GET", method.get()),
                () -> assertEquals("/api/v1/procedures", path.get()),
                () -> assertEquals("Bearer " + TEST_TOKEN, authorization.get()),
                () -> assertTrue(accept.get().startsWith("application/json")),
                () -> assertNotNull(procedures),
                () -> assertEquals(2, procedures.size()),
                () -> assertEquals(Long.valueOf(1L), procedures.get(0).id()),
                () -> assertEquals("Tórax", procedures.get(0).name()),
                () -> assertEquals("Radiografía convencional", procedures.get(0).type()),
                () -> assertEquals(15, procedures.get(0).estimatedDuration().intValue()),
                () -> assertFalse(procedures.get(0).requiresContrast()),
                () -> assertFalse(procedures.get(0).requiresConsent()),
                () -> assertTrue(procedures.get(0).active()),
                () -> assertTrue(procedures.get(1).requiresContrast()),
                () -> assertFalse(procedures.get(1).active())
        );
    }

    @Test
    @DisplayName("listProcedures con filtro nulo usa el endpoint base")
    void listWithNullFilterUsesBaseEndpoint() throws Exception {
        AtomicReference<String> path = new AtomicReference<>();

        respond("/api/v1/procedures", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            send(exchange, 200, "[]");
        });

        List<ProcedureModel> procedures = client.listProcedures(null, TEST_TOKEN);

        assertAll(
                () -> assertEquals("/api/v1/procedures", path.get()),
                () -> assertNotNull(procedures),
                () -> assertTrue(procedures.isEmpty())
        );
    }

    @Test
    @DisplayName("listProcedures con nombre consulta /search y codifica el parámetro")
    void listWithNameUsesSearchEndpoint() throws Exception {
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> query = new AtomicReference<>();

        respond("/api/v1/procedures/search", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            query.set(exchange.getRequestURI().getRawQuery());
            send(exchange, 200, "[]");
        });

        client.listProcedures(new ProcedureFilter("TAC craneal", "", null), TEST_TOKEN);

        assertAll(
                () -> assertEquals("/api/v1/procedures/search", path.get()),
                () -> assertEquals("name=TAC%20craneal", query.get())
        );
    }

    @Test
    @DisplayName("La búsqueda por nombre recorta espacios y codifica los acentos")
    void searchTrimsAndEncodesAccents() throws Exception {
        AtomicReference<String> query = new AtomicReference<>();

        respond("/api/v1/procedures/search", exchange -> {
            query.set(exchange.getRequestURI().getRawQuery());
            send(exchange, 200, "[]");
        });

        client.listProcedures(new ProcedureFilter("  Radiografía  ", "", null), TEST_TOKEN);

        assertEquals("name=Radiograf%C3%ADa", query.get());
    }

    @Test
    @DisplayName("listProcedures con estado activo consulta /status/true")
    void listWithActiveFilterUsesStatusEndpoint() throws Exception {
        AtomicReference<String> path = new AtomicReference<>();

        respond("/api/v1/procedures/status", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            send(exchange, 200, "[]");
        });

        client.listProcedures(new ProcedureFilter("", "", Boolean.TRUE), TEST_TOKEN);

        assertEquals("/api/v1/procedures/status/true", path.get());
    }

    @Test
    @DisplayName("listProcedures con estado inactivo consulta /status/false")
    void listWithInactiveFilterUsesStatusEndpoint() throws Exception {
        AtomicReference<String> path = new AtomicReference<>();

        respond("/api/v1/procedures/status", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            send(exchange, 200, "[]");
        });

        client.listProcedures(new ProcedureFilter("", "", Boolean.FALSE), TEST_TOKEN);

        assertEquals("/api/v1/procedures/status/false", path.get());
    }

    @Test
    @DisplayName("El filtro de modalidad no se envía al servidor y usa el endpoint base")
    void modalityFilterUsesBaseEndpoint() throws Exception {
        AtomicReference<String> path = new AtomicReference<>();

        respond("/api/v1/procedures", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            send(exchange, 200, "[]");
        });

        client.listProcedures(new ProcedureFilter("", "Tomografía", null), TEST_TOKEN);

        assertEquals("/api/v1/procedures", path.get());
    }

    @Test
    @DisplayName("Si hay nombre y estado, prevalece la búsqueda por nombre")
    void nameFilterTakesPrecedenceOverActive() throws Exception {
        AtomicReference<String> path = new AtomicReference<>();

        respond("/api/v1/procedures/search", exchange -> {
            path.set(exchange.getRequestURI().getPath());
            send(exchange, 200, "[]");
        });

        client.listProcedures(new ProcedureFilter("TAC", "", Boolean.TRUE), TEST_TOKEN);

        assertEquals("/api/v1/procedures/search", path.get());
    }

    @Test
    @DisplayName("Sin token no se envía la cabecera Authorization")
    void listWithoutTokenOmitsAuthorizationHeader() throws Exception {
        AtomicReference<String> authorization = new AtomicReference<>("sin-valor");

        respond("/api/v1/procedures", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            send(exchange, 200, "[]");
        });

        client.listProcedures(ProcedureFilter.empty(), "   ");

        assertNull(authorization.get());
    }

    // ------------------------------------------------------------------
    // Alta y edición
    // ------------------------------------------------------------------

    @Test
    @DisplayName("createProcedure envía POST con JSON y parsea la respuesta")
    void createSendsPostWithJsonBody() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        respond("/api/v1/procedures", exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            send(exchange, 200, """
                    {
                      "id": 9,
                      "name": "RM lumbar",
                      "type": "Resonancia magnética",
                      "estimatedDuration": 40,
                      "priorPreparation": "Sin preparación",
                      "requiresContrast": false,
                      "requiresConsent": true,
                      "active": true
                    }
                    """);
        });

        ProcedureModel created = client.createProcedure(new ProcedureCreateRequest(
                "RM lumbar", "Resonancia magnética", 40, "Sin preparación", false, true),
                TEST_TOKEN);

        assertAll(
                () -> assertEquals("POST", method.get()),
                () -> assertEquals("/api/v1/procedures", path.get()),
                () -> assertTrue(contentType.get().startsWith("application/json")),
                () -> assertEquals("Bearer " + TEST_TOKEN, authorization.get()),
                () -> assertTrue(body.get().contains("\"name\":\"RM lumbar\"")),
                () -> assertTrue(body.get().contains("\"type\":\"Resonancia magnética\"")),
                () -> assertTrue(body.get().contains("\"estimatedDuration\":40")),
                () -> assertTrue(body.get().contains("\"requiresConsent\":true")),
                () -> assertTrue(body.get().contains("\"active\":true")),
                () -> assertEquals(Long.valueOf(9L), created.id()),
                () -> assertEquals("RM lumbar", created.name()),
                () -> assertTrue(created.active())
        );
    }

    @Test
    @DisplayName("createProcedure rechaza un cuerpo nulo")
    void createRejectsNullBody() {
        assertThrows(NullPointerException.class,
                () -> client.createProcedure(null, TEST_TOKEN));
    }

    @Test
    @DisplayName("updateProcedure envía PUT a /procedures/{id} con active=false para la baja lógica")
    void updateSendsPutWithLogicalDelete() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        respond("/api/v1/procedures/2", exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            send(exchange, 200, """
                    {
                      "id": 2,
                      "name": "TAC craneal",
                      "type": "Tomografía",
                      "estimatedDuration": 30,
                      "priorPreparation": "",
                      "requiresContrast": true,
                      "requiresConsent": true,
                      "active": false
                    }
                    """);
        });

        ProcedureModel updated = client.updateProcedure(2L, new ProcedureUpdateRequest(
                "TAC craneal", "Tomografía", 30, "", true, true, false), TEST_TOKEN);

        assertAll(
                () -> assertEquals("PUT", method.get()),
                () -> assertEquals("/api/v1/procedures/2", path.get()),
                () -> assertTrue(body.get().contains("\"active\":false")),
                () -> assertEquals(Long.valueOf(2L), updated.id()),
                () -> assertFalse(updated.active())
        );
    }

    @Test
    @DisplayName("updateProcedure rechaza identificador o cuerpo nulos")
    void updateRejectsNullArguments() {
        ProcedureUpdateRequest request = new ProcedureUpdateRequest(
                "TAC", "Tomografía", 30, "", false, false, true);

        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> client.updateProcedure(null, request, TEST_TOKEN)),
                () -> assertThrows(NullPointerException.class,
                        () -> client.updateProcedure(2L, null, TEST_TOKEN))
        );
    }

    // ------------------------------------------------------------------
    // Errores HTTP
    // ------------------------------------------------------------------

    @ParameterizedTest(name = "HTTP {0} -> {2}")
    @MethodSource("casosDeError")
    @DisplayName("Los códigos de error HTTP se traducen al tipo de excepción correspondiente")
    void mapsHttpErrors(int status,
                        String body,
                        ProcedureApiException.Kind expectedKind,
                        String expectedMessage) {
        respond("/api/v1/procedures", exchange -> send(exchange, status, body));

        ProcedureApiException exception = assertThrows(ProcedureApiException.class,
                () -> client.listProcedures(ProcedureFilter.empty(), TEST_TOKEN));

        assertAll(
                () -> assertEquals(expectedKind, exception.kind()),
                () -> assertEquals(status, exception.statusCode()),
                () -> assertNotNull(exception.getMessage()),
                () -> assertTrue(exception.getMessage().contains(expectedMessage))
        );
    }

    @Test
    @DisplayName("Un error sin cuerpo usa el mensaje por defecto del tipo de error")
    void errorWithoutBodyUsesDefaultMessage() {
        respond("/api/v1/procedures", exchange -> send(exchange, 401, ""));

        ProcedureApiException exception = assertThrows(ProcedureApiException.class,
                () -> client.listProcedures(ProcedureFilter.empty(), TEST_TOKEN));

        assertAll(
                () -> assertEquals(ProcedureApiException.Kind.UNAUTHORIZED, exception.kind()),
                () -> assertTrue(exception.getMessage().contains("HTTP 401"))
        );
    }

    @Test
    @DisplayName("Una respuesta 200 con JSON inválido al listar se trata como respuesta inesperada")
    void invalidJsonOnListIsUnexpectedResponse() {
        respond("/api/v1/procedures", exchange -> send(exchange, 200, "esto no es json"));

        ProcedureApiException exception = assertThrows(ProcedureApiException.class,
                () -> client.listProcedures(ProcedureFilter.empty(), TEST_TOKEN));

        assertAll(
                () -> assertEquals(ProcedureApiException.Kind.UNEXPECTED_RESPONSE,
                        exception.kind()),
                () -> assertEquals(200, exception.statusCode())
        );
    }

    @Test
    @DisplayName("Una respuesta inválida al crear se trata como respuesta inesperada")
    void invalidJsonOnCreateIsUnexpectedResponse() {
        respond("/api/v1/procedures", exchange -> send(exchange, 200, "no-json"));

        ProcedureApiException exception = assertThrows(ProcedureApiException.class,
                () -> client.createProcedure(new ProcedureCreateRequest(
                        "RM", "Resonancia", 30, "", false, false), TEST_TOKEN));

        assertEquals(ProcedureApiException.Kind.UNEXPECTED_RESPONSE, exception.kind());
    }

    @Test
    @DisplayName("Una respuesta inválida al actualizar se trata como respuesta inesperada")
    void invalidJsonOnUpdateIsUnexpectedResponse() {
        respond("/api/v1/procedures/2", exchange -> send(exchange, 200, "no-json"));

        ProcedureApiException exception = assertThrows(ProcedureApiException.class,
                () -> client.updateProcedure(2L, new ProcedureUpdateRequest(
                        "TAC", "Tomografía", 30, "", false, false, true), TEST_TOKEN));

        assertEquals(ProcedureApiException.Kind.UNEXPECTED_RESPONSE, exception.kind());
    }

    @Test
    @DisplayName("Si el servidor está caído se lanza un error de conectividad")
    void connectionRefusedMapsToConnectivityError() {
        int port = server.getAddress().getPort();
        server.stop(0);
        server = null;

        AppConfig offlineConfig = new AppConfig(
                URI.create("http://127.0.0.1:" + port),
                Duration.ofSeconds(1),
                Duration.ofSeconds(1));
        HttpProcedureApiClient offlineClient = new HttpProcedureApiClient(offlineConfig);

        ProcedureApiException exception = assertThrows(ProcedureApiException.class,
                () -> offlineClient.listProcedures(ProcedureFilter.empty(), TEST_TOKEN));

        assertEquals(ProcedureApiException.Kind.CONNECTIVITY_ERROR, exception.kind());
    }

    @Test
    @DisplayName("El constructor público crea el cliente con la configuración indicada")
    void publicConstructorCreatesClient() {
        assertNotNull(new HttpProcedureApiClient(config));
    }

    // ------------------------------------------------------------------
    // Utilidades del servidor embebido
    // ------------------------------------------------------------------

    private static Stream<Arguments> casosDeError() {
        return Stream.of(
                Arguments.of(400,
                        "{\"validationErrors\":{\"name\":\"El nombre es obligatorio\"}}",
                        ProcedureApiException.Kind.VALIDATION_ERROR,
                        "El nombre es obligatorio"),
                Arguments.of(401,
                        "{\"message\":\"Token expirado\"}",
                        ProcedureApiException.Kind.UNAUTHORIZED,
                        "Token expirado"),
                Arguments.of(403,
                        "{\"message\":\"Acceso denegado\"}",
                        ProcedureApiException.Kind.FORBIDDEN,
                        "Acceso denegado"),
                Arguments.of(404,
                        "{\"message\":\"No encontrado\"}",
                        ProcedureApiException.Kind.NOT_FOUND,
                        "No encontrado"),
                Arguments.of(409,
                        "{\"message\":\"Conflicto\"}",
                        ProcedureApiException.Kind.CONFLICT,
                        "Conflicto"),
                Arguments.of(500,
                        "{\"message\":\"Fallo interno\"}",
                        ProcedureApiException.Kind.SERVER_ERROR,
                        "Fallo interno"),
                Arguments.of(418,
                        "{\"message\":\"Soy una tetera\"}",
                        ProcedureApiException.Kind.UNEXPECTED_RESPONSE,
                        "Soy una tetera")
        );
    }

    // ------------------------------------------------------------------
    // Excepción tipada del catálogo
    // ------------------------------------------------------------------

    @Test
    @DisplayName("El constructor con mensaje simple no tiene código HTTP")
    void simpleMessageHasNoStatusCode() {
        ProcedureApiException exception = new ProcedureApiException(
                ProcedureApiException.Kind.CONNECTIVITY_ERROR, "Sin red");

        assertAll(
                () -> assertEquals(ProcedureApiException.Kind.CONNECTIVITY_ERROR,
                        exception.kind()),
                () -> assertEquals(0, exception.statusCode()),
                () -> assertEquals("Sin red", exception.getMessage()),
                () -> assertNull(exception.serverMessage()),
                () -> assertNull(exception.getCause()));
    }

    @Test
    @DisplayName("El constructor con causa conserva la excepción original")
    void constructorWithCauseKeepsCause() {
        IOException cause = new IOException("timeout");
        ProcedureApiException exception = new ProcedureApiException(
                ProcedureApiException.Kind.CONNECTIVITY_ERROR, "Sin red", cause);

        assertAll(
                () -> assertSame(cause, exception.getCause()),
                () -> assertEquals("Sin red", exception.getMessage()));
    }

    @Test
    @DisplayName("El mensaje del servidor tiene prioridad sobre el mensaje por defecto")
    void serverMessageTakesPrecedence() {
        ProcedureApiException exception = new ProcedureApiException(
                ProcedureApiException.Kind.CONFLICT, 409, "Ya existe");

        assertAll(
                () -> assertEquals(409, exception.statusCode()),
                () -> assertEquals("Ya existe", exception.serverMessage()),
                () -> assertEquals("Ya existe", exception.getMessage()));
    }

    @Test
    @DisplayName("Sin mensaje del servidor se usa el texto por defecto de cada tipo")
    void defaultMessagesCoverAllKinds() {
        assertAll(
                () -> assertTrue(defaultMessage(
                        ProcedureApiException.Kind.VALIDATION_ERROR, 400).contains("HTTP 400")),
                () -> assertTrue(defaultMessage(
                        ProcedureApiException.Kind.UNAUTHORIZED, 401).contains("HTTP 401")),
                () -> assertTrue(defaultMessage(
                        ProcedureApiException.Kind.FORBIDDEN, 403).contains("HTTP 403")),
                () -> assertTrue(defaultMessage(
                        ProcedureApiException.Kind.NOT_FOUND, 404).contains("HTTP 404")),
                () -> assertTrue(defaultMessage(
                        ProcedureApiException.Kind.CONFLICT, 409).contains("HTTP 409")),
                () -> assertTrue(defaultMessage(
                        ProcedureApiException.Kind.SERVER_ERROR, 500).contains("HTTP 500")),
                () -> assertTrue(defaultMessage(
                        ProcedureApiException.Kind.CONNECTIVITY_ERROR, 0).contains("conexión")),
                () -> assertTrue(defaultMessage(
                        ProcedureApiException.Kind.UNEXPECTED_RESPONSE, 418).contains("HTTP 418")));
    }

    @Test
    @DisplayName("El tipo de error es obligatorio")
    void kindIsRequired() {
        assertThrows(NullPointerException.class,
                () -> new ProcedureApiException(null, 500, "Fallo"));
    }

    private static String defaultMessage(ProcedureApiException.Kind kind, int status) {
        return new ProcedureApiException(kind, status, (String) null).getMessage();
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
