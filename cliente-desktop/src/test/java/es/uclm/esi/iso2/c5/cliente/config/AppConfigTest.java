package es.uclm.esi.iso2.c5.cliente.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AppConfigTest {

    @TempDir
    Path directory;

    @AfterEach
    void clearProperties() {
        System.clearProperty(AppConfigLoader.BASE_URL_PROPERTY);
        System.clearProperty(AppConfigLoader.CONNECT_TIMEOUT_PROPERTY);
        System.clearProperty(AppConfigLoader.REQUEST_TIMEOUT_PROPERTY);
    }

    @Test
    void buildsLoginEndpointFromBaseUrl() {
        AppConfig config = new AppConfig(
                URI.create("http://localhost:8080"),
                Duration.ofSeconds(5),
                Duration.ofSeconds(15));

        assertEquals(URI.create("http://localhost:8080/api/v1/auth/login"),
                config.loginEndpoint());
    }

    @Test
    void resolvesLoginEndpointIgnoringBasePath() {
        AppConfig config = new AppConfig(
                URI.create("https://hospital.example.org/radiodiagnostico"),
                Duration.ofSeconds(5),
                Duration.ofSeconds(15));

        assertEquals(URI.create("https://hospital.example.org/api/v1/auth/login"),
                config.loginEndpoint());
    }

    @Test
    void buildsPatientsEndpointFromBaseUrl() {
        AppConfig config = new AppConfig(
                URI.create("http://localhost:8080"),
                Duration.ofSeconds(5),
                Duration.ofSeconds(15));

        assertEquals(URI.create("http://localhost:8080/api/v1/patients"),
                config.patientsEndpoint());
    }

    @Test
    void resolvesPatientsEndpointIgnoringBasePath() {
        AppConfig config = new AppConfig(
                URI.create("https://hospital.example.org/radiodiagnostico"),
                Duration.ofSeconds(5),
                Duration.ofSeconds(15));

        assertEquals(URI.create("https://hospital.example.org/api/v1/patients"),
                config.patientsEndpoint());
    }

    @Test
    void systemPropertyOverridesFileAndTrailingSlashesAreTrimmed() {
        System.setProperty(AppConfigLoader.BASE_URL_PROPERTY,
                "  https://ris.hospital.local:9443///  ");
        AppConfigLoader loader = new AppConfigLoader(new UserConfigFile(directory));

        AppConfig config = loader.load();

        assertEquals(URI.create("https://ris.hospital.local:9443"), config.baseUri());
        assertEquals(URI.create("https://ris.hospital.local:9443/api/v1/auth/login"),
                config.loginEndpoint());
        assertEquals(AppConfig.DEFAULT_CONNECT_TIMEOUT, config.connectTimeout());
        assertEquals(AppConfig.DEFAULT_REQUEST_TIMEOUT, config.requestTimeout());
    }

    @Test
    void fallsBackToDefaultWhenNothingIsConfigured() {
        assumeTrue(System.getenv(AppConfigLoader.BASE_URL_ENV) == null);
        AppConfigLoader loader = new AppConfigLoader(new UserConfigFile(directory));

        AppConfig config = loader.load();

        assertEquals(URI.create(AppConfig.DEFAULT_BASE_URL), config.baseUri());
        assertEquals(AppConfig.DEFAULT_CONNECT_TIMEOUT, config.connectTimeout());
        assertEquals(AppConfig.DEFAULT_REQUEST_TIMEOUT, config.requestTimeout());
    }

    @Test
    void rejectsNonHttpSchemes() {
        assertThrows(IllegalArgumentException.class, () -> new AppConfig(
                URI.create("ftp://localhost:8080"),
                Duration.ofSeconds(5),
                Duration.ofSeconds(15)));
    }

    @Test
    void rejectsUrlsWithoutHost() {
        assertThrows(IllegalArgumentException.class, () -> new AppConfig(
                URI.create("http:///api"),
                Duration.ofSeconds(5),
                Duration.ofSeconds(15)));
    }

    @Test
    void rejectsNonPositiveTimeouts() {
        assertThrows(IllegalArgumentException.class, () -> new AppConfig(
                URI.create("http://localhost:8080"),
                Duration.ZERO,
                Duration.ofSeconds(15)));
        assertThrows(IllegalArgumentException.class, () -> new AppConfig(
                URI.create("http://localhost:8080"),
                Duration.ofSeconds(5),
                Duration.ofSeconds(-1)));
    }

    @Test
    void rejectsNullComponents() {
        assertThrows(NullPointerException.class, () -> new AppConfig(
                null, Duration.ofSeconds(5), Duration.ofSeconds(15)));
        assertThrows(NullPointerException.class, () -> new AppConfig(
                URI.create("http://localhost:8080"), null, Duration.ofSeconds(15)));
        assertThrows(NullPointerException.class, () -> new AppConfig(
                URI.create("http://localhost:8080"), Duration.ofSeconds(5), null));
    }

    @Test
    void exposesAgreedDefaultValuesAndEnvironmentNames() {
        assertEquals("http://localhost:8080", AppConfig.DEFAULT_BASE_URL);
        assertEquals("radiodiagnostico.api.baseUrl", AppConfigLoader.BASE_URL_PROPERTY);
        assertEquals("RADIODIAGNOSTICO_API_BASE_URL", AppConfigLoader.BASE_URL_ENV);
        assertTrue(AppConfig.DEFAULT_REQUEST_TIMEOUT.compareTo(
                AppConfig.DEFAULT_CONNECT_TIMEOUT) > 0);
    }
}
