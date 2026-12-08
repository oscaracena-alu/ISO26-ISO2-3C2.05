package es.uclm.esi.iso2.c5.cliente.config;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

/**
 * Configuración de conexión del cliente de escritorio con la API REST.
 *
 * Es un valor inmutable: no lee ficheros ni el entorno directamente. Su
 * resolución (fichero de usuario, variables de entorno, propiedades y valores
 * por defecto) es responsabilidad de {@link AppConfigLoader}.
 */
public record AppConfig(URI baseUri, Duration connectTimeout, Duration requestTimeout) {

    public static final String DEFAULT_BASE_URL = "http://localhost:8080";
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);
    public static final Duration DEFAULT_REQUEST_TIMEOUT = Duration.ofSeconds(15);

    public AppConfig {
        Objects.requireNonNull(baseUri, "baseUri");
        Objects.requireNonNull(connectTimeout, "connectTimeout");
        Objects.requireNonNull(requestTimeout, "requestTimeout");

        String scheme = baseUri.getScheme();
        if (scheme == null
                || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException(
                    "La URL base del servidor debe usar el esquema http o https: " + baseUri);
        }
        if (baseUri.getHost() == null || baseUri.getHost().isBlank()) {
            throw new IllegalArgumentException(
                    "La URL base del servidor no contiene un host válido: " + baseUri);
        }
        if (connectTimeout.isZero() || connectTimeout.isNegative()) {
            throw new IllegalArgumentException("El tiempo de conexión debe ser positivo");
        }
        if (requestTimeout.isZero() || requestTimeout.isNegative()) {
            throw new IllegalArgumentException("El tiempo de petición debe ser positivo");
        }
    }

    /**
     * Endpoint absoluto del caso de uso CU-COM-01.
     */
    public URI loginEndpoint() {
        return baseUri.resolve("/api/v1/auth/login");
    }

    /**
     * Endpoint absoluto del caso de uso CU-ADM-01 (alta de pacientes).
     */
    public URI patientsEndpoint() {
        return baseUri.resolve("/api/v1/patients");
    }

    /**
     * Endpoint base de catálogo de roles (CU-SYS-03).
     */
    public URI rolesEndpoint() {
        return baseUri.resolve("/api/v1/roles");
    }

    /**
     * Endpoint para consultar, actualizar o eliminar un rol por ID (CU-SYS-03).
     */
    public URI roleByIdEndpoint(Long id) {
        Objects.requireNonNull(id, "id");
        return baseUri.resolve("/api/v1/roles/" + id);
    }

    /**
     * Endpoint del catálogo de permisos del sistema (CU-SYS-03).
     */
    public URI permissionsEndpoint() {
        return baseUri.resolve("/api/v1/permissions");
    }

    /**
     * Endpoint base del catálogo de tipos de prueba (CU-SYS-02).
     */
    public URI proceduresEndpoint() {
        return baseUri.resolve("/api/v1/procedures");
    }

    /**
     * Endpoint para consultar o actualizar un tipo de prueba por ID (CU-SYS-02).
     */
    public URI procedureByIdEndpoint(Long id) {
        Objects.requireNonNull(id, "id");
        return baseUri.resolve("/api/v1/procedures/" + id);
    }

    /**
     * Endpoint de búsqueda por denominación (CU-SYS-02).
     */
    public URI proceduresSearchEndpoint(String name) {
        Objects.requireNonNull(name, "name");
        String encoded = URLEncoder.encode(name.trim(), StandardCharsets.UTF_8)
                .replace("+", "%20");
        return baseUri.resolve("/api/v1/procedures/search?name=" + encoded);
    }

    /**
     * Endpoint de filtrado por estado (CU-SYS-02).
     */
    public URI proceduresByStatusEndpoint(boolean active) {
        return baseUri.resolve("/api/v1/procedures/status/" + active);
    }

    /**
     * Endpoint absoluto del caso de uso CU-MED-01 (prescripción de pruebas).
     */
    public URI prescriptionsEndpoint() {
        return baseUri.resolve("/api/v1/prescriptions");
    }

    /**
     * Endpoint absoluto del caso de uso CU-ADM-04 (asignación de citas).
     */
    public URI appointmentsEndpoint() {
        return baseUri.resolve("/api/v1/appointments");
    }

    /**
     * Endpoint absoluto del caso de uso CU-MED-05 (registro de realización e incidencias).
     */
    public URI studyExecutionEndpoint(Long appointmentId) {
        return baseUri.resolve("/api/v1/appointments/" + appointmentId + "/execution");
    }

    /**
     * Endpoint de listado de estudios de imagen e informes de un paciente (CU-MED-07).
     */
    public URI patientImagingStudiesEndpoint(Long patientId) {
        Objects.requireNonNull(patientId, "patientId");
        return baseUri.resolve("/api/v1/patients/" + patientId + "/imaging-studies");
    }

    /**
     * Endpoint de detalle DICOM de un estudio (CU-MED-07).
     *
     * El UID se codifica para que pueda viajar con seguridad en la ruta.
     */
    public URI dicomStudyEndpoint(String studyUid) {
        Objects.requireNonNull(studyUid, "studyUid");
        String encoded = URLEncoder.encode(studyUid.trim(), StandardCharsets.UTF_8)
                .replace("+", "%20");
        return baseUri.resolve("/api/v1/imaging-studies/" + encoded + "/dicom");
    }
}
