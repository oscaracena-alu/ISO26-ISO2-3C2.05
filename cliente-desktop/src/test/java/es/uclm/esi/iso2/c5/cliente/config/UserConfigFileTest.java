package es.uclm.esi.iso2.c5.cliente.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserConfigFileTest {

    @TempDir
    Path directory;

    @Test
    void createsFileWithDefaultsOnFirstLoad() {
        UserConfigFile configFile = new UserConfigFile(directory);
        assertFalse(Files.exists(configFile.path()));

        Properties properties = configFile.load();

        assertTrue(Files.exists(configFile.path()));
        assertEquals(AppConfig.DEFAULT_BASE_URL,
                properties.getProperty(UserConfigFile.KEY_BASE_URL));
        assertEquals(Long.toString(AppConfig.DEFAULT_CONNECT_TIMEOUT.toSeconds()),
                properties.getProperty(UserConfigFile.KEY_CONNECT_TIMEOUT_SECONDS));
        assertEquals(Long.toString(AppConfig.DEFAULT_REQUEST_TIMEOUT.toSeconds()),
                properties.getProperty(UserConfigFile.KEY_REQUEST_TIMEOUT_SECONDS));
    }

    @Test
    void readsValuesEditedByTheUser() throws IOException {
        UserConfigFile configFile = new UserConfigFile(directory);
        Files.createDirectories(directory);
        Files.writeString(configFile.path(),
                UserConfigFile.KEY_BASE_URL + "=https://ris.hospital.local:8443\n"
                        + UserConfigFile.KEY_CONNECT_TIMEOUT_SECONDS + "=8\n"
                        + UserConfigFile.KEY_REQUEST_TIMEOUT_SECONDS + "=30\n",
                StandardCharsets.UTF_8);

        Properties properties = configFile.load();

        assertEquals("https://ris.hospital.local:8443",
                properties.getProperty(UserConfigFile.KEY_BASE_URL));
        assertEquals("8",
                properties.getProperty(UserConfigFile.KEY_CONNECT_TIMEOUT_SECONDS));
        assertEquals("30",
                properties.getProperty(UserConfigFile.KEY_REQUEST_TIMEOUT_SECONDS));
    }

    @Test
    void preservesExistingFileOnLaterLoads() throws IOException {
        UserConfigFile configFile = new UserConfigFile(directory);
        String custom = UserConfigFile.KEY_BASE_URL + "=http://hospital.local:9090\n";
        Files.createDirectories(directory);
        Files.writeString(configFile.path(), custom, StandardCharsets.UTF_8);

        configFile.load();

        assertEquals(custom, Files.readString(configFile.path(), StandardCharsets.UTF_8));
    }

    @Test
    void fallsBackToDefaultsWhenFileIsMalformed() throws IOException {
        UserConfigFile configFile = new UserConfigFile(directory);
        configFile.load();
        Files.writeString(configFile.path(),
                UserConfigFile.KEY_BASE_URL + "=\\uZZZZ\n", StandardCharsets.UTF_8);

        Properties properties = configFile.load();

        assertEquals(AppConfig.DEFAULT_BASE_URL,
                properties.getProperty(UserConfigFile.KEY_BASE_URL));
    }

    @Test
    void resolvesPathInsideUserDataDirectory() {
        UserConfigFile configFile = UserConfigFile.createDefault();

        assertEquals(UserDataDirectory.resolve(), configFile.path().getParent());
    }
}
