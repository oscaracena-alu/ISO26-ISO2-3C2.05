package es.uclm.esi.iso2.c5.cliente.controller;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.c5.cliente.model.AppointmentRescheduleRequest;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;
import es.uclm.esi.iso2.c5.cliente.net.AppointmentApiClient;
import es.uclm.esi.iso2.c5.cliente.net.AppointmentApiException;
import es.uclm.esi.iso2.c5.cliente.ui.AppointmentRescheduleView;

class AppointmentRescheduleControllerTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-08T10:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);

    private RecordingView view;
    private StubAppointmentApiClient apiClient;
    private List<String> executionLog;
    private AppointmentRescheduleController controller;

    @BeforeEach
    void setUp() {
        view = new RecordingView();
        apiClient = new StubAppointmentApiClient();
        executionLog = new ArrayList<>();
        Executor directExecutor = command -> {
            executionLog.add("run");
            command.run();
        };
        controller = new AppointmentRescheduleController(
                view,
                apiClient,
                () -> "jwt-admision-token",
                directExecutor,
                directExecutor,
                FIXED_CLOCK
        );
    }

    @Test
    void tcDsk01ValidRescheduleUpdatesViewAndInvokesApi() {
        LocalDateTime futureStart = LocalDateTime.of(2026, 12, 8, 10, 1); // now + 1 min
        AppointmentResponseDTO expected = sampleResponse(5001L, 6L, futureStart);
        apiClient.nextResponse = expected;

        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "5001",
                "6",
                futureStart.toString(),
                "Cambio de sala"
        ));

        assertEquals(1, apiClient.callCount.get());
        assertEquals(5001L, apiClient.lastAppointmentId);
        assertNotNull(apiClient.lastRequest);
        assertEquals(6L, apiClient.lastRequest.newRoomId());
        assertEquals(futureStart.toString(), apiClient.lastRequest.newScheduledStart());
        assertEquals("Cambio de sala", apiClient.lastRequest.reason());
        assertEquals("jwt-admision-token", apiClient.lastToken);

        assertEquals(List.of(true, false), view.loadingStates);
        assertEquals(expected, view.lastSuccess);
        assertTrue(view.validationErrors.isEmpty());
        assertTrue(view.errors.isEmpty());
        assertEquals(2, executionLog.size());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "abcd", // 4 chars (CEI < 5)
            "   ",  // espacios en blanco (error-guessing)
            ""      // vacío
    })
    void tcDsk02InvalidShortOrBlankReasonRejectedWithoutApiCall(String invalidReason) {
        LocalDateTime validFuture = LocalDateTime.of(2026, 12, 8, 10, 5);

        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "5001",
                "6",
                validFuture.toString(),
                invalidReason
        ));

        assertEquals(0, apiClient.callCount.get());
        assertEquals(1, view.validationErrors.size());
        assertTrue(view.loadingStates.isEmpty());
        assertTrue(view.errors.isEmpty());
    }

    @Test
    void tcDsk02BoundaryReason501CharsAndPastOrInvalidDateRejected() {
        String reason501 = "a".repeat(501); // CEI > 500
        LocalDateTime pastDate = LocalDateTime.of(2026, 12, 8, 9, 59); // now - 1 min

        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "5001", "6", "2026-12-08T10:05:00", reason501
        ));
        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "5001", "6", pastDate.toString(), "Motivo válido"
        ));
        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "5001", "6", "fecha-invalida", "Motivo válido"
        ));
        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "0", "6", "2026-12-08T10:05:00", "Motivo válido"
        ));
        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "-1", "6", "2026-12-08T10:05:00", "Motivo válido"
        ));
        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "5001", "0", "2026-12-08T10:05:00", "Motivo válido"
        ));
        controller.rescheduleAppointment(null);

        assertEquals(0, apiClient.callCount.get());
        assertEquals(7, view.validationErrors.size());
        assertFalse(view.loadingStates.contains(true));
    }

    @Test
    void tcDsk02BoundaryReason5And500Accepted() {
        LocalDateTime futureStart = LocalDateTime.of(2026, 12, 8, 10, 5);
        apiClient.nextResponse = sampleResponse(5001L, 6L, futureStart);

        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "5001", "6", futureStart.toString(), "12345" // límite inferior válido (5 chars)
        ));
        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "5001", "6", futureStart.toString(), "r".repeat(500) // límite superior válido (500 chars)
        ));

        assertEquals(2, apiClient.callCount.get());
        assertTrue(view.validationErrors.isEmpty());
        assertEquals(2, view.successes.size());
    }

    @Test
    void tcDsk03Conflict409AndNotFound404ShowError() {
        LocalDateTime futureStart = LocalDateTime.of(2026, 12, 8, 11, 0);

        apiClient.exceptionToThrow = new AppointmentApiException(
                AppointmentApiException.Kind.CONFLICT,
                409,
                "Conflicto de horario en la sala"
        );
        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "5001", "6", futureStart.toString(), "Cambio de sala programado"
        ));

        apiClient.exceptionToThrow = new AppointmentApiException(
                AppointmentApiException.Kind.NOT_FOUND,
                404,
                "Cita o sala no encontrada"
        );
        controller.rescheduleAppointment(new AppointmentRescheduleController.RescheduleFormInput(
                "5001", "6", futureStart.toString(), "Cambio de sala programado"
        ));

        assertEquals(2, apiClient.callCount.get());
        assertEquals(List.of("Conflicto de horario en la sala", "Cita o sala no encontrada"), view.errors);
        assertEquals(List.of(true, false, true, false), view.loadingStates);
    }

    private static AppointmentResponseDTO sampleResponse(Long id, Long roomId, LocalDateTime start) {
        return new AppointmentResponseDTO(
                id,
                1001L,
                101L,
                roomId,
                start.toString(),
                start.plusMinutes(15).toString(),
                "SCHEDULED",
                "Paciente requiere acceso en silla de ruedas.",
                FIXED_INSTANT.toString(),
                "admision1"
        );
    }

    private static final class RecordingView implements AppointmentRescheduleView {
        final List<Boolean> loadingStates = new ArrayList<>();
        final List<String> validationErrors = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
        final List<AppointmentResponseDTO> successes = new ArrayList<>();
        AppointmentResponseDTO lastSuccess;

        @Override
        public void setLoading(boolean loading) {
            loadingStates.add(loading);
        }

        @Override
        public void showValidationError(String message) {
            validationErrors.add(message);
        }

        @Override
        public void showError(String message) {
            errors.add(message);
        }

        @Override
        public void showSuccess(AppointmentResponseDTO updatedAppointment) {
            successes.add(updatedAppointment);
            lastSuccess = updatedAppointment;
        }
    }

    private static final class StubAppointmentApiClient implements AppointmentApiClient {
        final AtomicInteger callCount = new AtomicInteger();
        final AtomicBoolean invoked = new AtomicBoolean();
        final AtomicReference<Long> idRef = new AtomicReference<>();
        Long lastAppointmentId;
        AppointmentRescheduleRequest lastRequest;
        String lastToken;
        AppointmentResponseDTO nextResponse;
        AppointmentApiException exceptionToThrow;

        @Override
        public AppointmentResponseDTO assignAppointment(
                es.uclm.esi.iso2.c5.cliente.model.AppointmentCreateRequestDTO request,
                String token
        ) {
            throw new UnsupportedOperationException("Not used in CU-ADM-05 tests");
        }

        @Override
        public AppointmentResponseDTO rescheduleAppointment(
                Long appointmentId,
                AppointmentRescheduleRequest request,
                String token
        ) throws AppointmentApiException {
            callCount.incrementAndGet();
            invoked.set(true);
            idRef.set(appointmentId);
            this.lastAppointmentId = appointmentId;
            this.lastRequest = request;
            this.lastToken = token;
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return nextResponse;
        }
    }
}