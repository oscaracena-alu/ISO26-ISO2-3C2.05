package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.CreatePatientRequest;
import es.uclm.esi.iso2.c5.cliente.model.PatientDetailModel;
import es.uclm.esi.iso2.c5.cliente.model.PatientResponse;
import es.uclm.esi.iso2.c5.cliente.model.PatientSearchCriteria;
import es.uclm.esi.iso2.c5.cliente.model.PatientSummaryModel;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiClient;
import es.uclm.esi.iso2.c5.cliente.net.PatientApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.PatientSearchView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatientSearchControllerTest {

    private static final Executor DIRECT = Runnable::run;

    private FakeSearchView view;
    private FakePatientApiClient apiClient;
    private InMemoryTokenStore tokenStore;
    private PatientSearchController controller;

    @BeforeEach
    void setUp() {
        view = new FakeSearchView();
        apiClient = new FakePatientApiClient();
        tokenStore = new InMemoryTokenStore(validSession());
        controller = new PatientSearchController(view, apiClient, tokenStore, DIRECT, DIRECT);
        controller.init();
    }

    @Test
    void tcDsk01_searchesWithValidCriteriaAndRendersResults() {
        PatientSummaryModel p1 = summary(1L, "12345678Z", "1234567890", true);
        apiClient.nextSearchResults = List.of(p1);

        controller.search(new PatientSearchCriteria(" 12345678z ", " 1234567890 ", " ", "1985-05-15", true));

        assertEquals("12345678Z", apiClient.lastCriteria.dni());
        assertEquals("1234567890", apiClient.lastCriteria.sip());
        assertNull(apiClient.lastCriteria.name());
        assertEquals("1985-05-15", apiClient.lastCriteria.birthDate());
        assertTrue(apiClient.lastCriteria.active());
        assertEquals(List.of(p1), view.renderedPatients);
        assertEquals(List.of(true, false), view.loadingStates);
        assertNull(view.lastInfo);
    }

    @Test
    void tcDsk02_showsInfoMessageWhenSearchReturnsEmptyList() {
        apiClient.nextSearchResults = List.of();

        controller.search(PatientSearchCriteria.empty());

        assertTrue(view.renderedPatients.isEmpty());
        assertEquals("No se encontraron pacientes coincidentes.", view.lastInfo);
    }

    @Test
    void tcDsk03_rejectsInvalidDniFormatAndControlLetterWithoutCallingApi() {
        controller.search(new PatientSearchCriteria("1234Z", null, null, null, null));
        assertEquals("El DNI debe tener 8 dígitos seguidos de una letra.", view.lastWarning);
        assertNull(apiClient.lastCriteria);

        view.lastWarning = null;
        controller.search(new PatientSearchCriteria("12345678A", null, null, null, null));
        assertEquals("La letra de control del DNI no es válida.", view.lastWarning);
        assertNull(apiClient.lastCriteria);
    }

    @Test
    void tcDsk04_rejectsInvalidOrFutureBirthDateWithoutCallingApi() {
        controller.search(new PatientSearchCriteria(null, null, null, "17-05-1990", null));
        assertEquals("La fecha de nacimiento debe tener formato AAAA-MM-DD.", view.lastWarning);
        assertNull(apiClient.lastCriteria);

        view.lastWarning = null;
        controller.search(new PatientSearchCriteria(null, null, null, "2999-01-01", null));
        assertEquals("La fecha de nacimiento no puede ser posterior a hoy.", view.lastWarning);
        assertNull(apiClient.lastCriteria);
    }

    @Test
    void tcDsk05_loadsPatientDetailWhenIdIsValid() {
        PatientDetailModel detail = new PatientDetailModel(
                42L, "12345678Z", "1234567890", "Ana", "López",
                "1990-05-17", "FEMALE", "600123456", "ana@example.org",
                "Calle Mayor 1", true, "2026-11-17T10:00:00Z", "2026-11-18T10:00:00Z");
        apiClient.nextDetail = detail;

        controller.viewPatientDetails(42L);

        assertEquals(42L, apiClient.lastDetailId);
        assertEquals(detail, view.shownDetail);
    }

    @Test
    void tcDsk06_warnsWhenViewingDetailsWithoutSelectedPatient() {
        controller.viewPatientDetails(null);
        assertEquals("Seleccione un paciente de la lista para ver su ficha.", view.lastWarning);
        assertNull(apiClient.lastDetailId);

        view.lastWarning = null;
        controller.viewPatientDetails(0L);
        assertEquals("Seleccione un paciente de la lista para ver su ficha.", view.lastWarning);
    }

    @Test
    void tcDsk07_handlesUnauthorizedAndForbiddenErrors() {
        apiClient.nextError = new PatientApiException(PatientApiException.Kind.UNAUTHORIZED, 401, "Caducado");
        controller.search(PatientSearchCriteria.empty());
        assertTrue(tokenStore.cleared);
        assertTrue(view.navigatedToLogin);
        assertEquals("Su sesión ha caducado. Vuelva a iniciar sesión.", view.lastError);

        view.lastError = null;
        tokenStore.save(validSession());
        apiClient.nextError = new PatientApiException(PatientApiException.Kind.FORBIDDEN, 403, "Sin permiso");
        controller.viewPatientDetails(5L);
        assertEquals("Acceso no autorizado: su rol no tiene permisos para consultar pacientes.", view.lastError);
    }

    @Test
    void tcDsk08_handlesNotFoundValidationConnectivityAndServerErrors() {
        apiClient.nextError = new PatientApiException(PatientApiException.Kind.NOT_FOUND, 404, "No existe");
        controller.viewPatientDetails(99L);
        assertEquals("El paciente solicitado no existe en el sistema.", view.lastError);

        apiClient.nextError = new PatientApiException(PatientApiException.Kind.VALIDATION_ERROR, 400, "Filtro inválido");
        controller.search(PatientSearchCriteria.empty());
        assertEquals("Filtro inválido", view.lastWarning);

        apiClient.nextError = new PatientApiException(
                PatientApiException.Kind.CONNECTIVITY_ERROR, "Sin red", new RuntimeException());
        controller.search(PatientSearchCriteria.empty());
        assertEquals("No se pudo conectar con el servidor hospitalario.", view.lastError);

        apiClient.nextError = new PatientApiException(PatientApiException.Kind.SERVER_ERROR, 500, "Error interno");
        controller.search(PatientSearchCriteria.empty());
        assertEquals("Error interno", view.lastError);
    }

    @Test
    void tcDsk10_redirectsToLoginWhenSessionMissingOrExpiredAndClearsFilters() {
        controller.clearFilters();
        assertTrue(view.filtersCleared);

        FakeSearchView unauthView = new FakeSearchView();
        InMemoryTokenStore emptyStore = new InMemoryTokenStore(null);
        PatientSearchController unauthController = new PatientSearchController(
                unauthView, apiClient, emptyStore, DIRECT, DIRECT);

        unauthController.init();
        assertTrue(unauthView.navigatedToLogin);
        assertNotNull(unauthView.lastError);

        unauthView.navigatedToLogin = false;
        unauthController.search(PatientSearchCriteria.empty());
        assertTrue(unauthView.navigatedToLogin);

        unauthView.navigatedToLogin = false;
        unauthController.viewPatientDetails(1L);
        assertTrue(unauthView.navigatedToLogin);
    }

    @Test
    void ignoresUiCallbacksWhenViewIsInactive() {
        view.active = false;
        apiClient.nextSearchResults = List.of(summary(1L, "12345678Z", "123", true));

        controller.search(PatientSearchCriteria.empty());

        assertNull(view.renderedPatients);
        assertFalse(view.loadingStates.contains(false));
    }

    private static SessionToken validSession() {
        return new SessionToken(
                "jwt.token",
                "ADMISSION",
                "Ana López",
                Instant.now().getEpochSecond(),
                Instant.now().plusSeconds(3600).getEpochSecond());
    }

    private static PatientSummaryModel summary(Long id, String dni, String sip, boolean active) {
        return new PatientSummaryModel(id, dni, sip, "Juan", "Pérez", "1985-05-15", "MALE", "600112233", active);
    }

    private static final class FakeSearchView implements PatientSearchView {
        boolean active = true;
        List<PatientSummaryModel> renderedPatients;
        PatientDetailModel shownDetail;
        final List<Boolean> loadingStates = new ArrayList<>();
        boolean filtersCleared;
        String lastInfo;
        String lastWarning;
        String lastError;
        boolean navigatedToLogin;
        Consumer<PatientSearchCriteria> onSearch;
        Consumer<Long> onViewDetail;
        Runnable onClearFilters;

        @Override
        public void setPatients(List<PatientSummaryModel> patients) {
            this.renderedPatients = patients;
        }

        @Override
        public void showPatientDetails(PatientDetailModel patient) {
            this.shownDetail = patient;
        }

        @Override
        public void setLoading(boolean loading) {
            loadingStates.add(loading);
        }

        @Override
        public void clearFilters() {
            filtersCleared = true;
        }

        @Override
        public void showInfoMessage(String message) {
            this.lastInfo = message;
        }

        @Override
        public void showWarningMessage(String message) {
            this.lastWarning = message;
        }

        @Override
        public void showErrorMessage(String message) {
            this.lastError = message;
        }

        @Override
        public void navigateToLogin() {
            this.navigatedToLogin = true;
        }

        @Override
        public boolean isViewActive() {
            return active;
        }

        @Override
        public void bindEvents(
                Consumer<PatientSearchCriteria> onSearch,
                Consumer<Long> onViewDetail,
                Runnable onClearFilters) {
            this.onSearch = onSearch;
            this.onViewDetail = onViewDetail;
            this.onClearFilters = onClearFilters;
        }
    }

    private static final class FakePatientApiClient implements PatientApiClient {
        PatientSearchCriteria lastCriteria;
        Long lastDetailId;
        List<PatientSummaryModel> nextSearchResults = List.of();
        PatientDetailModel nextDetail;
        PatientApiException nextError;

        @Override
        public PatientResponse createPatient(CreatePatientRequest request, String bearerToken) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<PatientSummaryModel> searchPatients(PatientSearchCriteria criteria, String bearerToken)
                throws PatientApiException {
            if (nextError != null) {
                throw nextError;
            }
            this.lastCriteria = criteria;
            return nextSearchResults;
        }

        @Override
        public PatientDetailModel getPatientById(Long patientId, String bearerToken)
                throws PatientApiException {
            if (nextError != null) {
                throw nextError;
            }
            this.lastDetailId = patientId;
            return nextDetail;
        }

        @Override
        public PatientDetailModel getPatientByDni(String dni, String bearerToken) {
            throw new UnsupportedOperationException();
        }

        @Override
        public PatientDetailModel getPatientBySip(String sip, String bearerToken) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class InMemoryTokenStore implements TokenStore {
        private SessionToken token;
        boolean cleared;

        InMemoryTokenStore(SessionToken token) {
            this.token = token;
        }

        @Override
        public void save(SessionToken session) {
            this.token = session;
        }

        @Override
        public Optional<SessionToken> load() {
            return Optional.ofNullable(token);
        }

        @Override
        public void clear() {
            this.token = null;
            this.cleared = true;
        }
    }
}
