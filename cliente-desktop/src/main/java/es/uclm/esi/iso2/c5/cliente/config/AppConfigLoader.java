package es.uclm.esi.iso2.c5.cliente.config;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import java.util.Properties;

/**
 * Resuelve la configuración efectiva del cliente.
 *
 * Orden de preferencia, de mayor a menor prioridad:
 * 
 *     propiedades de sistema ({@code -D...}), útiles para pruebas y lanzamientos puntuales;
 *     variables de entorno, alternativa habitual en despliegues y CI;
 *     fichero {@code config.properties} del usuario, creado automáticamente;
 *     valores por defecto de {@link AppConfig}.
 * 
 */
public final class AppConfigLoader {

    public static final String BASE_URL_PROPERTY = "radiodiagnostico.api.baseUrl";
    public static final String BASE_URL_ENV = "RADIODIAGNOSTICO_API_BASE_URL";
    public static final String CONNECT_TIMEOUT_PROPERTY =
            "radiodiagnostico.api.connectTimeoutSeconds";
    public static final String CONNECT_TIMEOUT_ENV =
            "RADIODIAGNOSTICO_API_CONNECT_TIMEOUT_SECONDS";
    public static final String REQUEST_TIMEOUT_PROPERTY =
            "radiodiagnostico.api.requestTimeoutSeconds";
    public static final String REQUEST_TIMEOUT_ENV =
            "RADIODIAGNOSTICO_API_REQUEST_TIMEOUT_SECONDS";

    private final UserConfigFile configFile;

    public AppConfigLoader(UserConfigFile configFile) {
        this.configFile = Objects.requireNonNull(configFile, "configFile");
    }

    /**
     * Crea un cargador usando el fichero de configuración del usuario.
     */
    public static AppConfigLoader createDefault() {
        return new AppConfigLoader(UserConfigFile.createDefault());
    }

    /**
     * Carga y valida la configuración efectiva.
     *
     * @return configuración inmutable lista para usar
     */
    public AppConfig load() {
        Properties properties = configFile.load();

        String baseUrl = resolve(BASE_URL_PROPERTY, BASE_URL_ENV,
                properties.getProperty(UserConfigFile.KEY_BASE_URL),
                AppConfig.DEFAULT_BASE_URL);
        long connectSeconds = resolveSeconds(CONNECT_TIMEOUT_PROPERTY, CONNECT_TIMEOUT_ENV,
                properties.getProperty(UserConfigFile.KEY_CONNECT_TIMEOUT_SECONDS),
                AppConfig.DEFAULT_CONNECT_TIMEOUT.toSeconds(), CONNECT_TIMEOUT_PROPERTY);
        long requestSeconds = resolveSeconds(REQUEST_TIMEOUT_PROPERTY, REQUEST_TIMEOUT_ENV,
                properties.getProperty(UserConfigFile.KEY_REQUEST_TIMEOUT_SECONDS),
                AppConfig.DEFAULT_REQUEST_TIMEOUT.toSeconds(), REQUEST_TIMEOUT_PROPERTY);

        return new AppConfig(
                normalize(baseUrl),
                Duration.ofSeconds(connectSeconds),
                Duration.ofSeconds(requestSeconds));
    }

    private static String resolve(String property, String environment,
                                  String fileValue, String defaultValue) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            value = System.getenv(environment);
        }
        if (value == null || value.isBlank()) {
            value = fileValue;
        }
        if (value == null || value.isBlank()) {
            value = defaultValue;
        }
        return value.trim();
    }

    private static long resolveSeconds(String property, String environment,
                                       String fileValue, long defaultValue, String label) {
        String raw = resolve(property, environment, fileValue, Long.toString(defaultValue));
        long seconds;

        try {
            seconds = Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "El valor de " + label + " debe ser un número entero de segundos: " + raw, ex);
        }

        if (seconds <= 0) {
            throw new IllegalArgumentException(
                    "El valor de " + label + " debe ser positivo: " + seconds);
        }

        return seconds;
    }

    private static URI normalize(String baseUrl) {
        String normalized = baseUrl.trim();
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return URI.create(normalized);
    }
}
