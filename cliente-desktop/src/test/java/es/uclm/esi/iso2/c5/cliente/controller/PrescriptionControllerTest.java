package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.PrescriptionCreateRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.PrescriptionFormInput;
import es.uclm.esi.iso2.c5.cliente.model.PrescriptionResponseDTO;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.PrescriptionApiClient;
import es.uclm.esi.iso2.c5.cliente.net.PrescriptionApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.PrescriptionView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrescriptionControllerTest {

    private static final String VALID_TOKEN = "jwt.doctor.token.test";
    private FakePrescriptionView view;
    private InMemoryTokenStore tokenStore;
    private MockPrescriptionApiClient apiClient;
    private PrescriptionController controller;

    @BeforeEach
    void setUp() {
        view = new FakePrescriptionView();
        tokenStore = new InMemoryTokenStore();
        tokenStore.save(new SessionToken(VALID_TOKEN, "DOCTOR", "Dr. House",
                Instant.now().getEpochSecond(), Instant.now().plusSeconds(3600).getEpochSecond()));
        apiClient = new MockPrescriptionApiClient();
        controller = new PrescriptionController(view, apiClient, tokenStore, Runnable::run, Runnable::run);
    }

    @Test
    @DisplayName("TC-DSK-01: submit válido invoca API, muestra éxito y desactiva loading")
    void submitValidNominal() {
        apiClient.responseToReturn = response(77L, "PENDING_APPOINTMENT");

        controller.submitPrescription(new PrescriptionFormInput(
                "101", "3", "URGENT",
                repeat('A', 30),
                repeat('B', 30),
                "Ninguna"));

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertNotNull(apiClient.lastRequest),
                () -> assertEquals(101L, apiClient.lastRequest.patientId()),
                () -> assertEquals(3L, apiClient.lastRequest.testTypeId()),
                () -> assertEquals("URGENT", apiClient.lastRequest.priority()),
                () -> assertEquals("Ninguna", apiClient.lastRequest.observations()),
                () -> assertNotNull(view.successResponse),
                () -> assertEquals(77L, view.successResponse.id()),
                () -> assertEquals(Boolean.FALSE, view.lastLoadingState),
                () -> assertNull(view.validationError),
                () -> assertNull(view.errorMessage)
        );
    }

    @Test
    @DisplayName("TC-DSK-02: límites válidos extremos aceptados")
    void submitValidBoundary() {
        apiClient.responseToReturn = response(1L, "PENDING_APPOINTMENT");

        controller.submitPrescription(new PrescriptionFormInput(
                "1", "1", "NORMAL",
                repeat('C', 10),
                repeat('D', 2000),
                null));

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertNull(apiClient.lastRequest.observations()),
                () -> assertNotNull(view.successResponse),
                () -> assertNull(view.validationError)
        );
    }

    @Test
    @DisplayName("TC-DSK-03: límites inválidos en cliente no llaman a API y muestran errores")
    void submitInvalidClientBoundaries() {
        controller.submitPrescription(new PrescriptionFormInput(
                "0", "1", "URGENT",
                repeat('E', 9),
                repeat('F', 10),
                repeat('G', 1001)));

        assertAll(
                () -> assertEquals(0, apiClient.createCallCount),
                () -> assertNotNull(view.validationError),
                () -> assertTrue(view.validationError.contains("paciente")),
                () -> assertTrue(view.validationError.contains("datos clínicos") || view.validationError.contains("Los datos clínicos")),
                () -> assertTrue(view.validationError.contains("observaciones") || view.validationError.contains("Las observaciones")),
                () -> assertNull(view.successResponse)
        );
    }

    @Test
    @DisplayName("TC-DSK-04: error 404 del API se muestra como recurso no encontrado")
    void submitMaps404() {
        apiClient.exceptionToThrow = new PrescriptionApiException(
                PrescriptionApiException.Kind.NOT_FOUND, 404, "No encontrado");

        controller.submitPrescription(validInput());

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertNotNull(view.errorMessage),
                () -> assertTrue(view.errorMessage.toLowerCase().contains("no existen")),
                () -> assertEquals(Boolean.FALSE, view.lastLoadingState),
                () -> assertNull(view.successResponse)
        );
    }

    @Test
    @DisplayName("TC-DSK-05: error 403 del API se muestra como permisos insuficientes")
    void submitMaps403() {
        apiClient.exceptionToThrow = new PrescriptionApiException(
                PrescriptionApiException.Kind.FORBIDDEN, 403, "Prohibido");

        controller.submitPrescription(validInput());

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertNotNull(view.errorMessage),
                () -> assertTrue(view.errorMessage.toLowerCase().contains("permisos")),
                () -> assertEquals(Boolean.FALSE, view.lastLoadingState)
        );
    }

    @Test
    @DisplayName("Validación cubre IDs, prioridad, campos requeridos, longitudes y observaciones")
    void validatePrescriptionCoversRules() {
        PrescriptionController.ValidationResult nullResult = controller.validatePrescription(null);
        PrescriptionController.ValidationResult invalid = controller.validatePrescription(new PrescriptionFormInput(
                "", "-1", "HIGH", "   ", "short", repeat('O', 1001)));
        PrescriptionController.ValidationResult invalidIds = controller.validatePrescription(new PrescriptionFormInput(
                "abc", "1.5", "", repeat('A', 10), repeat('B', 10), ""));
        PrescriptionController.ValidationResult valid = controller.validatePrescription(validInput());

        assertAll(
                () -> assertFalse(nullResult.valid()),
                () -> assertFalse(invalid.valid()),
                () -> assertTrue(String.join(" ", invalid.errors()).contains("paciente")),
                () -> assertTrue(String.join(" ", invalid.errors()).toLowerCase().contains("prioridad")),
                () -> assertTrue(String.join(" ", invalid.errors()).toLowerCase().contains("justificación")),
                () -> assertTrue(String.join(" ", invalid.errors()).toLowerCase().contains("observaciones")),
                () -> assertFalse(invalidIds.valid()),
                () -> assertTrue(String.join(" ", invalidIds.errors()).contains("paciente")),
                () -> assertTrue(String.join(" ", invalidIds.errors()).contains("tipo de prueba")),
                () -> assertTrue(String.join(" ", invalidIds.errors()).toLowerCase().contains("prioridad")),
                () -> assertTrue(valid.valid()),
                () -> assertTrue(valid.errors().isEmpty())
        );
    }

    @Test
    @DisplayName("Mapea 400, 401, 500, conectividad y respuesta inesperada")
    void mapsOtherApiErrors() {
        assertMappedError(PrescriptionApiException.Kind.VALIDATION_ERROR, 400, "msg");
        assertMappedError(PrescriptionApiException.Kind.UNAUTHORIZED, 401, "sesión");
        assertMappedError(PrescriptionApiException.Kind.SERVER_ERROR, 500, "servidor");
        assertMappedError(PrescriptionApiException.Kind.CONNECTIVITY_ERROR, 0, "conectar");
        assertMappedError(PrescriptionApiException.Kind.UNEXPECTED_RESPONSE, 418, "418");
    }

    @Test
    @DisplayName("Sin sesión activa no llama a la API")
    void noSessionBlocksSubmit() {
        tokenStore.clear();
        controller.submitPrescription(validInput());

        assertAll(
                () -> assertEquals(0, apiClient.createCallCount),
                () -> assertNotNull(view.errorMessage),
                () -> assertTrue(view.errorMessage.toLowerCase().contains("sesión"))
        );
    }

    @Test
    @DisplayName("Excepción inesperada del cliente se reporta como error")
    void unexpectedExceptionIsReported() {
        apiClient.runtimeException = new RuntimeException("boom");
        controller.submitPrescription(validInput());

        assertAll(
                () -> assertNotNull(view.errorMessage),
                () -> assertTrue(view.errorMessage.contains("boom")),
                () -> assertEquals(Boolean.FALSE, view.lastLoadingState)
        );
    }

    @Test
    @DisplayName("Observaciones vacías se normalizan a null y espacios en IDs/prioridad se recortan")
    void normalizesInputBeforeRequest() {
        apiClient.responseToReturn = response(9L, "PENDING_APPOINTMENT");
        controller.submitPrescription(new PrescriptionFormInput(
                " 101 ", " 3 ", " URGENT ",
                repeat('A', 10), repeat('B', 10), ""));

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertEquals(101L, apiClient.lastRequest.patientId()),
                () -> assertEquals(3L, apiClient.lastRequest.testTypeId()),
                () -> assertEquals("URGENT", apiClient.lastRequest.priority()),
                () -> assertNull(apiClient.lastRequest.observations())
        );
    }

    private void assertMappedError(PrescriptionApiException.Kind kind, int status, String expectedFragment) {
        setUp();
        apiClient.exceptionToThrow = status > 0
                ? new PrescriptionApiException(kind, status, "msg")
                : new PrescriptionApiException(kind, "msg");
        controller.submitPrescription(validInput());
        assertNotNull(view.errorMessage);
        assertTrue(view.errorMessage.toLowerCase().contains(expectedFragment.toLowerCase()));
    }

    private static PrescriptionFormInput validInput() {
        return new PrescriptionFormInput("101", "3", "URGENT", repeat('A', 30), repeat('B', 30), "Obs");
    }

    private static PrescriptionResponseDTO response(Long id, String status) {
        return new PrescriptionResponseDTO(id, 101L, 12L, 3L, "URGENT", status,
                repeat('A', 30), repeat('B', 30), "Obs", "2026-12-04T10:15:30");
    }

    private static String repeat(char c, int count) {
        return String.valueOf(c).repeat(count);
    }

    private static final class FakePrescriptionView implements PrescriptionView {
        Boolean lastLoadingState;
        String validationError;
        String errorMessage;
        PrescriptionResponseDTO successResponse;

        @Override
        public void setLoading(boolean state) { this.lastLoadingState = state; }

        @Override
        public void showValidationError(String message) { this.validationError = message; }

        @Override
        public void showSuccess(PrescriptionResponseDTO response) { this.successResponse = response; }

        @Override
        public void showError(String message) { this.errorMessage = message; }
    }

    private static final class MockPrescriptionApiClient implements PrescriptionApiClient {
        PrescriptionResponseDTO responseToReturn;
        PrescriptionApiException exceptionToThrow;
        RuntimeException runtimeException;
        PrescriptionCreateRequestDTO lastRequest;
        int createCallCount;

        @Override
        public PrescriptionResponseDTO createPrescription(PrescriptionCreateRequestDTO request, String token)
                throws PrescriptionApiException {
            createCallCount++;
            lastRequest = request;
            if (runtimeException != null) throw runtimeException;
            if (exceptionToThrow != null) throw exceptionToThrow;
            return responseToReturn;
        }
    }

    private static final class InMemoryTokenStore implements TokenStore {
        private SessionToken session;
        @Override public Optional<SessionToken> load() { return Optional.ofNullable(session); }
        @Override public void save(SessionToken session) { this.session = session; }
        @Override public void clear() { this.session = null; }
    }
}
