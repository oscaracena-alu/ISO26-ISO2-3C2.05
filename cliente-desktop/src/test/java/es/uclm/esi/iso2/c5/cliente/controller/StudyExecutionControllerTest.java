package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionFormInput;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.StudyExecutionResponseDTO;
import es.uclm.esi.iso2.c5.cliente.net.StudyExecutionApiClient;
import es.uclm.esi.iso2.c5.cliente.net.StudyExecutionApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.StudyExecutionView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudyExecutionControllerTest {

    private static final Executor DIRECT_EXECUTOR = Runnable::run;

    private StubView view;
    private StubApiClient apiClient;
    private StubTokenStore tokenStore;
    private StudyExecutionController controller;

    @BeforeEach
    void setUp() {
        view = new StubView();
        apiClient = new StubApiClient();
        tokenStore = new StubTokenStore();
        tokenStore.session = new SessionToken("jwt.doctor.token", "DOCTOR", "Dr. López", 1L, 3600000L);
        controller = new StudyExecutionController(view, apiClient, tokenStore, DIRECT_EXECUTOR, DIRECT_EXECUTOR);
    }

    @Test
    @DisplayName("TC-DSK-01: recordExecution() válido sin incidencias invoca apiClient, showSuccess y resetForm")
    void recordExecution_validWithoutIncidents_succeeds() {
        StudyExecutionFormInput input = new StudyExecutionFormInput(
                "5001", "2026-12-01T10:50", false, "", "Notas válidas", "1.2.840.1");

        controller.recordExecution(input);

        assertEquals(1, apiClient.callCount);
        assertEquals(5001L, apiClient.lastAppointmentId);
        assertEquals("jwt.doctor.token", apiClient.lastToken);
        assertNotNull(view.successResponse);
        assertTrue(view.resetCalled);
        assertEquals(List.of(true, false), view.loadingStates);
        assertNull(view.validationError);
        assertNull(view.errorMessage);
    }

    @Test
    @DisplayName("TC-DSK-02: recordExecution() con incidencia sin descripción falla validación local sin llamar a apiClient")
    void recordExecution_incidentWithoutDescription_failsValidation() {
        StudyExecutionFormInput input = new StudyExecutionFormInput(
                "5001", "2026-12-01T10:50", true, "   ", null, "1.2.840.1");

        controller.recordExecution(input);

        assertEquals(0, apiClient.callCount);
        assertNotNull(view.validationError);
        assertTrue(view.validationError.toLowerCase().contains("incidencia"));
    }

    @Test
    @DisplayName("TC-DSK-03: recordExecution() rechaza límites excedidos, IDs y fechas inválidas")
    void recordExecution_invalidBoundaries_failsValidation() {
        StudyExecutionFormInput exceeded = new StudyExecutionFormInput(
                "0", "fecha-invalida", true, "I".repeat(2001), "N".repeat(2001), "1".repeat(129));
        controller.recordExecution(exceeded);
        assertEquals(0, apiClient.callCount);
        assertNotNull(view.validationError);

        StudyExecutionController.ValidationResult nullInput = controller.validate(null);
        assertFalse(nullInput.valid());

        StudyExecutionController.ValidationResult nonNumeric = controller.validate(
                new StudyExecutionFormInput("abc", "", false, "I".repeat(2001), "", "   "));
        assertFalse(nonNumeric.valid());
        assertEquals(4, nonNumeric.errors().size());

        StudyExecutionController.ValidationResult exactMax = controller.validate(
                new StudyExecutionFormInput("1", "2026-12-01T10:50", true, "I".repeat(2000), "N".repeat(2000), "1".repeat(128)));
        assertTrue(exactMax.valid());
    }

    @Test
    @DisplayName("TC-DSK-04: recordExecution() muestra error ante StudyExecutionApiException (409/404) o sin sesión")
    void recordExecution_apiErrorsAndMissingSession_showError() {
        StudyExecutionFormInput valid = new StudyExecutionFormInput(
                "5001", "2026-12-01T10:50", false, null, null, "1.2.840.1");

        apiClient.exceptionToThrow = new StudyExecutionApiException(
                StudyExecutionApiException.Kind.CONFLICT, 409, "Cita ya completada");
        controller.recordExecution(valid);
        assertEquals("Cita ya completada", view.errorMessage);
        assertEquals(List.of(true, false), view.loadingStates);

        apiClient.exceptionToThrow = new StudyExecutionApiException(
                StudyExecutionApiException.Kind.NOT_FOUND, 404, "Cita no encontrada");
        controller.recordExecution(valid);
        assertEquals("Cita no encontrada", view.errorMessage);

        apiClient.runtimeExceptionToThrow = new RuntimeException("Boom");
        controller.recordExecution(valid);
        assertTrue(view.errorMessage.contains("inesperado"));

        tokenStore.session = null;
        controller.recordExecution(valid);
        assertTrue(view.errorMessage.contains("sesión"));
    }

    private static final class StubView implements StudyExecutionView {
        final List<Boolean> loadingStates = new ArrayList<>();
        String validationError;
        String errorMessage;
        StudyExecutionResponseDTO successResponse;
        boolean resetCalled;

        @Override
        public void setLoading(boolean loading) {
            loadingStates.add(loading);
        }

        @Override
        public void showValidationError(String message) {
            this.validationError = message;
        }

        @Override
        public void showError(String message) {
            this.errorMessage = message;
        }

        @Override
        public void showSuccess(StudyExecutionResponseDTO execution) {
            this.successResponse = execution;
        }

        @Override
        public void resetForm() {
            this.resetCalled = true;
        }
    }

    private static final class StubApiClient implements StudyExecutionApiClient {
        int callCount;
        Long lastAppointmentId;
        String lastToken;
        StudyExecutionApiException exceptionToThrow;
        RuntimeException runtimeExceptionToThrow;

        @Override
        public StudyExecutionResponseDTO recordExecution(Long appointmentId, StudyExecutionRequestDTO request, String token)
                throws StudyExecutionApiException {
            callCount++;
            lastAppointmentId = appointmentId;
            lastToken = token;
            if (runtimeExceptionToThrow != null) {
                throw runtimeExceptionToThrow;
            }
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return new StudyExecutionResponseDTO(
                    7001L, appointmentId, 1001L, request.dicomStudyUid(),
                    "COMPLETED", request.hasIncidents(), request.incidentDescription(),
                    request.technicalNotes(), request.executedAt(), "dr.lopez");
        }
    }

    private static final class StubTokenStore implements TokenStore {
        SessionToken session;

        @Override
        public void save(SessionToken token) {
            this.session = token;
        }

        @Override
        public Optional<SessionToken> load() {
            return Optional.ofNullable(session);
        }

        @Override
        public void clear() {
            this.session = null;
        }
    }
}
