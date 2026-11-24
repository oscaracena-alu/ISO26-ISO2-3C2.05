package es.uclm.esi.iso2.c5.cliente.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

/**
 * Fichero de configuración del usuario.
 *
 * Si el fichero no existe, se crea automáticamente en la primera ejecución
 * con los valores por defecto y unas cabeceras explicativas. Las claves son
 * simples de editar a mano y no requieren recompilar el cliente.
 */
public final class UserConfigFile {

    public static final String FILE_NAME = "config.properties";
    public static final String KEY_BASE_URL = "api.baseUrl";
    public static final String KEY_CONNECT_TIMEOUT_SECONDS = "api.connectTimeoutSeconds";
    public static final String KEY_REQUEST_TIMEOUT_SECONDS = "api.requestTimeoutSeconds";

    private final Path directory;
    private final Properties defaults;

    public UserConfigFile(Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory")
                .toAbsolutePath().normalize();
        this.defaults = buildDefaults();
    }

    /**
     * Crea el fichero de configuración en el directorio de datos del usuario.
     */
    public static UserConfigFile createDefault() {
        return new UserConfigFile(UserDataDirectory.resolve());
    }

    /**
     * Ruta completa del fichero de configuración.
     */
    public Path path() {
        return directory.resolve(FILE_NAME);
    }

    /**
     * Carga la configuración, creando el fichero con los valores por defecto
     * si todavía no existe.
     *
     * @return propiedades efectivas, con los valores por defecto como base
     */
    public Properties load() {
        Path configPath = path();
        if (Files.notExists(configPath)) {
            createWithDefaults(configPath);
        }

        Properties result = new Properties();
        result.putAll(defaults);
        result.putAll(read(configPath));
        return result;
    }

    private Properties read(Path configPath) {
        Properties stored = new Properties();
        try (Reader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
            stored.load(reader);
        } catch (IOException | IllegalArgumentException ignored) {
            // Fichero ilegible o mal formado: se conservan los valores por defecto.
        }
        return stored;
    }

    private void createWithDefaults(Path configPath) {
        try {
            Path parent = configPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(configPath, StandardCharsets.UTF_8)) {
                defaults.store(writer,
                        "Configuración del cliente de escritorio de Radiodiagnóstico");
            }
        } catch (IOException ignored) {
            // Mejor esfuerzo: la aplicación continúa con los valores en memoria.
        }
    }

    private static Properties buildDefaults() {
        Properties defaults = new Properties();
        defaults.setProperty(KEY_BASE_URL, AppConfig.DEFAULT_BASE_URL);
        defaults.setProperty(KEY_CONNECT_TIMEOUT_SECONDS,
                Long.toString(AppConfig.DEFAULT_CONNECT_TIMEOUT.toSeconds()));
        defaults.setProperty(KEY_REQUEST_TIMEOUT_SECONDS,
                Long.toString(AppConfig.DEFAULT_REQUEST_TIMEOUT.toSeconds()));
        return defaults;
    }
}
