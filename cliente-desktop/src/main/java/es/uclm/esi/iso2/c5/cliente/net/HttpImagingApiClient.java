package es.uclm.esi.iso2.c5.cliente.net;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.cliente.config.AppConfig;
import es.uclm.esi.iso2.c5.cliente.model.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.cliente.model.ImagingStudySummaryDTO;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Implementación HTTP de {@link ImagingApiClient} usando JDK 21 HttpClient y Jackson (D-032).
 *
 * Obtiene el token JWT de {@link TokenStore} y lo envía como {@code Authorization: Bearer <token>}
 * en cada petición.
 */
public class HttpImagingApiClient implements ImagingApiClient {

    private static final String JSON = "application/json";
    private static final String USER_AGENT = "Radiodiagnostico-Desktop/0.1";

    private final AppConfig config;
    private final TokenStore tokenStore;
    private final HttpClient httpClient;
    private final Duration requestTimeout;
    private final ObjectMapper objectMapper;

    public HttpImagingApiClient(AppConfig config, TokenStore tokenStore) {
        this(config,
                tokenStore,
                HttpClient.newBuilder()
                        .connectTimeout(Objects.requireNonNull(config, "config").connectTimeout())
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build(),
                config.requestTimeout(),
                new ObjectMapper());
    }

    public HttpImagingApiClient(AppConfig config,
                                TokenStore tokenStore,
                                HttpClient httpClient,
                                Duration requestTimeout,
                                ObjectMapper objectMapper) {
        this.config = Objects.requireNonNull(config, "config");
        this.tokenStore = Objects.requireNonNull(tokenStore, "tokenStore");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.requestTimeout = Objects.requireNonNull(requestTimeout, "requestTimeout");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    @Override
    public List<ImagingStudySummaryDTO> getPatientImagingStudies(Long patientId)
            throws ImagingApiException {
        Objects.requireNonNull(patientId, "patientId");

        HttpRequest request = newRequestBuilder(config.patientImagingStudiesEndpoint(patientId))
                .GET()
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(),
                    new TypeReference<List<ImagingStudySummaryDTO>>() {});
        } catch (JsonProcessingException ex) {
            throw new ImagingApiException(
                    ImagingApiException.Kind.UNEXPECTED_RESPONSE,
                    response.statusCode(),
                    "Formato de respuesta de estudios de imagen inválido",
                    null,
                    ex);
        }
    }

    @Override
    public DicomStudyDetailDTO getDicomStudyDetail(String studyUid) throws ImagingApiException {
        Objects.requireNonNull(studyUid, "studyUid");

        HttpRequest request = newRequestBuilder(config.dicomStudyEndpoint(studyUid))
                .GET()
                .build();

        HttpResponse<String> response = send(request);
        handleErrors(response);

        try {
            return objectMapper.readValue(response.body(), DicomStudyDetailDTO.class);
        } catch (JsonProcessingException ex) {
            throw new ImagingApiException(
                    ImagingApiException.Kind.UNEXPECTED_RESPONSE,
                    response.statusCode(),
                    "Formato de respuesta de estudio DICOM inválido",
                    null,
                    ex);
        }
    }

    private HttpRequest.Builder newRequestBuilder(URI endpoint) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(endpoint)
                .timeout(requestTimeout)
                .header("Accept", JSON)
                .header("User-Agent", USER_AGENT);

        currentToken().ifPresent(token -> builder.header("Authorization", "Bearer " + token));
        return builder;
    }

    private java.util.Optional<String> currentToken() {
        return tokenStore.load()
                .map(SessionToken::token)
                .filter(token -> token != null && !token.isBlank())
                .map(String::trim);
    }

    private HttpResponse<String> send(HttpRequest request) throws ImagingApiException {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ImagingApiException(
                    ImagingApiException.Kind.CONNECTIVITY_ERROR,
                    "Petición interrumpida",
                    ex);
        } catch (IOException ex) {
            throw new ImagingApiException(
                    ImagingApiException.Kind.CONNECTIVITY_ERROR,
                    "No se pudo conectar con el servidor",
                    ex);
        }
    }

    private void handleErrors(HttpResponse<String> response) throws ImagingApiException {
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return;
        }

        String serverMessage = extractMessage(response.body());
        ImagingApiException.Kind kind = switch (status) {
            case 400 -> ImagingApiException.Kind.VALIDATION_ERROR;
            case 401 -> ImagingApiException.Kind.UNAUTHORIZED;
            case 403 -> ImagingApiException.Kind.FORBIDDEN;
            case 404 -> ImagingApiException.Kind.NOT_FOUND;
            default -> status >= 500
                    ? ImagingApiException.Kind.SERVER_ERROR
                    : ImagingApiException.Kind.UNEXPECTED_RESPONSE;
        };
        throw new ImagingApiException(kind, status, serverMessage);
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
