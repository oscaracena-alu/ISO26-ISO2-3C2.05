package es.uclm.esi.iso2.c5.cliente.net;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.AssignRoleRequest;
import es.uclm.esi.iso2.c5.cliente.model.AssignRoleResponse;
import es.uclm.esi.iso2.c5.cliente.model.PermissionModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.RoleModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleUpdateRequest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Implementación de {@link RoleApiClient} basada en {@link HttpClient} de Java 21 y Jackson.
 */
public class HttpRoleApiClient implements RoleApiClient {

    private static final String JSON = "application/json";
    private static final String USER_AGENT = "Radiodiagnostico-Desktop/0.1";

    private final AppConfig config;
    private final HttpClient httpClient;
    private final Duration requestTimeout;
    private final ObjectMapper objectMapper;

    public HttpRoleApiClient(AppConfig config) {
        this(config,
                HttpClient.newBuilder()
                        .connectTimeout(Objects.requireNonNull(config, "config").connectTimeout())
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build(),
                config.requestTimeout(),
                new ObjectMapper());
    }

    HttpRoleApiClient(AppConfig config,
                      HttpClient httpClient,
                      Duration requestTimeout,
                      ObjectMapper objectMapper) {
        this.config = Objects.requireNonNull(config, "config");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.requestTimeout = Objects.requireNonNull(requestTimeout, "requestTimeout");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    @Override
    public List<RoleModel> listRoles(Boolean active, String token) throws RoleApiException {
        URI endpoint = config.rolesEndpoint();
        if (active != null) {
            endpoint = URI.create(endpoint.toString() + "?active=" + active);
        }

        HttpRequest request = newRequestBuilder(endpoint, token)
                .GET()
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), new TypeReference<List<RoleModel>>() {});
        } catch (JsonProcessingException ex) {
            throw new RoleApiException(RoleApiException.Kind.UNEXPECTED_RESPONSE, response.statusCode(),
                    "Formato de respuesta de roles inválido", null, ex);
        }
    }

    @Override
    public RoleModel getRoleById(Long id, String token) throws RoleApiException {
        Objects.requireNonNull(id, "id");
        URI endpoint = config.roleByIdEndpoint(id);

        HttpRequest request = newRequestBuilder(endpoint, token)
                .GET()
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), RoleModel.class);
        } catch (JsonProcessingException ex) {
            throw new RoleApiException(RoleApiException.Kind.UNEXPECTED_RESPONSE, response.statusCode(),
                    "Formato de detalle de rol inválido", null, ex);
        }
    }

    @Override
    public RoleModel createRole(RoleCreateRequest body, String token) throws RoleApiException {
        Objects.requireNonNull(body, "body");
        URI endpoint = config.rolesEndpoint();

        String payload;
        try {
            payload = objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Error al serializar RoleCreateRequest", ex);
        }

        HttpRequest request = newRequestBuilder(endpoint, token)
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), RoleModel.class);
        } catch (JsonProcessingException ex) {
            throw new RoleApiException(RoleApiException.Kind.UNEXPECTED_RESPONSE, response.statusCode(),
                    "Formato de respuesta de creación de rol inválido", null, ex);
        }
    }

    @Override
    public RoleModel updateRole(Long id, RoleUpdateRequest body, String token) throws RoleApiException {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(body, "body");
        URI endpoint = config.roleByIdEndpoint(id);

        String payload;
        try {
            payload = objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Error al serializar RoleUpdateRequest", ex);
        }

        HttpRequest request = newRequestBuilder(endpoint, token)
                .PUT(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), RoleModel.class);
        } catch (JsonProcessingException ex) {
            throw new RoleApiException(RoleApiException.Kind.UNEXPECTED_RESPONSE, response.statusCode(),
                    "Formato de respuesta de actualización de rol inválido", null, ex);
        }
    }

    @Override
    public void deleteRole(Long id, String token) throws RoleApiException {
        Objects.requireNonNull(id, "id");
        URI endpoint = config.roleByIdEndpoint(id);

        HttpRequest request = newRequestBuilder(endpoint, token)
                .DELETE()
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);
    }

    @Override
    public List<PermissionModel> listPermissions(String token) throws RoleApiException {
        URI endpoint = config.permissionsEndpoint();

        HttpRequest request = newRequestBuilder(endpoint, token)
                .GET()
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), new TypeReference<List<PermissionModel>>() {});
        } catch (JsonProcessingException ex) {
            throw new RoleApiException(RoleApiException.Kind.UNEXPECTED_RESPONSE, response.statusCode(),
                    "Formato de respuesta de permisos inválido", null, ex);
        }
    }

    @Override
    public AssignRoleResponse assignRoleToUser(Long userId, AssignRoleRequest body, String token) throws RoleApiException {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(body, "body");
        URI endpoint = config.userRoleEndpoint(userId);

        String payload;
        try {
            payload = objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Error al serializar AssignRoleRequest", ex);
        }

        HttpRequest request = newRequestBuilder(endpoint, token)
                .PUT(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), AssignRoleResponse.class);
        } catch (JsonProcessingException ex) {
            throw new RoleApiException(RoleApiException.Kind.UNEXPECTED_RESPONSE, response.statusCode(),
                    "Formato de respuesta de asignación inválido", null, ex);
        }
    }

    private HttpRequest.Builder newRequestBuilder(URI endpoint, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(endpoint)
                .timeout(requestTimeout)
                .header("Content-Type", JSON)
                .header("Accept", JSON)
                .header("User-Agent", USER_AGENT);

        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token.trim());
        }

        return builder;
    }

    private HttpResponse<String> send(HttpRequest request) throws RoleApiException {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RoleApiException(RoleApiException.Kind.CONNECTIVITY_ERROR,
                    "La operación de red fue interrumpida", ex);
        } catch (IOException ex) {
            throw new RoleApiException(RoleApiException.Kind.CONNECTIVITY_ERROR,
                    "No se pudo conectar con el servidor: " + ex.getMessage(), ex);
        }
    }

    private void handleErrors(HttpResponse<String> response) throws RoleApiException {
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return;
        }

        String body = response.body();
        String message = extractServerMessage(body);

        if (status == 400) {
            throw new RoleApiException(RoleApiException.Kind.VALIDATION_ERROR, status, message);
        }
        if (status == 401) {
            throw new RoleApiException(RoleApiException.Kind.UNAUTHORIZED, status, message);
        }
        if (status == 403) {
            throw new RoleApiException(RoleApiException.Kind.FORBIDDEN, status, message);
        }
        if (status == 404) {
            throw new RoleApiException(RoleApiException.Kind.NOT_FOUND, status, message);
        }
        if (status == 409) {
            throw new RoleApiException(RoleApiException.Kind.CONFLICT, status, message);
        }
        if (status >= 500) {
            throw new RoleApiException(RoleApiException.Kind.SERVER_ERROR, status, message);
        }

        throw new RoleApiException(RoleApiException.Kind.UNEXPECTED_RESPONSE, status, message);
    }

    private String extractServerMessage(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode validationErrors = root.get("validationErrors");
            if (validationErrors != null && validationErrors.isObject() && validationErrors.size() > 0) {
                List<String> errors = new ArrayList<>();
                validationErrors.fields().forEachRemaining(entry -> {
                    String v = entry.getValue().asText("");
                    if (!v.isBlank()) {
                        errors.add(v);
                    }
                });
                if (!errors.isEmpty()) {
                    return String.join(" ", errors);
                }
            }

            JsonNode msg = root.get("message");
            if (msg != null && !msg.asText("").isBlank()) {
                return msg.asText();
            }
        } catch (JsonProcessingException ignored) {
            // No es un JSON formateado estándar
        }
        return null;
    }
}
