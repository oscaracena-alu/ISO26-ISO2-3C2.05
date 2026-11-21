package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest;
import es.uclm.esi.iso2.c5.cliente.model.PatientResponse;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiClient;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiException;
import es.uclm.esi.iso2.c5.cliente.ui.PatientRegistrationView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;

import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_BIRTH_DATE_FUTURE;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_BIRTH_DATE_INVALID;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_BIRTH_DATE_REQUIRED;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_CONNECTIVITY;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_DNI_INVALID;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_DNI_REQUIRED;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_DUPLICATE;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_EMAIL_INVALID;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_FIRST_NAME_REQUIRED;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_FORBIDDEN;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_GENDER_REQUIRED;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_INVALID_DATA;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_LAST_NAME_REQUIRED;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_PHONE_INVALID;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_SERVER_ERROR;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_SESSION_EXPIRED;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_SIP_REQUIRED;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_UNAUTHORIZED;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_UNEXPECTED_CLIENT;
import static es.uclm.esi.iso2.c5.cliente.controller.PatientRegistrationDesktopController.MSG_UNEXPECTED_RESPONSE;
import static es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest.FIELD_BIRTH_DATE;
import static es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest.FIELD_DNI;
import static es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest.FIELD_EMAIL;
import static es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest.FIELD_FIRST_NAME;
import static es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest.FIELD_GENDER;
import static es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest.FIELD_LAST_NAME;
import static es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest.FIELD_PHONE;
import static es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest.FIELD_SIP;
import static es.uclm.esi.iso2.c5.cliente.ui.PatientRegistrationView.GENERAL_ERROR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatientRegistrationDesktopControllerTest {

    private static final String JWT = "jwt.value";

    private FakePatientView view;
    private RecordingPatientApiClient api;
    private PatientRegistrationDesktopController controller;

    @BeforeEach
    void setUp() {
        view = new FakePatientView();
        api = new RecordingPatientApiClient();
        controller = controllerFor(activeSession());
    }

    // ------------------------------------------------------------------
    // Flujo principal
    // ------------------------------------------------------------------

    @Test
    void initRegistersTheSubmitHandlerAndRendersTheView() {
        controller.init();

        assertTrue(view.rendered);
        assertNotNull(view.handler);

        view.handler.accept(validForm());

        assertEquals(1, api.requests.size());
        assertEquals(1, view.successCount);
    }

    @Test
    void validFormRegistersPatientWithNormalizedDataAndSessionToken() {
        controller.submit(new CreatePatientRequest(
                "  12345678z ", " 1234567890 ", " Ana ", " López Martín ", " 1990-05-17 ",
                "FEMALE", " 600123456 ", " ana@example.org ", " Calle Mayor 1 "));

        assertEquals(1, api.requests.size());
        CreatePatientRequest sent = api.requests.get(0);
        assertEquals("12345678Z", sent.dni());
        assertEquals("1234567890", sent.sip());
        assertEquals("Ana", sent.firstName());
        assertEquals("López Martín", sent.lastName());
        assertEquals("1990-05-17", sent.birthDate());
        assertEquals("FEMALE", sent.gender());
        assertEquals("600123456", sent.phone());
        assertEquals("ana@example.org", sent.email());
        assertEquals("Calle Mayor 1", sent.address());
        assertEquals(JWT, api.tokens.get(0));

        assertEquals(1, view.successCount);
        assertTrue(view.errors.isEmpty());
        assertEquals(List.of(true, false), view.loading);
    }

    @Test
    void blankOptionalFieldsAreSentAsNull() {
        controller.submit(new CreatePatientRequest(
                "12345678Z", "1234567890", "Ana", "López", "1990-05-17", "FEMALE",
                "   ", "", null));

        CreatePatientRequest sent = api.requests.get(0);
        assertNull(sent.phone());
        assertNull(sent.email());
        assertNull(sent.address());
        assertEquals(1, view.successCount);
    }

    @Test
    void acceptsForeignerIdentityNumber() {
        controller.submit(withDni("x1234567l"));

        assertEquals("X1234567L", api.requests.get(0).dni());
        assertEquals(1, view.successCount);
    }

    // ------------------------------------------------------------------
    // Validación local: no se llama al servidor
    // ------------------------------------------------------------------

    @Test
    void emptyFormReportsEveryRequiredFieldWithoutCallingTheApi() {
        controller.submit(new CreatePatientRequest(null, null, null, null, null, null, null, null, null));

        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(FIELD_DNI, MSG_DNI_REQUIRED);
        expected.put(FIELD_SIP, MSG_SIP_REQUIRED);
        expected.put(FIELD_FIRST_NAME, MSG_FIRST_NAME_REQUIRED);
        expected.put(FIELD_LAST_NAME, MSG_LAST_NAME_REQUIRED);
        expected.put(FIELD_BIRTH_DATE, MSG_BIRTH_DATE_REQUIRED);
        expected.put(FIELD_GENDER, MSG_GENDER_REQUIRED);

        assertEquals(List.of(expected), view.errors);
        assertTrue(api.requests.isEmpty());
        assertTrue(view.loading.isEmpty());
        assertEquals(0, view.successCount);
    }

    @Test
    void invalidDniFormatIsRejectedLocally() {
        controller.submit(withDni("1234"));

        assertEquals(List.of(Map.of(FIELD_DNI, MSG_DNI_INVALID)), view.errors);
        assertTrue(api.requests.isEmpty());
    }

    @Test
    void birthDateWithWrongFormatIsRejectedLocally() {
        controller.submit(withBirthDate("17/05/1990"));

        assertEquals(List.of(Map.of(FIELD_BIRTH_DATE, MSG_BIRTH_DATE_INVALID)), view.errors);
        assertTrue(api.requests.isEmpty());
    }

    @Test
    void impossibleBirthDateIsRejectedLocally() {
        controller.submit(withBirthDate("2000-02-30"));

        assertEquals(List.of(Map.of(FIELD_BIRTH_DATE, MSG_BIRTH_DATE_INVALID)), view.errors);
    }

    @Test
    void futureBirthDateIsRejectedLocally() {
        controller.submit(withBirthDate(LocalDate.now().plusDays(1).toString()));

        assertEquals(List.of(Map.of(FIELD_BIRTH_DATE, MSG_BIRTH_DATE_FUTURE)), view.errors);
        assertTrue(api.requests.isEmpty());
    }

    @Test
    void birthDateTodayIsRejectedBecauseItMustBeInThePast() {
        controller.submit(withBirthDate(LocalDate.now().toString()));

        assertEquals(List.of(Map.of(FIELD_BIRTH_DATE, MSG_BIRTH_DATE_FUTURE)), view.errors);
    }

    @Test
    void unknownGenderCodeIsRejectedLocally() {
        controller.submit(new CreatePatientRequest(
                "12345678Z", "1234567890", "Ana", "López", "1990-05-17", "ROBOT",
                null, null, null));

        assertEquals(List.of(Map.of(FIELD_GENDER, MSG_GENDER_REQUIRED)), view.errors);
        assertTrue(api.requests.isEmpty());
    }

    @Test
    void invalidOptionalPhoneAndEmailAreRejectedLocally() {
        controller.submit(new CreatePatientRequest(
                "12345678Z", "1234567890", "Ana", "López", "1990-05-17", "FEMALE",
                "abc", "no-es-un-correo", null));

        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(FIELD_PHONE, MSG_PHONE_INVALID);
        expected.put(FIELD_EMAIL, MSG_EMAIL_INVALID);
        assertEquals(List.of(expected), view.errors);
        assertTrue(api.requests.isEmpty());
    }

    @Test
    void phoneWithInternationalPrefixAndSpacesIsAccepted() {
        controller.submit(new CreatePatientRequest(
                "12345678Z", "1234567890", "Ana", "López", "1990-05-17", "FEMALE",
                "+34 600 123 456", null, null));

        assertEquals(1, api.requests.size());
        assertEquals(1, view.successCount);
    }

    @Test
    void expiredSessionIsReportedWithoutCallingTheApi() {
        controller = controllerFor(expiredSession());

        controller.submit(validForm());

        assertEquals(List.of(Map.of(GENERAL_ERROR, MSG_SESSION_EXPIRED)), view.errors);
        assertTrue(api.requests.isEmpty());
        assertTrue(view.loading.isEmpty());
    }

    // ------------------------------------------------------------------
    // Errores del servidor
    // ------------------------------------------------------------------

    @Test
    void serverValidationErrorsAreShownPerField() {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        fieldErrors.put(FIELD_DNI, "DNI inválido");
        fieldErrors.put(FIELD_EMAIL, "Correo inválido");
        api.failure = new PatientApiException(
                PatientApiException.Kind.VALIDATION_ERROR, 400, "Datos inválidos", fieldErrors);

        controller.submit(validForm());

        assertEquals(List.of(fieldErrors), view.errors);
        assertEquals(List.of(true, false), view.loading);
        assertEquals(0, view.successCount);
    }

    @Test
    void serverValidationErrorWithoutFieldsShowsTheServerMessage() {
        api.failure = new PatientApiException(
                PatientApiException.Kind.VALIDATION_ERROR, 400, "Petición mal formada");

        controller.submit(validForm());

        assertEquals(List.of(Map.of(GENERAL_ERROR, "Petición mal formada")), view.errors);
    }

    @Test
    void serverValidationErrorWithoutAnythingShowsDefaultMessage() {
        api.failure = new PatientApiException(
                PatientApiException.Kind.VALIDATION_ERROR, 400, "  ");

        controller.submit(validForm());

        assertEquals(List.of(Map.of(GENERAL_ERROR, MSG_INVALID_DATA)), view.errors);
    }

    @Test
    void duplicatePatientShowsTheDuplicateWarning() {
        api.failure = new PatientApiException(
                PatientApiException.Kind.DUPLICATE_PATIENT, 409, "DNI duplicado");

        controller.submit(validForm());

        assertEquals(List.of(MSG_DUPLICATE), view.duplicateMessages);
        assertEquals(0, view.successCount);
        assertTrue(view.errors.isEmpty());
        assertEquals(List.of(true, false), view.loading);
    }

    @Test
    void unauthorizedShowsSessionMessage() {
        assertGeneralErrorFor(PatientApiException.Kind.UNAUTHORIZED, 401, MSG_UNAUTHORIZED);
    }

    @Test
    void forbiddenShowsPermissionMessage() {
        assertGeneralErrorFor(PatientApiException.Kind.FORBIDDEN, 403, MSG_FORBIDDEN);
    }

    @Test
    void serverErrorShowsServerMessage() {
        assertGeneralErrorFor(PatientApiException.Kind.SERVER_ERROR, 503, MSG_SERVER_ERROR);
    }

    @Test
    void connectivityErrorShowsConnectivityMessage() {
        assertGeneralErrorFor(PatientApiException.Kind.CONNECTIVITY_ERROR, -1, MSG_CONNECTIVITY);
    }

    @Test
    void unexpectedResponseShowsCheckBeforeRetryMessage() {
        assertGeneralErrorFor(PatientApiException.Kind.UNEXPECTED_RESPONSE, 201,
                MSG_UNEXPECTED_RESPONSE);
    }

    @Test
    void unexpectedRuntimeFailureRestoresTheFormAndShowsGenericError() {
        api.runtimeFailure = new IllegalStateException("fallo interno");

        controller.submit(validForm());

        assertEquals(List.of(Map.of(GENERAL_ERROR, MSG_UNEXPECTED_CLIENT)), view.errors);
        assertEquals(List.of(true, false), view.loading);
    }

    @Test
    void rejectedExecutionRestoresTheFormAndShowsGenericError() {
        Executor rejecting = command -> {
            throw new RejectedExecutionException("cerrado");
        };
        controller = new PatientRegistrationDesktopController(
                view, api, activeSession(), rejecting, Runnable::run);

        controller.submit(validForm());

        assertEquals(List.of(Map.of(GENERAL_ERROR, MSG_UNEXPECTED_CLIENT)), view.errors);
        assertEquals(List.of(true, false), view.loading);
        assertTrue(api.requests.isEmpty());
    }

    // ------------------------------------------------------------------
    // Hilos y contrato
    // ------------------------------------------------------------------

    @Test
    void resultsAreDeliveredThroughTheUiDispatcher() {
        List<Runnable> pendingUiTasks = new ArrayList<>();
        controller = new PatientRegistrationDesktopController(
                view, api, activeSession(), Runnable::run, pendingUiTasks::add);

        controller.submit(validForm());

        assertEquals(List.of(true), view.loading);
        assertEquals(0, view.successCount);
        assertEquals(1, pendingUiTasks.size());

        pendingUiTasks.forEach(Runnable::run);

        assertEquals(List.of(true, false), view.loading);
        assertEquals(1, view.successCount);
    }

    @Test
    void constructorRejectsNullDependencies() {
        assertThrows(NullPointerException.class, () -> new PatientRegistrationDesktopController(
                null, api, activeSession(), Runnable::run, Runnable::run));
        assertThrows(NullPointerException.class, () -> new PatientRegistrationDesktopController(
                view, null, activeSession(), Runnable::run, Runnable::run));
        assertThrows(NullPointerException.class, () -> new PatientRegistrationDesktopController(
                view, api, null, Runnable::run, Runnable::run));
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private void assertGeneralErrorFor(PatientApiException.Kind kind, int status, String message) {
        api.failure = new PatientApiException(kind, status, "mensaje del servidor");

        controller.submit(validForm());

        assertEquals(List.of(Map.of(GENERAL_ERROR, message)), view.errors);
        assertEquals(List.of(true, false), view.loading);
        assertEquals(0, view.successCount);
    }

    private PatientRegistrationDesktopController controllerFor(SessionToken session) {
        return new PatientRegistrationDesktopController(
                view, api, session, Runnable::run, Runnable::run);
    }

    private static SessionToken activeSession() {
        long expiresAt = Instant.now().plusSeconds(3600).getEpochSecond();
        return new SessionToken(JWT, "ADMISSION", "Ana López", Instant.now().getEpochSecond(), expiresAt);
    }

    private static SessionToken expiredSession() {
        long expiredAt = Instant.now().minusSeconds(60).getEpochSecond();
        return new SessionToken(JWT, "ADMISSION", "Ana López", expiredAt - 3600, expiredAt);
    }

    private static CreatePatientRequest validForm() {
        return new CreatePatientRequest(
                "12345678Z", "1234567890", "Ana", "López Martín", "1990-05-17", "FEMALE",
                "600123456", "ana@example.org", "Calle Mayor 1");
    }

    private static CreatePatientRequest withDni(String dni) {
        CreatePatientRequest base = validForm();
        return new CreatePatientRequest(dni, base.sip(), base.firstName(), base.lastName(),
                base.birthDate(), base.gender(), base.phone(), base.email(), base.address());
    }

    private static CreatePatientRequest withBirthDate(String birthDate) {
        CreatePatientRequest base = validForm();
        return new CreatePatientRequest(base.dni(), base.sip(), base.firstName(), base.lastName(),
                birthDate, base.gender(), base.phone(), base.email(), base.address());
    }

    private static final class FakePatientView implements PatientRegistrationView {

        boolean rendered;
        Consumer<CreatePatientRequest> handler;
        final List<Map<String, String>> errors = new ArrayList<>();
        final List<String> duplicateMessages = new ArrayList<>();
        final List<Boolean> loading = new ArrayList<>();
        int successCount;

        @Override
        public void render() {
            rendered = true;
        }

        @Override
        public void onSubmit(Consumer<CreatePatientRequest> handler) {
            this.handler = handler;
        }

        @Override
        public void showErrors(Map<String, String> errors) {
            this.errors.add(errors);
        }

        @Override
        public void showDuplicateWarning(String message) {
            duplicateMessages.add(message);
        }

        @Override
        public void showSuccess() {
            successCount++;
        }

        @Override
        public void setLoading(boolean loading) {
            this.loading.add(loading);
        }
    }

    private static final class RecordingPatientApiClient implements PatientApiClient {

        final List<CreatePatientRequest> requests = new ArrayList<>();
        final List<String> tokens = new ArrayList<>();
        PatientApiException failure;
        RuntimeException runtimeFailure;

        @Override
        public PatientResponse createPatient(CreatePatientRequest request, String bearerToken)
                throws PatientApiException {
            requests.add(request);
            tokens.add(bearerToken);

            if (failure != null) {
                throw failure;
            }
            if (runtimeFailure != null) {
                throw runtimeFailure;
            }
            return new PatientResponse("1", request.dni(), request.sip(), request.firstName(),
                    request.lastName(), request.birthDate(), request.gender(), request.phone(),
                    request.email(), request.address(), true, "2026-11-17T10:00:00Z");
        }
    }
}
