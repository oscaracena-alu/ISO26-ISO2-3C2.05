package es.uclm.esi.iso2.c5.cliente.net;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest;
import es.uclm.esi.iso2.c5.cliente.model.PatientDetailModel;
import es.uclm.esi.iso2.c5.cliente.model.PatientResponse;
import es.uclm.esi.iso2.c5.cliente.model.PatientSearchCriteria;
import es.uclm.esi.iso2.c5.cliente.model.PatientSummaryModel;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implementación de {@link PatientApiClient} sobre {@link HttpClient} de Java 21.
 *
 * Consume el contrato del caso de uso CU-ADM-01:
 * {@code POST /api/v1/patients} con cabecera {@code Authorization: Bearer <JWT>}
 * y cuerpo {@link CreatePatientRequest}; responde 201 con {@link PatientResponse}.
 * Los errores HTTP se traducen a {@link PatientApiException.Kind}:
 * 400 (validación), 401, 403, 409 (paciente duplicado) y 5xx.
 */
public class HttpPatientApiClient implements PatientApiClient {

    private static final String JSON = "application/json";
    private static final String USER_AGENT = "Radiodiagnostico-Desktop/0.1";
    private static final String BEARER_PREFIX = "Bearer ";

    private final URI patientsEndpoint;
    private final HttpClient httpClient;
    private final Duration requestTimeout;
    private final ObjectMapper objectMapper;

    public HttpPatientApiClient(URI patientsEndpoint, Duration connectTimeout, Duration requestTimeout) {
        this(patientsEndpoint,
                HttpClient.newBuilder()
                        .connectTimeout(Objects.requireNonNull(connectTimeout, "connectTimeout"))
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build(),
                requestTimeout,
                new ObjectMapper());
    }

    HttpPatientApiClient(URI patientsEndpoint,
                         HttpClient httpClient,
                         Duration requestTimeout,
                         ObjectMapper objectMapper) {
        this.patientsEndpoint = Objects.requireNonNull(patientsEndpoint, "patientsEndpoint");
        if (!patientsEndpoint.isAbsolute()) {
            throw new IllegalArgumentException("El endpoint de pacientes debe ser una URL absoluta");
        }
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.requestTimeout = Objects.requireNonNull(requestTimeout, "requestTimeout");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    public static HttpPatientApiClient create(AppConfig config) {
        Objects.requireNonNull(config, "config");
        return new HttpPatientApiClient(
                config.patientsEndpoint(),
                config.connectTimeout(),
                config.requestTimeout());
    }

    @Override
    public PatientResponse createPatient(CreatePatientRequest request, String bearerToken)
            throws PatientApiException {
        Objects.requireNonNull(request, "request");
        if (bearerToken == null || bearerToken.isBlank()) {
            throw new PatientApiException(
                    PatientApiException.Kind.UNAUTHORIZED,
                    "No hay una sesión activa para realizar la petición");
        }

        PatientResponse created;

        try {
            String body = objectMapper.writeValueAsString(request);
            HttpRequest httpRequest = HttpRequest.newBuilder(patientsEndpoint)
                    .timeout(requestTimeout)
                    .header("Content-Type", JSON)
                    .header("Accept", JSON)
                    .header("User-Agent", USER_AGENT)
                    .header("Authorization", BEARER_PREFIX + bearerToken)
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    httpRequest,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            created = handleResponse(response);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new PatientApiException(
                    PatientApiException.Kind.CONNECTIVITY_ERROR,
                    "La petición de alta de paciente fue interrumpida",
                    ex);
        } catch (IOException ex) {
            throw new PatientApiException(
                    PatientApiException.Kind.CONNECTIVITY_ERROR,
                    "No se pudo conectar con el servidor",
                    ex);
        }

        return created;
    }

    @Override
    public List<PatientSummaryModel> searchPatients(PatientSearchCriteria criteria, String bearerToken)
            throws PatientApiException {
        URI target = buildSearchUri(criteria);
        return executeGet(target, new TypeReference<>() {}, bearerToken);
    }

    @Override
    public PatientDetailModel getPatientById(Long id, String bearerToken) throws PatientApiException {
        Objects.requireNonNull(id, "id");
        URI target = URI.create(patientsEndpoint + "/" + id);
        return executeGet(target, new TypeReference<>() {}, bearerToken);
    }

    @Override
    public PatientDetailModel getPatientByDni(String dni, String bearerToken) throws PatientApiException {
        Objects.requireNonNull(dni, "dni");
        URI target = URI.create(patientsEndpoint + "/by-dni/" + encode(dni.trim()));
        return executeGet(target, new TypeReference<>() {}, bearerToken);
    }

    @Override
    public PatientDetailModel getPatientBySip(String sip, String bearerToken) throws PatientApiException {
        Objects.requireNonNull(sip, "sip");
        URI target = URI.create(patientsEndpoint + "/by-sip/" + encode(sip.trim()));
        return executeGet(target, new TypeReference<>() {}, bearerToken);
    }

    private <T> T executeGet(URI target, TypeReference<T> typeRef, String bearerToken)
            throws PatientApiException {
        if (bearerToken == null || bearerToken.isBlank()) {
            throw new PatientApiException(
                    PatientApiException.Kind.UNAUTHORIZED,
                    "No hay una sesión activa para realizar la petición");
        }

        try {
            HttpRequest httpRequest = HttpRequest.newBuilder(target)
                    .timeout(requestTimeout)
                    .header("Accept", JSON)
                    .header("User-Agent", USER_AGENT)
                    .header("Authorization", BEARER_PREFIX + bearerToken)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    httpRequest,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            int status = response.statusCode();
            if (status < 200 || status >= 300) {
                throw buildError(status, response.body());
            }
            if (response.body() == null || response.body().isBlank()) {
                throw new PatientApiException(
                        PatientApiException.Kind.UNEXPECTED_RESPONSE,
                        status,
                        "El servidor devolvió una respuesta vacía");
            }
            return objectMapper.readValue(response.body(), typeRef);
        } catch (PatientApiException ex) {
            throw ex;
        } catch (JsonProcessingException ex) {
            throw new PatientApiException(
                    PatientApiException.Kind.UNEXPECTED_RESPONSE,
                    200,
                    "La respuesta del servidor no tiene el formato esperado",
                    Map.of(),
                    ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new PatientApiException(
                    PatientApiException.Kind.CONNECTIVITY_ERROR,
                    "La consulta de pacientes fue interrumpida",
                    ex);
        } catch (IOException ex) {
            throw new PatientApiException(
                    PatientApiException.Kind.CONNECTIVITY_ERROR,
                    "No se pudo conectar con el servidor hospitalario",
                    ex);
        }
    }

    private URI buildSearchUri(PatientSearchCriteria criteria) {
        if (criteria == null) {
            return patientsEndpoint;
        }
        List<String> params = new ArrayList<>();
        addQueryParam(params, "dni", criteria.dni());
        addQueryParam(params, "sip", criteria.sip());
        addQueryParam(params, "name", criteria.name());
        addQueryParam(params, "birthDate", criteria.birthDate());
        if (criteria.active() != null) {
            params.add("active=" + criteria.active());
        }
        if (params.isEmpty()) {
            return patientsEndpoint;
        }
        String separator = patientsEndpoint.toString().contains("?") ? "&" : "?";
        return URI.create(patientsEndpoint + separator + String.join("&", params));
    }

    private void addQueryParam(List<String> params, String key, String value) {
        if (value != null && !value.isBlank()) {
            params.add(key + "=" + encode(value.trim()));
        }
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private PatientResponse handleResponse(HttpResponse<String> response) throws PatientApiException {
        int status = response.statusCode();
        String body = response.body();

        if (status < 200 || status >= 300) {
            throw buildError(status, body);
        }

        return parseSuccess(body, status);
    }

    private PatientResponse parseSuccess(String body, int status) throws PatientApiException {
        PatientResponse patient;

        if (body == null || body.isBlank()) {
            throw new PatientApiException(
                    PatientApiException.Kind.UNEXPECTED_RESPONSE,
                    status,
                    "El servidor devolvió una respuesta vacía");
        }

        try {
            patient = objectMapper.readValue(body, PatientResponse.class);
        } catch (JsonProcessingException ex) {
            throw new PatientApiException(
                    PatientApiException.Kind.UNEXPECTED_RESPONSE,
                    status,
                    "La respuesta del servidor no tiene el formato esperado",
                    Map.of(),
                    ex);
        }

        if (patient == null || patient.id() == null || patient.id().isBlank()) {
            throw new PatientApiException(
                    PatientApiException.Kind.UNEXPECTED_RESPONSE,
                    status,
                    "La respuesta del servidor no contiene el paciente creado");
        }

        return patient;
    }

    private PatientApiException buildError(int status, String body) {
        JsonNode root = readJson(body);
        String serverMessage = extractMessage(root);
        Map<String, String> fieldErrors = extractFieldErrors(root);
        PatientApiException error;

        if (status == 400) {
            error = new PatientApiException(
                    PatientApiException.Kind.VALIDATION_ERROR,
                    status,
                    serverMessage != null ? serverMessage : "Los datos del paciente no son válidos",
                    fieldErrors);
        } else if (status == 401) {
            error = new PatientApiException(
                    PatientApiException.Kind.UNAUTHORIZED,
                    status,
                    serverMessage != null ? serverMessage : "Sesión no válida o caducada");
        } else if (status == 403) {
            error = new PatientApiException(
                    PatientApiException.Kind.FORBIDDEN,
                    status,
                    serverMessage != null ? serverMessage : "No tiene permisos para esta operación");
        } else if (status == 404) {
            error = new PatientApiException(
                    PatientApiException.Kind.NOT_FOUND,
                    status,
                    serverMessage != null ? serverMessage : "El paciente solicitado no existe en el sistema");
        } else if (status == 409) {
            error = new PatientApiException(
                    PatientApiException.Kind.DUPLICATE_PATIENT,
                    status,
                    serverMessage != null ? serverMessage : "El paciente ya está registrado");
        } else if (status >= 500) {
            error = new PatientApiException(
                    PatientApiException.Kind.SERVER_ERROR,
                    status,
                    serverMessage != null ? serverMessage : "Error interno del servidor");
        } else {
            error = new PatientApiException(
                    PatientApiException.Kind.UNEXPECTED_RESPONSE,
                    status,
                    serverMessage != null ? serverMessage : "Respuesta HTTP inesperada: " + status);
        }

        return error;
    }

    private JsonNode readJson(String body) {
        JsonNode root = null;

        if (body != null && !body.isBlank()) {
            try {
                root = objectMapper.readTree(body);
            } catch (JsonProcessingException ignored) {
                // El cuerpo no es JSON; se usará el mensaje genérico del código HTTP.
            }
        }

        return root;
    }

    private String extractMessage(JsonNode root) {
        String message = null;

        if (root != null) {
            JsonNode messageNode = root.get("message");
            if (messageNode != null && !messageNode.asText("").isBlank()) {
                message = messageNode.asText();
            }
        }

        return message;
    }

    /**
     * Extrae el objeto {@code validationErrors} ({@code {"campo":"mensaje"}}) del
     * cuerpo de un 400, conservando el orden en que lo envía el servidor.
     */
    private Map<String, String> extractFieldErrors(JsonNode root) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();

        if (root != null) {
            JsonNode validationErrors = root.get("validationErrors");
            if (validationErrors != null && validationErrors.isObject()) {
                validationErrors.fields().forEachRemaining(entry -> {
                    String value = entry.getValue().asText("");
                    if (!value.isBlank()) {
                        fieldErrors.put(entry.getKey(), value);
                    }
                });
            }
        }

        return fieldErrors;
    }
}
