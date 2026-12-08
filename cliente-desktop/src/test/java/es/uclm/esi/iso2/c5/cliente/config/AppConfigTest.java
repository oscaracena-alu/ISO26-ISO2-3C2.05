package es.uclm.esi.iso2.c5.cliente.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertAll;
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

    @Test
    @DisplayName("Construye el endpoint base del catálogo de tipos de prueba")
    void buildsProceduresEndpointFromBaseUrl() {
        AppConfig config = config("http://localhost:8080");

        assertEquals(URI.create("http://localhost:8080/api/v1/procedures"),
                config.proceduresEndpoint());
    }

    @Test
    @DisplayName("Construye el endpoint de un tipo de prueba por identificador")
    void buildsProcedureByIdEndpoint() {
        AppConfig config = config("http://localhost:8080");

        assertAll(
                () -> assertEquals(URI.create("http://localhost:8080/api/v1/procedures/7"),
                        config.procedureByIdEndpoint(7L)),
                () -> assertThrows(NullPointerException.class,
                        () -> config.procedureByIdEndpoint(null))
        );
    }

    @Test
    @DisplayName("Codifica el nombre de búsqueda y elimina espacios sobrantes")
    void buildsSearchEndpointWithEncodedName() {
        AppConfig config = config("http://localhost:8080");

        assertAll(
                () -> assertEquals(
                        URI.create("http://localhost:8080/api/v1/procedures/search?name=TAC%20craneal"),
                        config.proceduresSearchEndpoint("  TAC craneal  ")),
                () -> assertEquals(
                        URI.create("http://localhost:8080/api/v1/procedures/search?name=Radiograf%C3%ADa"),
                        config.proceduresSearchEndpoint("Radiografía")),
                () -> assertThrows(NullPointerException.class,
                        () -> config.proceduresSearchEndpoint(null))
        );
    }

    @Test
    @DisplayName("Construye el endpoint de filtrado por estado activo o inactivo")
    void buildsStatusEndpoint() {
        AppConfig config = config("http://localhost:8080");

        assertAll(
                () -> assertEquals(URI.create("http://localhost:8080/api/v1/procedures/status/true"),
                        config.proceduresByStatusEndpoint(true)),
                () -> assertEquals(URI.create("http://localhost:8080/api/v1/procedures/status/false"),
                        config.proceduresByStatusEndpoint(false))
        );
    }

    @Test
    @DisplayName("Los endpoints de procedimientos ignoran la ruta base configurada")
    void procedureEndpointsIgnoreBasePath() {
        AppConfig config = config("https://hospital.example.org/radiodiagnostico");

        assertAll(
                () -> assertEquals(URI.create("https://hospital.example.org/api/v1/procedures"),
                        config.proceduresEndpoint()),
                () -> assertEquals(URI.create("https://hospital.example.org/api/v1/procedures/3"),
                        config.procedureByIdEndpoint(3L))
        );
    }

    @Test
    @DisplayName("Construye el endpoint base de asignación de citas")
    void buildsAppointmentsEndpointFromBaseUrl() {
        AppConfig config = config("http://localhost:8080");

        assertEquals(URI.create("http://localhost:8080/api/v1/appointments"),
                config.appointmentsEndpoint());
    }

    @Test
    @DisplayName("El endpoint de citas ignora la ruta base configurada")
    void appointmentsEndpointIgnoresBasePath() {
        AppConfig config = config("https://hospital.example.org/radiodiagnostico");

        assertEquals(URI.create("https://hospital.example.org/api/v1/appointments"),
                config.appointmentsEndpoint());
    }

    @Test
    @DisplayName("Construye el endpoint de estudios de imagen de un paciente")
    void buildsPatientImagingStudiesEndpoint() {
        AppConfig config = config("https://hospital.example.org/radiodiagnostico");

        assertAll(
                () -> assertEquals(
                        URI.create("https://hospital.example.org/api/v1/patients/101/imaging-studies"),
                        config.patientImagingStudiesEndpoint(101L)),
                () -> assertThrows(NullPointerException.class,
                        () -> config.patientImagingStudiesEndpoint(null))
        );
    }

    @Test
    @DisplayName("Construye y codifica el endpoint de detalle DICOM de un estudio")
    void buildsDicomStudyEndpoint() {
        AppConfig config = config("http://localhost:8080");

        assertAll(
                () -> assertEquals(
                        URI.create("http://localhost:8080/api/v1/imaging-studies/1.2.840.1/dicom"),
                        config.dicomStudyEndpoint(" 1.2.840.1 ")),
                () -> assertEquals(
                        URI.create("http://localhost:8080/api/v1/imaging-studies/1.2.840.1/dicom"),
                        config.dicomStudyEndpoint("1.2.840.1")),
                () -> assertThrows(NullPointerException.class,
                        () -> config.dicomStudyEndpoint(null))
        );
    }

    private static AppConfig config(String baseUrl) {
        return new AppConfig(
                URI.create(baseUrl),
                Duration.ofSeconds(5),
                Duration.ofSeconds(15));
    }
}
