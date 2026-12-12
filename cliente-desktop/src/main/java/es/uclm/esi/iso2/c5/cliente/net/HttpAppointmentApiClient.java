package es.uclm.esi.iso2.c5.cliente.net;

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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentCreateRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentRescheduleRequest;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;

/**
 * Implementación HTTP de {@link AppointmentApiClient} usando Java 21 HttpClient y Jackson.
 */
public class HttpAppointmentApiClient implements AppointmentApiClient {

    private static final String JSON = "application/json";
    private static final String USER_AGENT = "Radiodiagnostico-Desktop/0.1";

    private final AppConfig config;
    private final HttpClient httpClient;
    private final Duration requestTimeout;
    private final ObjectMapper objectMapper;

    public HttpAppointmentApiClient(AppConfig config) {
        this(config,
                HttpClient.newBuilder()
                        .connectTimeout(Objects.requireNonNull(config, "config").connectTimeout())
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build(),
                config.requestTimeout(),
                new ObjectMapper());
    }
    private static ObjectMapper defaultObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.findAndRegisterModules();
        return mapper;
    }

    HttpAppointmentApiClient(AppConfig config,
                             HttpClient httpClient,
                             Duration requestTimeout,
                             ObjectMapper objectMapper) {
        this.config = Objects.requireNonNull(config, "config");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.requestTimeout = Objects.requireNonNull(requestTimeout, "requestTimeout");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    @Override
    public AppointmentResponseDTO assignAppointment(AppointmentCreateRequestDTO request, String token)
            throws AppointmentApiException {
        Objects.requireNonNull(request, "request");
        URI endpoint = config.appointmentsEndpoint();

        String payload = serialize(request);
        HttpRequest httpRequest = newRequestBuilder(endpoint, token)
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(httpRequest);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), AppointmentResponseDTO.class);
        } catch (JsonProcessingException ex) {
            throw new AppointmentApiException(AppointmentApiException.Kind.UNEXPECTED_RESPONSE,
                    response.statusCode(),
                    "Formato de respuesta de cita inválido",
                    null, ex);
        }
    }

    private String serialize(AppointmentCreateRequestDTO request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Error al serializar AppointmentCreateRequestDTO", ex);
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

    private HttpResponse<String> send(HttpRequest request) throws AppointmentApiException {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AppointmentApiException(AppointmentApiException.Kind.CONNECTIVITY_ERROR,
                    "La operación de red fue interrumpida", ex);
        } catch (IOException ex) {
            throw new AppointmentApiException(AppointmentApiException.Kind.CONNECTIVITY_ERROR,
                    "No se pudo conectar con el servidor: " + ex.getMessage(), ex);
        }
    }

    private void handleErrors(HttpResponse<String> response) throws AppointmentApiException {
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return;
        }

        String message = extractServerMessage(response.body());

        if (status == 400) {
            throw new AppointmentApiException(AppointmentApiException.Kind.VALIDATION_ERROR, status, message);
        }
        if (status == 401) {
            throw new AppointmentApiException(AppointmentApiException.Kind.UNAUTHORIZED, status, message);
        }
        if (status == 403) {
            throw new AppointmentApiException(AppointmentApiException.Kind.FORBIDDEN, status, message);
        }
        if (status == 404) {
            throw new AppointmentApiException(AppointmentApiException.Kind.NOT_FOUND, status, message);
        }
        if (status == 409) {
            throw new AppointmentApiException(AppointmentApiException.Kind.CONFLICT, status, message);
        }
        if (status >= 500) {
            throw new AppointmentApiException(AppointmentApiException.Kind.SERVER_ERROR, status, message);
        }

        throw new AppointmentApiException(AppointmentApiException.Kind.UNEXPECTED_RESPONSE, status, message);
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
            // No es JSON estándar de error.
        }
        return null;
    }
    @Override
    public AppointmentResponseDTO rescheduleAppointment(Long appointmentId,
                                                        AppointmentRescheduleRequest request,
                                                        String token)
            throws AppointmentApiException {
        if (appointmentId == null || appointmentId <= 0) {
            throw new IllegalArgumentException("appointmentId must be positive");
        }
        Objects.requireNonNull(request, "request");

        URI endpoint = resolveRescheduleUri(appointmentId);
        String payload = serializeObject(request);
        HttpRequest httpRequest = newRequestBuilder(endpoint, token)
                .PUT(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = send(httpRequest);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), AppointmentResponseDTO.class);
        } catch (JsonProcessingException ex) {
            throw new AppointmentApiException(AppointmentApiException.Kind.UNEXPECTED_RESPONSE,
                    response.statusCode(),
                    "Formato de respuesta de cita inválido",
                    null, ex);
        }
    }

    private URI resolveRescheduleUri(Long appointmentId) {
        String raw = config.appointmentsEndpoint().toString().replaceAll("/+$", "");
        return URI.create(raw + "/" + appointmentId + "/reschedule");
    }

    private String serializeObject(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Error al serializar petición de cita", ex);
        }
    }
}
