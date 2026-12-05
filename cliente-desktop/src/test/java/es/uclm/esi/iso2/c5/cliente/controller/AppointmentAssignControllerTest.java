package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.AppointmentCreateRequestDTO;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentFormInput;
import es.uclm.esi.iso2.c5.cliente.model.AppointmentResponseDTO;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.AppointmentApiClient;
import es.uclm.esi.iso2.c5.cliente.net.AppointmentApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.AppointmentAssignView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppointmentAssignControllerTest {

    private static final String VALID_TOKEN = "jwt.admission.token.test";
    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-12-07T07:00:00Z"), ZoneOffset.UTC);

    private FakeAppointmentAssignView view;
    private InMemoryTokenStore tokenStore;
    private MockAppointmentApiClient apiClient;
    private AppointmentAssignController controller;

    @BeforeEach
    void setUp() {
        view = new FakeAppointmentAssignView();
        tokenStore = new InMemoryTokenStore();
        tokenStore.save(new SessionToken(VALID_TOKEN, "ADMISSION", "Admisión",
                Instant.now().getEpochSecond(), Instant.now().plusSeconds(3600).getEpochSecond()));
        apiClient = new MockAppointmentApiClient();
        controller = new AppointmentAssignController(
                view, apiClient, tokenStore, Runnable::run, Runnable::run, FIXED_CLOCK);
    }

    @Test
    @DisplayName("TC-DSK-01: asignación válida invoca la API, muestra éxito y desactiva loading")
    void submitValidNominal() {
        apiClient.responseToReturn = response(5001L, "SCHEDULED");

        controller.assignAppointment(validInput());

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertNotNull(apiClient.lastRequest),
                () -> assertEquals(1001L, apiClient.lastRequest.prescriptionId()),
                () -> assertEquals(5L, apiClient.lastRequest.roomId()),
                () -> assertEquals("2026-12-07T10:30:00", apiClient.lastRequest.scheduledStart()),
                () -> assertEquals("Paciente requiere acceso en silla de ruedas.",
                        apiClient.lastRequest.notes()),
                () -> assertNotNull(view.successResponse),
                () -> assertEquals(5001L, view.successResponse.id()),
                () -> assertEquals(Boolean.FALSE, view.lastLoadingState),
                () -> assertNull(view.validationError),
                () -> assertNull(view.errorMessage)
        );
    }

    @Test
    @DisplayName("Valores límite válidos extremos aceptados")
    void submitValidBoundary() {
        apiClient.responseToReturn = response(1L, "SCHEDULED");

        controller.assignAppointment(new AppointmentFormInput(
                "1", "1", "2026-12-07T08:00:00", repeat('N', 500)));

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertEquals(500, apiClient.lastRequest.notes().length()),
                () -> assertNotNull(view.successResponse),
                () -> assertNull(view.validationError)
        );

        setUp();
        apiClient.responseToReturn = response(2L, "SCHEDULED");
        controller.assignAppointment(new AppointmentFormInput(
                "1", "1", "2026-12-07T19:59:00", null));

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertNull(apiClient.lastRequest.notes()),
                () -> assertNull(view.validationError)
        );
    }

    @Test
    @DisplayName("TC-DSK-02: límites inválidos no llaman a la API y muestran errores")
    void submitInvalidClientBoundaries() {
        controller.assignAppointment(new AppointmentFormInput(
                "0", "-1", "no-es-fecha", repeat('N', 501)));

        assertAll(
                () -> assertEquals(0, apiClient.createCallCount),
                () -> assertNotNull(view.validationError),
                () -> assertTrue(view.validationError.contains("prescripción")),
                () -> assertTrue(view.validationError.contains("sala")),
                () -> assertTrue(view.validationError.contains("fecha y hora")),
                () -> assertTrue(view.validationError.contains("notas")),
                () -> assertNull(view.successResponse)
        );
    }

    @Test
    @DisplayName("TC-DSK-04: error 404 del API se muestra como recurso no existente")
    void submitMaps404() {
        apiClient.exceptionToThrow = new AppointmentApiException(
                AppointmentApiException.Kind.NOT_FOUND, 404, "No encontrado");

        controller.assignAppointment(validInput());

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertNotNull(view.errorMessage),
                () -> assertTrue(view.errorMessage.toLowerCase().contains("no existe")),
                () -> assertEquals(Boolean.FALSE, view.lastLoadingState),
                () -> assertNull(view.successResponse)
        );
    }

    @Test
    @DisplayName("TC-DSK-03: error 409 del API se muestra como conflicto de cita")
    void submitMaps409() {
        apiClient.exceptionToThrow = new AppointmentApiException(
                AppointmentApiException.Kind.CONFLICT, 409, "Conflicto");

        controller.assignAppointment(validInput());

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertNotNull(view.errorMessage),
                () -> assertTrue(view.errorMessage.toLowerCase().contains("conflicto")
                        || view.errorMessage.toLowerCase().contains("solapa")
                        || view.errorMessage.toLowerCase().contains("citada")),
                () -> assertEquals(Boolean.FALSE, view.lastLoadingState)
        );
    }

    @Test
    @DisplayName("Valida identificadores, fecha, franja horaria y notas")
    void validateAppointmentCoversRules() {
        AppointmentAssignController.ValidationResult nullResult =
                controller.validateAppointment(null);
        AppointmentAssignController.ValidationResult invalid =
                controller.validateAppointment(new AppointmentFormInput(
                        "abc", "1.5", "2026-12-07T10:30:00", "ok"));
        AppointmentAssignController.ValidationResult past =
                controller.validateAppointment(new AppointmentFormInput(
                        "1", "1", "2026-12-07T06:00:00", "ok"));
        AppointmentAssignController.ValidationResult weekend =
                controller.validateAppointment(new AppointmentFormInput(
                        "1", "1", "2026-12-12T10:00:00", "ok"));
        AppointmentAssignController.ValidationResult outside =
                controller.validateAppointment(new AppointmentFormInput(
                        "1", "1", "2026-12-07T21:00:00", "ok"));
        AppointmentAssignController.ValidationResult valid =
                controller.validateAppointment(validInput());

        assertAll(
                () -> assertFalse(nullResult.valid()),
                () -> assertFalse(invalid.valid()),
                () -> assertTrue(join(invalid).contains("prescripción")),
                () -> assertTrue(join(invalid).contains("sala")),
                () -> assertFalse(past.valid()),
                () -> assertTrue(join(past).contains("futuras")),
                () -> assertFalse(weekend.valid()),
                () -> assertTrue(join(weekend).contains("lunes a viernes")),
                () -> assertFalse(outside.valid()),
                () -> assertTrue(join(outside).contains("08:00 a 20:00")),
                () -> assertTrue(valid.valid()),
                () -> assertTrue(valid.errors().isEmpty())
        );
    }

    @Test
    @DisplayName("Mapea 400, 401, 403, 500, conectividad y respuesta inesperada")
    void mapsOtherApiErrors() {
        assertMappedError(AppointmentApiException.Kind.VALIDATION_ERROR, 400, "msg");
        assertMappedError(AppointmentApiException.Kind.UNAUTHORIZED, 401, "sesión");
        assertMappedError(AppointmentApiException.Kind.FORBIDDEN, 403, "permisos");
        assertMappedError(AppointmentApiException.Kind.SERVER_ERROR, 500, "servidor");
        assertMappedError(AppointmentApiException.Kind.CONNECTIVITY_ERROR, 0, "conectar");
        assertMappedError(AppointmentApiException.Kind.UNEXPECTED_RESPONSE, 418, "418");
    }

    @Test
    @DisplayName("Sin sesión activa no llama a la API")
    void noSessionBlocksSubmit() {
        tokenStore.clear();
        controller.assignAppointment(validInput());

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
        controller.assignAppointment(validInput());

        assertAll(
                () -> assertNotNull(view.errorMessage),
                () -> assertTrue(view.errorMessage.contains("boom")),
                () -> assertEquals(Boolean.FALSE, view.lastLoadingState)
        );
    }

    @Test
    @DisplayName("Normaliza espacios y segundos antes de construir la petición")
    void normalizesInputBeforeRequest() {
        apiClient.responseToReturn = response(9L, "SCHEDULED");
        controller.assignAppointment(new AppointmentFormInput(
                " 1001 ", " 5 ", "2026-12-07T10:30", "  Nota  "));

        assertAll(
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertEquals(1001L, apiClient.lastRequest.prescriptionId()),
                () -> assertEquals(5L, apiClient.lastRequest.roomId()),
                () -> assertEquals("2026-12-07T10:30:00", apiClient.lastRequest.scheduledStart()),
                () -> assertEquals("Nota", apiClient.lastRequest.notes())
        );
    }

    @Test
    @DisplayName("Cubre campos nulos, notas vacías y la frontera now ± 1 min")
    void coversNullFieldsAndTimeBoundaries() {
        AppointmentAssignController atNine = new AppointmentAssignController(
                view, apiClient, tokenStore, Runnable::run, Runnable::run,
                Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneOffset.UTC));

        AppointmentAssignController.ValidationResult nullFields = atNine.validateAppointment(
                new AppointmentFormInput(null, null, null, null));
        AppointmentAssignController.ValidationResult emptyNotes = atNine.validateAppointment(
                new AppointmentFormInput("1", "1", "2026-12-07T09:01:00", ""));
        AppointmentAssignController.ValidationResult oneMinuteBefore = atNine.validateAppointment(
                new AppointmentFormInput("1", "1", "2026-12-07T08:59:00", ""));

        assertAll(
                () -> assertFalse(nullFields.valid()),
                () -> assertTrue(join(nullFields).contains("prescripción")),
                () -> assertTrue(join(nullFields).contains("sala")),
                () -> assertTrue(join(nullFields).contains("fecha y hora")),
                () -> assertTrue(emptyNotes.valid()),
                () -> assertFalse(oneMinuteBefore.valid()),
                () -> assertTrue(join(oneMinuteBefore).contains("futuras"))
        );
    }

    @Test
    @DisplayName("Calcula el fin previsto a partir del inicio y la duración")
    void estimatesScheduledEnd() {
        assertAll(
                () -> assertEquals(Optional.of(LocalDateTime.parse("2026-12-07T10:45:00")),
                        controller.estimateScheduledEnd("2026-12-07T10:30:00", 15)),
                () -> assertEquals(Optional.empty(),
                        controller.estimateScheduledEnd("no-es-fecha", 15)),
                () -> assertEquals(Optional.empty(),
                        controller.estimateScheduledEnd("2026-12-07T10:30:00", 0))
        );
    }

    private void assertMappedError(AppointmentApiException.Kind kind, int status, String expectedFragment) {
        setUp();
        apiClient.exceptionToThrow = status > 0
                ? new AppointmentApiException(kind, status, "msg")
                : new AppointmentApiException(kind, "msg");
        controller.assignAppointment(validInput());

        assertAll(
                () -> assertNotNull(view.errorMessage),
                () -> assertTrue(view.errorMessage.toLowerCase()
                        .contains(expectedFragment.toLowerCase()))
        );
    }

    private static AppointmentFormInput validInput() {
        return new AppointmentFormInput(
                "1001", "5", "2026-12-07T10:30:00",
                "Paciente requiere acceso en silla de ruedas.");
    }

    private static AppointmentResponseDTO response(Long id, String status) {
        return new AppointmentResponseDTO(id, 1001L, 101L, 5L,
                "2026-12-07T10:30:00", "2026-12-07T10:45:00", status,
                "Paciente requiere acceso en silla de ruedas.",
                "2026-12-07T07:00:00", "admission1");
    }

    private static String join(AppointmentAssignController.ValidationResult result) {
        return String.join(" ", result.errors());
    }

    private static String repeat(char c, int count) {
        return String.valueOf(c).repeat(count);
    }

    private static final class FakeAppointmentAssignView implements AppointmentAssignView {
        Boolean lastLoadingState;
        String validationError;
        String errorMessage;
        AppointmentResponseDTO successResponse;

        @Override
        public void setLoading(boolean state) {
            this.lastLoadingState = state;
        }

        @Override
        public void showValidationError(String message) {
            this.validationError = message;
        }

        @Override
        public void showSuccess(AppointmentResponseDTO response) {
            this.successResponse = response;
        }

        @Override
        public void showError(String message) {
            this.errorMessage = message;
        }
    }

    private static final class MockAppointmentApiClient implements AppointmentApiClient {
        AppointmentResponseDTO responseToReturn;
        AppointmentApiException exceptionToThrow;
        RuntimeException runtimeException;
        AppointmentCreateRequestDTO lastRequest;
        int createCallCount;

        @Override
        public AppointmentResponseDTO assignAppointment(AppointmentCreateRequestDTO request, String token)
                throws AppointmentApiException {
            createCallCount++;
            lastRequest = request;
            if (runtimeException != null) throw runtimeException;
            if (exceptionToThrow != null) throw exceptionToThrow;
            return responseToReturn;
        }
    }

    private static final class InMemoryTokenStore implements TokenStore {
        private SessionToken session;

        @Override
        public Optional<SessionToken> load() {
            return Optional.ofNullable(session);
        }

        @Override
        public void save(SessionToken session) {
            this.session = session;
        }

        @Override
        public void clear() {
            this.session = null;
        }
    }
}
