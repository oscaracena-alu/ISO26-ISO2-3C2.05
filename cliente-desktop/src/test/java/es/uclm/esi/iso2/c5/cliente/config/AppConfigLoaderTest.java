package es.uclm.esi.iso2.c5.cliente.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigLoaderTest {

    @TempDir
    Path directory;

    @AfterEach
    void clearProperties() {
        System.clearProperty(AppConfigLoader.BASE_URL_PROPERTY);
        System.clearProperty(AppConfigLoader.CONNECT_TIMEOUT_PROPERTY);
        System.clearProperty(AppConfigLoader.REQUEST_TIMEOUT_PROPERTY);
    }

    @Test
    void readsBaseUrlAndTimeoutsFromFile() throws IOException {
        writeFile(" " + UserConfigFile.KEY_BASE_URL + " = https://ris.hospital.local:8443/// \n"
                + UserConfigFile.KEY_CONNECT_TIMEOUT_SECONDS + " = 8\n"
                + UserConfigFile.KEY_REQUEST_TIMEOUT_SECONDS + " = 30\n");

        AppConfig config = loader().load();

        assertEquals(URI.create("https://ris.hospital.local:8443"), config.baseUri());
        assertEquals(Duration.ofSeconds(8), config.connectTimeout());
        assertEquals(Duration.ofSeconds(30), config.requestTimeout());
    }

    @Test
    void systemPropertiesOverrideFileValues() throws IOException {
        writeFile(UserConfigFile.KEY_BASE_URL + "=http://ignored.local:8080\n"
                + UserConfigFile.KEY_CONNECT_TIMEOUT_SECONDS + "=8\n"
                + UserConfigFile.KEY_REQUEST_TIMEOUT_SECONDS + "=30\n");
        System.setProperty(AppConfigLoader.BASE_URL_PROPERTY, "https://override.local:9443");
        System.setProperty(AppConfigLoader.CONNECT_TIMEOUT_PROPERTY, "2");

        AppConfig config = loader().load();

        assertEquals(URI.create("https://override.local:9443"), config.baseUri());
        assertEquals(Duration.ofSeconds(2), config.connectTimeout());
        assertEquals(Duration.ofSeconds(30), config.requestTimeout());
    }

    @Test
    void rejectsNonNumericTimeoutFromFile() throws IOException {
        writeFile(UserConfigFile.KEY_CONNECT_TIMEOUT_SECONDS + "=lento\n");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> loader().load());

        assertTrue(ex.getMessage().contains(AppConfigLoader.CONNECT_TIMEOUT_PROPERTY));
    }

    @Test
    void rejectsNonPositiveTimeoutFromFile() throws IOException {
        writeFile(UserConfigFile.KEY_REQUEST_TIMEOUT_SECONDS + "=0\n");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> loader().load());

        assertTrue(ex.getMessage().contains(AppConfigLoader.REQUEST_TIMEOUT_PROPERTY));
    }

    @Test
    void rejectsInvalidBaseUrlFromFile() throws IOException {
        writeFile(UserConfigFile.KEY_BASE_URL + "=ftp://hospital.local\n");

        assertThrows(IllegalArgumentException.class, () -> loader().load());
    }

    private AppConfigLoader loader() {
        return new AppConfigLoader(new UserConfigFile(directory));
    }

    private void writeFile(String content) throws IOException {
        Files.createDirectories(directory);
        Files.writeString(new UserConfigFile(directory).path(),
                content, StandardCharsets.UTF_8);
    }
}
