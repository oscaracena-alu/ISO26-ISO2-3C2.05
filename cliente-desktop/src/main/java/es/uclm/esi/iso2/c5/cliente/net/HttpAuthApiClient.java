package es.uclm.esi.iso2.c5.cliente.net;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.AuthResponse;
import es.uclm.esi.iso2.c5.cliente.model.LoginRequest;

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
 * Implementación de {@link AuthApiClient} sobre {@link HttpClient} de Java 21.
 *
 * Consume exactamente el contrato acordado con el servidor:
 * {@code POST /api/v1/auth/login} con {@code {"username","password"}} y
 * respuesta {@code {"token","role","name"}}. Los errores HTTP se traducen a
 * {@link AuthException.Kind} para que la vista muestre alertas adecuadas.
 */
public class HttpAuthApiClient implements AuthApiClient {

    private static final String JSON = "application/json";
    private static final String USER_AGENT = "Radiodiagnostico-Desktop/0.1";

    private final URI loginEndpoint;
    private final HttpClient httpClient;
    private final Duration requestTimeout;
    private final ObjectMapper objectMapper;

    public HttpAuthApiClient(URI loginEndpoint, Duration connectTimeout, Duration requestTimeout) {
        this(loginEndpoint,
                HttpClient.newBuilder()
                        .connectTimeout(Objects.requireNonNull(connectTimeout, "connectTimeout"))
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build(),
                requestTimeout,
                new ObjectMapper());
    }

    HttpAuthApiClient(URI loginEndpoint,
                      HttpClient httpClient,
                      Duration requestTimeout,
                      ObjectMapper objectMapper) {
        this.loginEndpoint = Objects.requireNonNull(loginEndpoint, "loginEndpoint");
        if (!loginEndpoint.isAbsolute()) {
            throw new IllegalArgumentException("El endpoint de login debe ser una URL absoluta");
        }
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.requestTimeout = Objects.requireNonNull(requestTimeout, "requestTimeout");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    public static HttpAuthApiClient create(AppConfig config) {
        Objects.requireNonNull(config, "config");
        return new HttpAuthApiClient(
                config.loginEndpoint(),
                config.connectTimeout(),
                config.requestTimeout());
    }

    @Override
    public AuthResponse login(LoginRequest request) throws AuthException {
        Objects.requireNonNull(request, "request");

        try {
            String body = objectMapper.writeValueAsString(request);
            HttpRequest httpRequest = HttpRequest.newBuilder(loginEndpoint)
                    .timeout(requestTimeout)
                    .header("Content-Type", JSON)
                    .header("Accept", JSON)
                    .header("User-Agent", USER_AGENT)
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    httpRequest,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            return handleResponse(response);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AuthException(
                    AuthException.Kind.CONNECTIVITY_ERROR,
                    "La petición de autenticación fue interrumpida",
                    ex);
        } catch (IOException ex) {
            throw new AuthException(
                    AuthException.Kind.CONNECTIVITY_ERROR,
                    "No se pudo conectar con el servidor de autenticación",
                    ex);
        }
    }

    private AuthResponse handleResponse(HttpResponse<String> response) throws AuthException {
        int status = response.statusCode();
        String body = response.body();

        if (status >= 200 && status < 300) {
            return parseSuccess(body, status);
        }

        String serverMessage = extractServerMessage(body);

        if (status == 400) {
            throw new AuthException(
                    AuthException.Kind.VALIDATION_ERROR,
                    status,
                    serverMessage != null ? serverMessage : "Los datos introducidos no son válidos");
        }
        if (status == 401) {
            throw new AuthException(
                    AuthException.Kind.INVALID_CREDENTIALS,
                    status,
                    serverMessage != null ? serverMessage : "Credenciales no válidas");
        }
        if (status == 403) {
            throw new AuthException(
                    AuthException.Kind.ACCOUNT_LOCKED,
                    status,
                    serverMessage != null ? serverMessage : "La cuenta se encuentra bloqueada o inactiva");
        }
        if (status >= 500) {
            throw new AuthException(
                    AuthException.Kind.SERVER_ERROR,
                    status,
                    serverMessage != null ? serverMessage : "Error interno del servidor");
        }

        throw new AuthException(
                AuthException.Kind.UNEXPECTED_RESPONSE,
                status,
                serverMessage != null ? serverMessage : "Respuesta HTTP inesperada: " + status);
    }

    private AuthResponse parseSuccess(String body, int status) throws AuthException {
        if (body == null || body.isBlank()) {
            throw new AuthException(
                    AuthException.Kind.UNEXPECTED_RESPONSE,
                    status,
                    "El servidor devolvió una respuesta vacía");
        }
        try {
            AuthResponse response = objectMapper.readValue(body, AuthResponse.class);
            if (response == null || response.token() == null || response.token().isBlank()) {
                throw new AuthException(
                        AuthException.Kind.UNEXPECTED_RESPONSE,
                        status,
                        "La respuesta del servidor no contiene un token válido");
            }
            return response;
        } catch (JsonProcessingException ex) {
            throw new AuthException(
                    AuthException.Kind.UNEXPECTED_RESPONSE,
                    status,
                    "La respuesta del servidor no tiene el formato esperado",
                    ex);
        }
    }

    /**
     * Extrae el mensaje legible del cuerpo de error del servidor. Si el error es
     * de validación, concatena los mensajes por campo.
     */
    private String extractServerMessage(String body) {
        String message = null;

        if (body != null && !body.isBlank()) {
            try {
                JsonNode root = objectMapper.readTree(body);
                message = extractValidationMessage(root);
                if (message == null) {
                    message = extractMessage(root);
                }
            } catch (JsonProcessingException ignored) {
                // El cuerpo no es JSON; se usará el mensaje genérico del código HTTP.
            }
        }

        return message;
    }

    private String extractValidationMessage(JsonNode root) {
        String message = null;
        JsonNode validationErrors = root.get("validationErrors");

        if (validationErrors != null && validationErrors.isObject() && validationErrors.size() > 0) {
            List<String> messages = new ArrayList<>();
            validationErrors.fields().forEachRemaining(entry -> {
                String value = entry.getValue().asText("");
                if (!value.isBlank()) {
                    messages.add(value);
                }
            });
            if (!messages.isEmpty()) {
                message = String.join(" ", messages);
            }
        }

        return message;
    }

    private String extractMessage(JsonNode root) {
        JsonNode messageNode = root.get("message");
        return messageNode != null && !messageNode.asText("").isBlank()
                ? messageNode.asText()
                : null;
    }
}
