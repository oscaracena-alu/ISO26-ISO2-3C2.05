package es.uclm.esi.iso2.c5.cliente.net;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureFilter;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureModel;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureUpdateRequest;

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
 * Implementación de {@link ProcedureApiClient} basada en {@link HttpClient} de
 * Java 21 y Jackson.
 */
public class HttpProcedureApiClient implements ProcedureApiClient {

    private static final String JSON = "application/json";
    private static final String USER_AGENT = "Radiodiagnostico-Desktop/0.1";

    private final AppConfig config;
    private final HttpClient httpClient;
    private final Duration requestTimeout;
    private final ObjectMapper objectMapper;

    public HttpProcedureApiClient(AppConfig config) {
        this(config,
                HttpClient.newBuilder()
                        .connectTimeout(Objects.requireNonNull(config, "config").connectTimeout())
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build(),
                config.requestTimeout(),
                new ObjectMapper());
    }

    HttpProcedureApiClient(AppConfig config,
                           HttpClient httpClient,
                           Duration requestTimeout,
                           ObjectMapper objectMapper) {
        this.config = Objects.requireNonNull(config, "config");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.requestTimeout = Objects.requireNonNull(requestTimeout, "requestTimeout");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    @Override
    public List<ProcedureModel> listProcedures(ProcedureFilter filter, String token) throws ProcedureApiException {
        ProcedureFilter criteria = filter != null ? filter : ProcedureFilter.empty();
        URI endpoint = resolveListEndpoint(criteria);

        HttpRequest request = newRequestBuilder(endpoint, token)
                .GET()
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), new TypeReference<List<ProcedureModel>>() {});
        } catch (JsonProcessingException ex) {
            throw new ProcedureApiException(ProcedureApiException.Kind.UNEXPECTED_RESPONSE,
                    response.statusCode(), "Formato de respuesta del catálogo de tipos de prueba inválido",
                    null, ex);
        }
    }

    @Override
    public ProcedureModel createProcedure(ProcedureCreateRequest body, String token) throws ProcedureApiException {
        Objects.requireNonNull(body, "body");
        URI endpoint = config.proceduresEndpoint();

        HttpRequest request = newRequestBuilder(endpoint, token)
                .POST(HttpRequest.BodyPublishers.ofString(serialize(body, "ProcedureCreateRequest"),
                        StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), ProcedureModel.class);
        } catch (JsonProcessingException ex) {
            throw new ProcedureApiException(ProcedureApiException.Kind.UNEXPECTED_RESPONSE,
                    response.statusCode(), "Formato de respuesta de creación de tipo de prueba inválido",
                    null, ex);
        }
    }

    @Override
    public ProcedureModel updateProcedure(Long id,
                                          ProcedureUpdateRequest body,
                                          String token) throws ProcedureApiException {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(body, "body");
        URI endpoint = config.procedureByIdEndpoint(id);

        HttpRequest request = newRequestBuilder(endpoint, token)
                .PUT(HttpRequest.BodyPublishers.ofString(serialize(body, "ProcedureUpdateRequest"),
                        StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), ProcedureModel.class);
        } catch (JsonProcessingException ex) {
            throw new ProcedureApiException(ProcedureApiException.Kind.UNEXPECTED_RESPONSE,
                    response.statusCode(), "Formato de respuesta de actualización de tipo de prueba inválido",
                    null, ex);
        }
    }

    private URI resolveListEndpoint(ProcedureFilter filter) {
        if (filter.hasName()) {
            return config.proceduresSearchEndpoint(filter.name());
        }
        if (filter.hasActive()) {
            return config.proceduresByStatusEndpoint(filter.active());
        }
        return config.proceduresEndpoint();
    }

    private String serialize(Object body, String dtoName) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Error al serializar " + dtoName, ex);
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

    private HttpResponse<String> send(HttpRequest request) throws ProcedureApiException {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ProcedureApiException(ProcedureApiException.Kind.CONNECTIVITY_ERROR,
                    "La operación de red fue interrumpida", ex);
        } catch (IOException ex) {
            throw new ProcedureApiException(ProcedureApiException.Kind.CONNECTIVITY_ERROR,
                    "No se pudo conectar con el servidor: " + ex.getMessage(), ex);
        }
    }

    private void handleErrors(HttpResponse<String> response) throws ProcedureApiException {
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return;
        }

        String message = extractServerMessage(response.body());

        if (status == 400) {
            throw new ProcedureApiException(ProcedureApiException.Kind.VALIDATION_ERROR, status, message);
        }
        if (status == 401) {
            throw new ProcedureApiException(ProcedureApiException.Kind.UNAUTHORIZED, status, message);
        }
        if (status == 403) {
            throw new ProcedureApiException(ProcedureApiException.Kind.FORBIDDEN, status, message);
        }
        if (status == 404) {
            throw new ProcedureApiException(ProcedureApiException.Kind.NOT_FOUND, status, message);
        }
        if (status == 409) {
            throw new ProcedureApiException(ProcedureApiException.Kind.CONFLICT, status, message);
        }
        if (status >= 500) {
            throw new ProcedureApiException(ProcedureApiException.Kind.SERVER_ERROR, status, message);
        }

        throw new ProcedureApiException(ProcedureApiException.Kind.UNEXPECTED_RESPONSE, status, message);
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
                    String value = entry.getValue().asText("");
                    if (!value.isBlank()) {
                        errors.add(value);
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
            // El cuerpo no sigue el formato estándar de error del servidor.
        }
        return null;
    }
}
