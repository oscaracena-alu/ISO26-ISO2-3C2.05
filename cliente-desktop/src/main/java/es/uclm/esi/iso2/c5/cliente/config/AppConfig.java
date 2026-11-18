package es.uclm.esi.iso2.c5.cliente.config;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;

/**
 * Configuración de conexión del cliente de escritorio con la API REST.
 *
 * La URL base se puede sobrescribir mediante la propiedad de sistema
 * {@code radiodiagnostico.api.baseUrl} o la variable de entorno
 * {@code RADIODIAGNOSTICO_API_BASE_URL}. Por defecto se utiliza el servidor
 * local de desarrollo en {@code http://localhost:8080}.
 */
public record AppConfig(URI baseUri, Duration connectTimeout, Duration requestTimeout) {

    public static final String DEFAULT_BASE_URL = "http://localhost:8080";
    public static final String BASE_URL_PROPERTY = "radiodiagnostico.api.baseUrl";
    public static final String BASE_URL_ENV = "RADIODIAGNOSTICO_API_BASE_URL";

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
     * Construye la configuración a partir del entorno de ejecución.
     */
    public static AppConfig fromEnvironment() {
        String configuredUrl = System.getProperty(BASE_URL_PROPERTY);
        if (configuredUrl == null || configuredUrl.isBlank()) {
            configuredUrl = System.getenv(BASE_URL_ENV);
        }
        if (configuredUrl == null || configuredUrl.isBlank()) {
            configuredUrl = DEFAULT_BASE_URL;
        }

        String normalized = configuredUrl.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }

        return new AppConfig(
                URI.create(normalized),
                DEFAULT_CONNECT_TIMEOUT,
                DEFAULT_REQUEST_TIMEOUT);
    }

    /**
     * Endpoint absoluto del caso de uso CU-COM-01.
     */
    public URI loginEndpoint() {
        return baseUri.resolve("/api/v1/auth/login");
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
     * Endpoint de asignación de rol a un usuario (CU-SYS-03).
     */
    public URI userRoleEndpoint(Long userId) {
        Objects.requireNonNull(userId, "userId");
        return baseUri.resolve("/api/v1/users/" + userId + "/role");
    }
}
