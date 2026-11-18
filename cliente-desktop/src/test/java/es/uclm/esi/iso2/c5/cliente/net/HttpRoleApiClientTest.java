package es.uclm.esi.iso2.c5.cliente.net;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.AssignRoleRequest;
import es.uclm.esi.iso2.c5.cliente.model.AssignRoleResponse;
import es.uclm.esi.iso2.c5.cliente.model.PermissionModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.RoleModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleUpdateRequest;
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
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpRoleApiClientTest {

    private static final String TEST_TOKEN = "valid.admin.jwt.token";

    private HttpServer server;
    private AppConfig config;
    private HttpRoleApiClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();

        URI baseUri = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        config = new AppConfig(baseUri, Duration.ofSeconds(2), Duration.ofSeconds(5));
        client = new HttpRoleApiClient(config);
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("listRoles envía cabecera Bearer y parsea catálogo de roles")
    void listRolesSendsBearerHeaderAndParsesJson() throws Exception {
        AtomicReference<String> authHeader = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();

        respond("/api/v1/roles", exchange -> {
            authHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            path.set(exchange.getRequestURI().toString());
            String json = """
                    [
                      {
                        "id": 1,
                        "name": "ROLE_ADMIN",
                        "description": "Administrador total",
                        "active": true,
                        "isProtected": true,
                        "permissions": [
                          { "id": 1, "key": "ROLES_GESTION", "name": "Gestion roles", "module": "SISTEMA" }
                        ]
                      }
                    ]
                    """;
            send(exchange, 200, json);
        });

        List<RoleModel> roles = client.listRoles(null, TEST_TOKEN);

        assertEquals("Bearer " + TEST_TOKEN, authHeader.get());
        assertEquals("/api/v1/roles", path.get());
        assertNotNull(roles);
        assertEquals(1, roles.size());
        assertEquals("ROLE_ADMIN", roles.get(0).name());
        assertTrue(roles.get(0).isProtected());
        assertTrue(roles.get(0).active());
        assertEquals(1, roles.get(0).permissionsCount());
    }

    @Test
    @DisplayName("listRoles con filtro active=true adjunta query parameter")
    void listRolesWithActiveFilterQueryParam() throws Exception {
        AtomicReference<String> uriRef = new AtomicReference<>();

        respond("/api/v1/roles", exchange -> {
            uriRef.set(exchange.getRequestURI().toString());
            send(exchange, 200, "[]");
        });

        List<RoleModel> roles = client.listRoles(true, TEST_TOKEN);

        assertTrue(uriRef.get().contains("active=true"));
        assertNotNull(roles);
    }

    @Test
    @DisplayName("createRole envía método POST con payload JSON y parsea respuesta 201")
    void createRoleSendsPostAndParses201() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        respond("/api/v1/roles", exchange -> {
            method.set(exchange.getRequestMethod());
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String responseJson = """
                    {
                      "id": 5,
                      "name": "ROLE_TECNICO_SALA",
                      "description": "Personal técnico",
                      "active": true,
                      "isProtected": false,
                      "permissions": []
                    }
                    """;
            send(exchange, 201, responseJson);
        });

        RoleCreateRequest request = new RoleCreateRequest("ROLE_TECNICO_SALA", "Personal técnico", List.of(1L, 2L));
        RoleModel created = client.createRole(request, TEST_TOKEN);

        assertEquals("POST", method.get());
        assertTrue(body.get().contains("\"name\":\"ROLE_TECNICO_SALA\""));
        assertTrue(body.get().contains("\"permissionIds\":[1,2]"));
        assertNotNull(created);
        assertEquals(5L, created.id());
        assertEquals("ROLE_TECNICO_SALA", created.name());
        assertFalse(created.isProtected());
    }

    @Test
    @DisplayName("updateRole envía método PUT a /api/v1/roles/{id} y actualiza rol")
    void updateRoleSendsPut() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();

        respond("/api/v1/roles/5", exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            String responseJson = """
                    {
                      "id": 5,
                      "name": "ROLE_TECNICO_SALA",
                      "description": "Descripción modificada",
                      "active": true,
                      "isProtected": false,
                      "permissions": []
                    }
                    """;
            send(exchange, 200, responseJson);
        });

        RoleUpdateRequest updateReq = new RoleUpdateRequest("Descripción modificada", true, List.of(1L));
        RoleModel updated = client.updateRole(5L, updateReq, TEST_TOKEN);

        assertEquals("PUT", method.get());
        assertEquals("/api/v1/roles/5", path.get());
        assertEquals("Descripción modificada", updated.description());
    }

    @Test
    @DisplayName("deleteRole envía DELETE a /api/v1/roles/{id} con 204 No Content")
    void deleteRoleSendsDeleteAndAccepts204() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();

        respond("/api/v1/roles/4", exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            send(exchange, 204, "");
        });

        client.deleteRole(4L, TEST_TOKEN);

        assertEquals("DELETE", method.get());
        assertEquals("/api/v1/roles/4", path.get());
    }

    @Test
    @DisplayName("listPermissions consulta el catálogo maestro de permisos")
    void listPermissionsReturnsCatalog() throws Exception {
        respond("/api/v1/permissions", exchange -> {
            String json = """
                    [
                      { "id": 1, "key": "ROLES_GESTION", "name": "Gestion roles", "module": "SISTEMA" },
                      { "id": 2, "key": "PRESCRIPCION_CREAR", "name": "Crear prescripcion", "module": "CLINICO" }
                    ]
                    """;
            send(exchange, 200, json);
        });

        List<PermissionModel> permissions = client.listPermissions(TEST_TOKEN);

        assertNotNull(permissions);
        assertEquals(2, permissions.size());
        assertEquals("ROLES_GESTION", permissions.get(0).key());
        assertEquals("CLINICO", permissions.get(1).module());
    }

    @Test
    @DisplayName("assignRoleToUser envía PUT a /api/v1/users/{id}/role")
    void assignRoleToUserSuccess() throws Exception {
        respond("/api/v1/users/14/role", exchange -> {
            String json = """
                    {
                      "userId": 14,
                      "username": "dr.garcia",
                      "roleId": 2,
                      "roleName": "ROLE_MEDICO",
                      "message": "Rol asignado correctamente al usuario"
                    }
                    """;
            send(exchange, 200, json);
        });

        AssignRoleResponse res = client.assignRoleToUser(14L, new AssignRoleRequest(2L), TEST_TOKEN);

        assertNotNull(res);
        assertEquals(14L, res.userId());
        assertEquals("ROLE_MEDICO", res.roleName());
        assertEquals("Rol asignado correctamente al usuario", res.message());
    }

    @Test
    @DisplayName("Error 409 Conflict mapea a CONFLICT con mensaje del servidor")
    void mapsConflictError() {
        respond("/api/v1/roles", exchange -> {
            send(exchange, 409, "{\"message\":\"Ya existe un rol con el nombre ROLE_MEDICO\"}");
        });

        RoleApiException ex = assertThrows(RoleApiException.class,
                () -> client.createRole(new RoleCreateRequest("ROLE_MEDICO", "", List.of(1L)), TEST_TOKEN));

        assertEquals(RoleApiException.Kind.CONFLICT, ex.kind());
        assertEquals(409, ex.statusCode());
        assertTrue(ex.getMessage().contains("Ya existe un rol"));
    }

    @Test
    @DisplayName("Error 400 Bad Request mapea a VALIDATION_ERROR")
    void mapsBadRequestError() {
        respond("/api/v1/roles", exchange -> {
            send(exchange, 400, "{\"validationErrors\":{\"name\":\"El nombre es obligatorio\"}}");
        });

        RoleApiException ex = assertThrows(RoleApiException.class,
                () -> client.createRole(new RoleCreateRequest("", "", List.of()), TEST_TOKEN));

        assertEquals(RoleApiException.Kind.VALIDATION_ERROR, ex.kind());
        assertEquals(400, ex.statusCode());
        assertTrue(ex.getMessage().contains("El nombre es obligatorio"));
    }

    @Test
    @DisplayName("Error 403 Forbidden mapea a FORBIDDEN")
    void mapsForbiddenError() {
        respond("/api/v1/roles", exchange -> {
            send(exchange, 403, "{\"message\":\"Acceso denegado\"}");
        });

        RoleApiException ex = assertThrows(RoleApiException.class,
                () -> client.listRoles(null, TEST_TOKEN));

        assertEquals(RoleApiException.Kind.FORBIDDEN, ex.kind());
        assertEquals(403, ex.statusCode());
    }

    @Test
    @DisplayName("Error 404 Not Found mapea a NOT_FOUND")
    void mapsNotFoundError() {
        respond("/api/v1/roles/999", exchange -> {
            send(exchange, 404, "{\"message\":\"Rol no encontrado\"}");
        });

        RoleApiException ex = assertThrows(RoleApiException.class,
                () -> client.getRoleById(999L, TEST_TOKEN));

        assertEquals(RoleApiException.Kind.NOT_FOUND, ex.kind());
        assertEquals(404, ex.statusCode());
    }

    @Test
    @DisplayName("Error de conectividad por servidor caído")
    void mapsConnectionRefused() {
        int port = server.getAddress().getPort();
        server.stop(0);
        server = null;

        AppConfig offlineConfig = new AppConfig(
                URI.create("http://127.0.0.1:" + port),
                Duration.ofSeconds(1),
                Duration.ofSeconds(1));
        HttpRoleApiClient offlineClient = new HttpRoleApiClient(offlineConfig);

        RoleApiException ex = assertThrows(RoleApiException.class,
                () -> offlineClient.listRoles(null, TEST_TOKEN));

        assertEquals(RoleApiException.Kind.CONNECTIVITY_ERROR, ex.kind());
    }

    @Test
    @DisplayName("Constructor por defecto de HttpRoleApiClient")
    void testDefaultConstructor() {
        HttpRoleApiClient defaultClient = new HttpRoleApiClient(config);
        assertNotNull(defaultClient);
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
