package es.uclm.esi.iso2.c5.cliente.net;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionResponseDTO;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

/**
 * Implementación HTTP de {@link StudyExecutionApiClient} usando JDK 21 HttpClient y Jackson (D-032).
 */
public class HttpStudyExecutionApiClient implements StudyExecutionApiClient {

    private static final String JSON = "application/json";
    private static final String USER_AGENT = "Radiodiagnostico-Desktop/0.1";

    private final AppConfig config;
    private final HttpClient httpClient;
    private final Duration requestTimeout;
    private final ObjectMapper objectMapper;

    public HttpStudyExecutionApiClient(AppConfig config) {
        this(config,
                HttpClient.newBuilder()
                        .connectTimeout(Objects.requireNonNull(config, "config").connectTimeout())
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build(),
                config.requestTimeout(),
                new ObjectMapper());
    }

    public HttpStudyExecutionApiClient(AppConfig config,
                                       HttpClient httpClient,
                                       Duration requestTimeout,
                                       ObjectMapper objectMapper) {
        this.config = Objects.requireNonNull(config, "config");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.requestTimeout = Objects.requireNonNull(requestTimeout, "requestTimeout");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    @Override
    public StudyExecutionResponseDTO recordExecution(Long appointmentId,
                                                     StudyExecutionRequestDTO request,
                                                     String token) throws StudyExecutionApiException {
        Objects.requireNonNull(appointmentId, "appointmentId");
        Objects.requireNonNull(request, "request");

        URI endpoint = config.studyExecutionEndpoint(appointmentId);
        String payload = serialize(request);

        HttpRequest.Builder builder = HttpRequest.newBuilder(endpoint)
                .timeout(requestTimeout)
                .header("Content-Type", JSON)
                .header("Accept", JSON)
                .header("User-Agent", USER_AGENT);
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token.trim());
        }

        HttpRequest httpRequest = builder
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(httpRequest);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), StudyExecutionResponseDTO.class);
        } catch (JsonProcessingException ex) {
            throw new StudyExecutionApiException(
                    StudyExecutionApiException.Kind.UNEXPECTED_RESPONSE,
                    response.statusCode(),
                    "Formato de respuesta de ejecución inválido",
                    null,
                    ex);
        }
    }

    private String serialize(StudyExecutionRequestDTO request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Error al serializar StudyExecutionRequestDTO", ex);
        }
    }

    private HttpResponse<String> send(HttpRequest httpRequest) throws StudyExecutionApiException {
        try {
            return httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new StudyExecutionApiException(
                    StudyExecutionApiException.Kind.CONNECTIVITY_ERROR,
                    "Petición interrumpida",
                    ex);
        } catch (IOException ex) {
            throw new StudyExecutionApiException(
                    StudyExecutionApiException.Kind.CONNECTIVITY_ERROR,
                    "No se pudo conectar con el servidor",
                    ex);
        }
    }

    private void handleErrors(HttpResponse<String> response) throws StudyExecutionApiException {
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return;
        }
        String serverMsg = extractMessage(response.body());
        StudyExecutionApiException.Kind kind = switch (status) {
            case 400 -> StudyExecutionApiException.Kind.VALIDATION_ERROR;
            case 401 -> StudyExecutionApiException.Kind.UNAUTHORIZED;
            case 403 -> StudyExecutionApiException.Kind.FORBIDDEN;
            case 404 -> StudyExecutionApiException.Kind.NOT_FOUND;
            case 409 -> StudyExecutionApiException.Kind.CONFLICT;
            default -> status >= 500
                    ? StudyExecutionApiException.Kind.SERVER_ERROR
                    : StudyExecutionApiException.Kind.UNEXPECTED_RESPONSE;
        };
        throw new StudyExecutionApiException(kind, status, serverMsg);
    }

    private String extractMessage(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            if (root.hasNonNull("message")) {
                return root.get("message").asText();
            }
        } catch (JsonProcessingException ignored) {
            // Cuerpo no JSON
        }
        return null;
    }
}
