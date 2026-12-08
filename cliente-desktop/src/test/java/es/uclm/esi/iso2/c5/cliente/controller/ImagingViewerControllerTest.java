package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.DicomStudyDetailDTO;
import es.uclm.esi.iso2.c5.cliente.model.ImagingStudySummaryDTO;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.ImagingApiClient;
import es.uclm.esi.iso2.c5.cliente.net.ImagingApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.ImagingViewerView;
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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImagingViewerControllerTest {

    private static final Executor DIRECT_EXECUTOR = Runnable::run;

    private StubView view;
    private StubApiClient apiClient;
    private StubTokenStore tokenStore;
    private ImagingViewerController controller;

    private ImagingStudySummaryDTO study;
    private DicomStudyDetailDTO detail;

    @BeforeEach
    void setUp() {
        view = new StubView();
        apiClient = new StubApiClient();
        tokenStore = new StubTokenStore();
        tokenStore.session = new SessionToken(
                "jwt.doctor.token", "DOCTOR", "Dr. García", 1L, 3600000L);
        controller = new ImagingViewerController(
                view, apiClient, tokenStore, DIRECT_EXECUTOR, DIRECT_EXECUTOR);

        study = new ImagingStudySummaryDTO(
                "1.2.840.1", 5001L, 1001L, "Angio-TAC Torácico",
                "2026-12-01T10:50:00", 8001L, "SIGNED",
                "Sin signos de tromboembolismo pulmonar agudo.", 124);
        detail = new DicomStudyDetailDTO(
                "1.2.840.1", 101L, "CT", 3,
                List.of("/api/v1/pacs/wado?instance=1", "/api/v1/pacs/wado?instance=2"),
                "Estudio sin defectos de repleción.", "dr.martinez", "2026-12-01T14:20:00Z");
    }

    @Test
    @DisplayName("TC-DSK-01: loadPatientStudies() válido muestra los estudios y desactiva la carga")
    void loadPatientStudies_valid_displaysStudies() {
        apiClient.studiesToReturn = List.of(study);

        controller.loadPatientStudies("101");

        assertEquals(1, apiClient.patientCallCount);
        assertEquals(101L, apiClient.lastPatientId);
        assertEquals(1, view.displayedStudies.size());
        assertSame(study, view.displayedStudies.get(0));
        assertEquals(List.of(true, false), view.loadingStates);
        assertNull(view.validationError);
        assertNull(view.errorMessage);
    }

    @Test
    @DisplayName("TC-DSK-01b: loadPatientStudies() con lista vacía o nula muestra estado vacío")
    void loadPatientStudies_emptyAndNull_displaysEmptyList() {
        apiClient.studiesToReturn = List.of();
        controller.loadPatientStudies("1");
        assertNotNull(view.displayedStudies);
        assertTrue(view.displayedStudies.isEmpty());
        assertEquals(List.of(true, false), view.loadingStates);

        apiClient.studiesToReturn = null;
        controller.loadPatientStudies("1");
        assertNotNull(view.displayedStudies);
        assertTrue(view.displayedStudies.isEmpty());
        assertEquals(2, apiClient.patientCallCount);
    }

    @Test
    @DisplayName("TC-DSK-02: loadPatientStudies() valida IDs nulos, no numéricos y no positivos sin llamar a la API")
    void loadPatientStudies_invalidIds_failValidationWithoutCallingApi() {
        for (String invalid : new String[]{null, "", "   ", "0", "-1", "abc", "9".repeat(30)}) {
            view.validationError = null;
            controller.loadPatientStudies(invalid);
            assertNotNull(view.validationError, "Debe validar: " + invalid);
            assertTrue(view.validationError.toLowerCase().contains("paciente"));
        }
        assertEquals(0, apiClient.patientCallCount);
        assertTrue(view.loadingStates.isEmpty());
    }

    @Test
    @DisplayName("TC-DSK-03: loadDicomStudy() válido muestra el detalle y desactiva la carga")
    void loadDicomStudy_valid_displaysDetail() {
        apiClient.detailToReturn = detail;

        controller.loadDicomStudy(" 1.2.840.1 ");

        assertEquals(1, apiClient.dicomCallCount);
        assertEquals("1.2.840.1", apiClient.lastStudyUid);
        assertSame(detail, view.displayedDetail);
        assertEquals(List.of(true, false), view.loadingStates);
        assertNull(view.validationError);
        assertNull(view.errorMessage);
    }

    @Test
    @DisplayName("TC-DSK-03b: loadDicomStudy() respeta los límites de 1 y 128 caracteres y rechaza 129 y vacío")
    void loadDicomStudy_uidBoundaries() {
        controller.loadDicomStudy("1");
        controller.loadDicomStudy("1".repeat(128));
        assertEquals(2, apiClient.dicomCallCount);

        controller.loadDicomStudy("1".repeat(129));
        controller.loadDicomStudy("   ");
        controller.loadDicomStudy("");
        controller.loadDicomStudy(null);

        assertEquals(2, apiClient.dicomCallCount);
        assertNotNull(view.validationError);
        assertTrue(view.validationError.toLowerCase().contains("uid"));
    }

    @Test
    @DisplayName("TC-DSK-04: loadDicomStudy() muestra error descriptivo ante 404 y 502")
    void loadDicomStudy_apiErrors_showError() {
        apiClient.exceptionToThrow = new ImagingApiException(
                ImagingApiException.Kind.NOT_FOUND, 404, "Estudio no encontrado");
        controller.loadDicomStudy("1.2.840.1");
        assertEquals("Estudio no encontrado", view.errorMessage);
        assertEquals(List.of(true, false), view.loadingStates);

        apiClient.exceptionToThrow = new ImagingApiException(
                ImagingApiException.Kind.SERVER_ERROR, 502, "Servicio PACS no disponible");
        controller.loadDicomStudy("1.2.840.1");
        assertEquals("Servicio PACS no disponible", view.errorMessage);
        assertEquals(List.of(true, false, true, false), view.loadingStates);
    }

    @Test
    @DisplayName("Errores de red inesperados y ausencia de sesión se notifican sin llamar a la API")
    void unexpectedErrorsAndMissingSession_areReported() {
        apiClient.runtimeExceptionToThrow = new RuntimeException("Boom");
        controller.loadPatientStudies("101");
        assertTrue(view.errorMessage.contains("inesperado"));
        assertEquals(List.of(true, false), view.loadingStates);

        apiClient.runtimeExceptionToThrow = null;
        tokenStore.session = null;
        controller.loadPatientStudies("101");
        assertTrue(view.errorMessage.contains("sesión"));
        assertEquals(1, apiClient.patientCallCount);

        controller.loadDicomStudy("1.2.840.1");
        assertTrue(view.errorMessage.contains("sesión"));
        assertEquals(0, apiClient.dicomCallCount);
    }

    @Test
    @DisplayName("Las validaciones públicas aceptan límites ligeros y rechazan entradas inválidas")
    void publicValidations_coverBoundaries() {
        assertTrue(controller.validatePatientId("1").valid());
        assertTrue(controller.validatePatientId("101").valid());
        assertFalse(controller.validatePatientId("0").valid());
        assertFalse(controller.validatePatientId("-1").valid());
        assertFalse(controller.validatePatientId("abc").valid());
        assertFalse(controller.validatePatientId(null).valid());

        assertTrue(controller.validateStudyUid("1").valid());
        assertTrue(controller.validateStudyUid("1".repeat(128)).valid());
        assertFalse(controller.validateStudyUid("1".repeat(129)).valid());
        assertFalse(controller.validateStudyUid("   ").valid());
        assertFalse(controller.validateStudyUid(null).valid());
        assertTrue(controller.validateStudyUid("1".repeat(129)).errors().get(0).contains("128"));
    }

    private static final class StubView implements ImagingViewerView {
        final List<Boolean> loadingStates = new ArrayList<>();
        String validationError;
        String errorMessage;
        List<ImagingStudySummaryDTO> displayedStudies;
        DicomStudyDetailDTO displayedDetail;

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
        public void displayStudies(List<ImagingStudySummaryDTO> studies) {
            this.displayedStudies = studies;
        }

        @Override
        public void displayDicomStudy(DicomStudyDetailDTO detail) {
            this.displayedDetail = detail;
        }
    }

    private static final class StubApiClient implements ImagingApiClient {
        int patientCallCount;
        Long lastPatientId;
        int dicomCallCount;
        String lastStudyUid;
        List<ImagingStudySummaryDTO> studiesToReturn = List.of();
        DicomStudyDetailDTO detailToReturn;
        ImagingApiException exceptionToThrow;
        RuntimeException runtimeExceptionToThrow;

        @Override
        public List<ImagingStudySummaryDTO> getPatientImagingStudies(Long patientId)
                throws ImagingApiException {
            patientCallCount++;
            lastPatientId = patientId;
            if (runtimeExceptionToThrow != null) {
                throw runtimeExceptionToThrow;
            }
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return studiesToReturn;
        }

        @Override
        public DicomStudyDetailDTO getDicomStudyDetail(String studyUid)
                throws ImagingApiException {
            dicomCallCount++;
            lastStudyUid = studyUid;
            if (runtimeExceptionToThrow != null) {
                throw runtimeExceptionToThrow;
            }
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return detailToReturn;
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
