package es.uclm.esi.iso2.c5.cliente.config;

import java.nio.file.Path;
import java.util.Locale;

/**
 * Resuelve el directorio de datos del usuario según el sistema operativo.
 *
 * Es un punto único de decisión compartido por la configuración y el
 * almacén de sesión, de modo que ambos ficheros queden juntos bajo el perfil
 * del usuario.
 */
public final class UserDataDirectory {

    private UserDataDirectory() {
    }

    /**
     * Devuelve el directorio de datos de la aplicación para el usuario actual.
     *
     * @return ruta absoluta del directorio de datos
     */
    public static Path resolve() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String localAppData = System.getenv("LOCALAPPDATA");
        String xdgDataHome = System.getenv("XDG_DATA_HOME");
        Path directory;

        if (os.contains("win") && localAppData != null && !localAppData.isBlank()) {
            directory = Path.of(localAppData, "Radiodiagnostico");
        } else if (os.contains("mac")) {
            directory = Path.of(System.getProperty("user.home"),
                    "Library", "Application Support", "Radiodiagnostico");
        } else if (!os.contains("win") && xdgDataHome != null && !xdgDataHome.isBlank()) {
            directory = Path.of(xdgDataHome, "radiodiagnostico");
        } else {
            directory = Path.of(System.getProperty("user.home"),
                    ".local", "share", "radiodiagnostico");
        }

        return directory.toAbsolutePath().normalize();
    }
}
