package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.ProcedureCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureFilter;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureModel;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureUpdateRequest;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.ProcedureApiClient;
import es.uclm.esi.iso2.c5.cliente.net.ProcedureApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.ProcedureCatalogView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.provider.Arguments;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;

abstract class ProcedureCatalogDesktopControllerTestSupport {

    private static final String VALID_TOKEN = "jwt.admin.token.test";

    protected FakeView view;
    protected InMemoryTokenStore tokenStore;
    protected MockApiClient apiClient;
    protected ProcedureCatalogDesktopController controller;
    protected ProcedureModel torax;
    protected ProcedureModel tac;

    @BeforeEach
    void preparar() {
        view = new FakeView();
        tokenStore = new InMemoryTokenStore();
        tokenStore.save(session("ADMIN"));

        torax = new ProcedureModel(1L, "Tórax", "Radiografía convencional", 15,
                "Ayuno no necesario", false, false, true);
        tac = new ProcedureModel(2L, "TAC craneal", "Tomografía", 30,
                "Retirar objetos metálicos", true, true, false);

        apiClient = new MockApiClient();
        apiClient.proceduresToReturn = new ArrayList<>(List.of(torax, tac));
        controller = newController();
    }

    protected ProcedureCatalogDesktopController newController() {
        return new ProcedureCatalogDesktopController(
                view, apiClient, tokenStore, Runnable::run, Runnable::run);
    }

    protected void useRole(String role) {
        tokenStore.save(session(role));
        controller = newController();
        controller.init();
    }

    protected static ProcedureCreateRequest createRequest(String name,
                                                          String type,
                                                          Integer duration,
                                                          String preparation) {
        return new ProcedureCreateRequest(name, type, duration, preparation, false, false);
    }

    protected static ProcedureUpdateRequest updateRequest(String name,
                                                          String type,
                                                          Integer duration,
                                                          String preparation) {
        return new ProcedureUpdateRequest(name, type, duration, preparation,
                false, false, true);
    }

    private static SessionToken session(String role) {
        return new SessionToken(
                VALID_TOKEN,
                role,
                "Usuario de prueba",
                Instant.now().getEpochSecond(),
                Instant.now().plusSeconds(3600).getEpochSecond());
    }

    protected static Stream<Arguments> casosInvalidosDeAlta() {
        return Stream.of(
                Arguments.of("denominación nula", createRequest(null, "Radiografía", 15, ""),
                        "denominación es obligatoria"),
                Arguments.of("denominación en blanco", createRequest("   ", "Radiografía", 15, ""),
                        "denominación es obligatoria"),
                Arguments.of("denominación de 1 carácter (límite inferior)",
                        createRequest("A", "Radiografía", 15, ""), "entre 2 y 100"),
                Arguments.of("denominación de 101 caracteres (límite superior)",
                        createRequest("A".repeat(101), "Radiografía", 15, ""), "entre 2 y 100"),
                Arguments.of("modalidad nula", createRequest("Tórax", null, 15, ""),
                        "Debe indicar una modalidad"),
                Arguments.of("modalidad en blanco", createRequest("Tórax", "   ", 15, ""),
                        "Debe indicar una modalidad"),
                Arguments.of("modalidad de 101 caracteres",
                        createRequest("Tórax", "M".repeat(101), 15, ""), "no puede superar"),
                Arguments.of("duración nula", createRequest("Tórax", "Radiografía", null, ""),
                        "duración estimada es obligatoria"),
                Arguments.of("duración 0 (límite inferior)",
                        createRequest("Tórax", "Radiografía", 0, ""), "entre 1 y 240"),
                Arguments.of("duración 241 (límite superior)",
                        createRequest("Tórax", "Radiografía", 241, ""), "entre 1 y 240"),
                Arguments.of("preparación de 501 caracteres",
                        createRequest("Tórax", "Radiografía", 15, "P".repeat(501)),
                        "500 caracteres"));
    }

    protected static Stream<Arguments> casosValidosDeAlta() {
        return Stream.of(
                Arguments.of("denominación de 2 caracteres (límite inferior)",
                        createRequest("AB", "Radiografía", 15, "")),
                Arguments.of("denominación de 100 caracteres (límite superior)",
                        createRequest("A".repeat(100), "Radiografía", 15, "")),
                Arguments.of("modalidad de 100 caracteres (límite superior)",
                        createRequest("Tórax", "M".repeat(100), 15, "")),
                Arguments.of("duración mínima de 1 minuto", createRequest("Tórax", "Radiografía", 1, "")),
                Arguments.of("duración máxima de 240 minutos", createRequest("Tórax", "Radiografía", 240, "")),
                Arguments.of("preparación de 500 caracteres (límite superior)",
                        createRequest("Tórax", "Radiografía", 15, "P".repeat(500))),
                Arguments.of("preparación nula", createRequest("Tórax", "Radiografía", 15, null)));
    }

    protected static Stream<Arguments> casosInvalidosDeActualizacion() {
        return Stream.of(
                Arguments.of("denominación de 1 carácter",
                        updateRequest("A", "Tomografía", 30, ""), "entre 2 y 100"));
    }

    protected static Stream<Arguments> casosDeBajaRechazada() {
        return Stream.of(
                Arguments.of("sin selección", null, "Seleccione", true),
                Arguments.of("sin identificador",
                        new ProcedureModel(null, "Sin id", "Radiografía", 10,
                                "", false, false, true), "identificar", false),
                Arguments.of("ya inactivo",
                        new ProcedureModel(2L, "TAC craneal", "Tomografía", 30,
                                "Retirar objetos metálicos", true, true, false),
                        "ya está inactivo", true));
    }

    protected static Stream<Arguments> casosDeErrorDeApi() {
        return Stream.of(
                Arguments.of("400 validación",
                        new ProcedureApiException(ProcedureApiException.Kind.VALIDATION_ERROR,
                                400, "Datos no válidos"), "Datos no válidos"),
                Arguments.of("401 no autorizado",
                        new ProcedureApiException(ProcedureApiException.Kind.UNAUTHORIZED,
                                401, "Token expirado"), "Sesión no válida"),
                Arguments.of("404 no encontrado",
                        new ProcedureApiException(ProcedureApiException.Kind.NOT_FOUND,
                                404, "No existe"), "No existe"),
                Arguments.of("409 conflicto",
                        new ProcedureApiException(ProcedureApiException.Kind.CONFLICT,
                                409, "Conflicto de estado"), "Conflicto de estado"),
                Arguments.of("500 servidor",
                        new ProcedureApiException(ProcedureApiException.Kind.SERVER_ERROR,
                                500, "Fallo interno"), "Error interno del servidor"),
                Arguments.of("418 respuesta inesperada",
                        new ProcedureApiException(ProcedureApiException.Kind.UNEXPECTED_RESPONSE,
                                418, "Tetera"), "418"),
                Arguments.of("conectividad",
                        new ProcedureApiException(ProcedureApiException.Kind.CONNECTIVITY_ERROR,
                                "Sin red"), "No se pudo conectar"));
    }

    protected static final class FakeView implements ProcedureCatalogView {

        boolean rendered;
        boolean loading;
        boolean readOnly;
        List<ProcedureModel> displayedProcedures = new ArrayList<>();
        List<String> availableModalities = new ArrayList<>();
        String successMessage;
        String errorMessage;
        String warningMessage;

        ProcedureModel promptedDeactivation;
        Runnable confirmDeactivationAction;

        boolean closedDialog;
        boolean openedCreateDialog;
        ProcedureModel openedEditProcedure;
        List<String> openedModalities = new ArrayList<>();

        Runnable refreshHandler;
        Runnable createHandler;
        Consumer<ProcedureModel> editHandler;
        Consumer<ProcedureModel> deactivateHandler;
        Consumer<ProcedureFilter> filterHandler;
        Consumer<ProcedureCreateRequest> saveNewHandler;
        BiConsumer<Long, ProcedureUpdateRequest> saveUpdateHandler;

        @Override
        public void render() { rendered = true; }

        @Override
        public void displayProcedures(List<ProcedureModel> procedures) {
            this.displayedProcedures = procedures != null ? procedures : new ArrayList<>();
        }

        @Override
        public void setAvailableModalities(List<String> modalities) {
            this.availableModalities = modalities != null ? modalities : new ArrayList<>();
        }

        @Override
        public void setReadOnly(boolean readOnly) { this.readOnly = readOnly; }

        @Override
        public void setLoading(boolean loading) { this.loading = loading; }

        @Override
        public void showSuccessMessage(String message) { this.successMessage = message; }

        @Override
        public void showErrorMessage(String message) { this.errorMessage = message; }

        @Override
        public void showWarningMessage(String message) { this.warningMessage = message; }

        @Override
        public void promptDeactivateConfirmation(ProcedureModel procedure, Runnable onConfirm) {
            this.promptedDeactivation = procedure;
            this.confirmDeactivationAction = onConfirm;
        }

        @Override
        public void openCreateProcedureDialog(List<String> modalities) {
            this.openedCreateDialog = true;
            this.openedModalities = modalities != null ? modalities : new ArrayList<>();
        }

        @Override
        public void openEditProcedureDialog(ProcedureModel procedure, List<String> modalities) {
            this.openedEditProcedure = procedure;
            this.openedModalities = modalities != null ? modalities : new ArrayList<>();
        }

        @Override
        public void closeProcedureDialog() { this.closedDialog = true; }

        @Override
        public void onRefreshRequested(Runnable handler) { this.refreshHandler = handler; }

        @Override
        public void onCreateRequested(Runnable handler) { this.createHandler = handler; }

        @Override
        public void onEditRequested(Consumer<ProcedureModel> handler) { this.editHandler = handler; }

        @Override
        public void onDeactivateRequested(Consumer<ProcedureModel> handler) {
            this.deactivateHandler = handler;
        }

        @Override
        public void onFilterChanged(Consumer<ProcedureFilter> handler) { this.filterHandler = handler; }

        @Override
        public void onSaveNewProcedure(Consumer<ProcedureCreateRequest> handler) {
            this.saveNewHandler = handler;
        }

        @Override
        public void onSaveUpdatedProcedure(BiConsumer<Long, ProcedureUpdateRequest> handler) {
            this.saveUpdateHandler = handler;
        }
    }

    protected static class MockApiClient implements ProcedureApiClient {

        List<ProcedureModel> proceduresToReturn = new ArrayList<>();
        ProcedureModel updatedToReturn;
        ProcedureApiException exceptionToThrow;
        RuntimeException runtimeException;

        int listCallCount;
        int createCallCount;
        int updateCallCount;

        ProcedureFilter lastFilter;
        ProcedureCreateRequest lastCreateRequest;
        ProcedureUpdateRequest lastUpdateRequest;
        Long lastUpdatedId;

        @Override
        public List<ProcedureModel> listProcedures(ProcedureFilter filter, String token)
                throws ProcedureApiException {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            if (runtimeException != null) {
                throw runtimeException;
            }
            listCallCount++;
            lastFilter = filter;
            return proceduresToReturn;
        }

        @Override
        public ProcedureModel createProcedure(ProcedureCreateRequest request, String token)
                throws ProcedureApiException {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            if (runtimeException != null) {
                throw runtimeException;
            }
            createCallCount++;
            lastCreateRequest = request;
            return new ProcedureModel(99L, request.name(), request.type(),
                    request.estimatedDuration(), request.priorPreparation(),
                    request.requiresContrast(), request.requiresConsent(), true);
        }

        @Override
        public ProcedureModel updateProcedure(Long id, ProcedureUpdateRequest request, String token)
                throws ProcedureApiException {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            if (runtimeException != null) {
                throw runtimeException;
            }
            updateCallCount++;
            lastUpdatedId = id;
            lastUpdateRequest = request;
            return updatedToReturn != null
                    ? updatedToReturn
                    : new ProcedureModel(id, request.name(), request.type(),
                    request.estimatedDuration(), request.priorPreparation(),
                    request.requiresContrast(), request.requiresConsent(), request.active());
        }
    }

    protected static final class InMemoryTokenStore implements TokenStore {

        private SessionToken session;

        @Override
        public Optional<SessionToken> load() { return Optional.ofNullable(session); }

        @Override
        public void save(SessionToken session) { this.session = session; }

        @Override
        public void clear() { this.session = null; }
    }
}
