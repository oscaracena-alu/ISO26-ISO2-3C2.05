package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.ProcedureCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureFilter;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureModel;
import es.uclm.esi.iso2.c5.cliente.model.ProcedureUpdateRequest;
import es.uclm.esi.iso2.c5.cliente.net.ProcedureApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del controlador del catálogo de tipos de prueba (CU-SYS-02).
 *
 * <p>Se aplican clases de equivalencia, valores límite y conjetura de errores
 * sobre las validaciones, el control de roles, la baja lógica (D-035), los
 * filtros en cliente (D-037) y la traducción de errores HTTP.</p>
 */
class ProcedureCatalogDesktopControllerTest extends ProcedureCatalogDesktopControllerTestSupport {

    // ------------------------------------------------------------------
    // Inicio y control de acceso por rol
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Al iniciar, ADMIN ve el catálogo cargado y puede editar")
    void initLoadsCatalogForAdmin() {
        controller.init();

        assertAll(
                () -> assertTrue(view.rendered),
                () -> assertFalse(view.loading),
                () -> assertFalse(view.readOnly),
                () -> assertEquals(2, view.displayedProcedures.size()),
                () -> assertEquals(List.of("Radiografía convencional", "Tomografía"),
                        view.availableModalities),
                () -> assertEquals(1, apiClient.listCallCount));
    }

    @ParameterizedTest(name = "rol {0}")
    @ValueSource(strings = {"ADMISSION", "DOCTOR", "PATIENT", "UNKNOWN"})
    @DisplayName("Los roles distintos de ADMIN cargan el catálogo en solo lectura")
    void nonAdminRolesAreReadOnly(String role) {
        useRole(role);

        assertAll(
                () -> assertTrue(view.readOnly),
                () -> assertEquals(2, view.displayedProcedures.size()),
                () -> assertEquals(1, apiClient.listCallCount));
    }

    @Test
    @DisplayName("Sin sesión activa se muestra un error de reautenticación y no se consulta la API")
    void withoutSessionShowsLoginError() {
        tokenStore.clear();

        controller.init();

        assertAll(
                () -> assertTrue(view.readOnly),
                () -> assertTrue(view.errorMessage.contains("No hay una sesión activa")),
                () -> assertEquals(0, apiClient.listCallCount));
    }

    // ------------------------------------------------------------------
    // Alta
    // ------------------------------------------------------------------

    @ParameterizedTest(name = "{0}")
    @MethodSource("casosInvalidosDeAlta")
    @DisplayName("El alta rechaza las clases inválidas y los valores límite fuera de rango")
    void createRejectsInvalidRequests(String caseName,
                                      ProcedureCreateRequest request,
                                      String expectedMessage) {
        controller.init();

        controller.handleCreateProcedureSubmit(request);

        assertAll(
                () -> assertNotNull(view.errorMessage),
                () -> assertTrue(view.errorMessage.contains(expectedMessage)),
                () -> assertEquals(0, apiClient.createCallCount),
                () -> assertFalse(view.closedDialog));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("casosValidosDeAlta")
    @DisplayName("El alta acepta las clases válidas y los valores límite permitidos")
    void createAcceptsValidRequests(String caseName, ProcedureCreateRequest request) {
        controller.init();

        controller.handleCreateProcedureSubmit(request);

        assertAll(
                () -> assertNull(view.errorMessage),
                () -> assertEquals(1, apiClient.createCallCount),
                () -> assertNotNull(apiClient.lastCreateRequest),
                () -> assertTrue(view.closedDialog),
                () -> assertTrue(view.successMessage.contains(request.name())));
    }

    @Test
    @DisplayName("El alta rechaza una petición nula")
    void createRejectsNullRequest() {
        controller.init();

        controller.handleCreateProcedureSubmit(null);

        assertAll(
                () -> assertEquals("La información del tipo de prueba es obligatoria.",
                        controller.validateCreateRequest(null)),
                () -> assertTrue(view.errorMessage.contains("obligatoria")),
                () -> assertEquals(0, apiClient.createCallCount));
    }

    @Test
    @DisplayName("El alta sin sesión activa pide reautenticarse y no llama a la API")
    void createWithoutSessionShowsLoginError() {
        controller.init();
        tokenStore.clear();

        controller.handleCreateProcedureSubmit(createRequest("RM", "Resonancia", 30, ""));

        assertAll(
                () -> assertTrue(view.errorMessage.contains("No hay una sesión activa")),
                () -> assertEquals(0, apiClient.createCallCount));
    }

    // ------------------------------------------------------------------
    // Edición
    // ------------------------------------------------------------------

    @Test
    @DisplayName("La edición actualiza el tipo de prueba y recarga el catálogo")
    void updateProcedureSuccess() {
        controller.init();
        apiClient.updatedToReturn = new ProcedureModel(2L, "TAC craneal", "Tomografía", 35,
                "Sin contraste", false, true, false);

        controller.handleUpdateProcedureSubmit(2L, updateRequest(
                "TAC craneal", "Tomografía", 35, "Sin contraste"));

        assertAll(
                () -> assertNotNull(apiClient.lastUpdateRequest),
                () -> assertEquals(Long.valueOf(2L), apiClient.lastUpdatedId),
                () -> assertEquals(35, apiClient.lastUpdateRequest.estimatedDuration().intValue()),
                () -> assertTrue(view.closedDialog),
                () -> assertTrue(view.successMessage.contains("actualizado")),
                () -> assertNull(view.errorMessage));
    }

    @Test
    @DisplayName("La edición rechaza un identificador nulo sin llamar a la API")
    void updateRejectsNullId() {
        controller.init();

        controller.handleUpdateProcedureSubmit(null,
                updateRequest("TAC craneal", "Tomografía", 35, ""));

        assertAll(
                () -> assertTrue(view.errorMessage.contains("Identificador")),
                () -> assertEquals(0, apiClient.updateCallCount));
    }

    @Test
    @DisplayName("La edición rechaza una petición nula")
    void updateRejectsNullRequest() {
        controller.init();

        controller.handleUpdateProcedureSubmit(2L, null);

        assertAll(
                () -> assertTrue(view.errorMessage.contains("actualización es obligatoria")),
                () -> assertEquals(0, apiClient.updateCallCount));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("casosInvalidosDeActualizacion")
    @DisplayName("La edición aplica las mismas reglas de validación que el alta")
    void updateRejectsInvalidFields(String caseName,
                                    ProcedureUpdateRequest request,
                                    String expectedMessage) {
        controller.init();

        controller.handleUpdateProcedureSubmit(2L, request);

        assertAll(
                () -> assertTrue(view.errorMessage.contains(expectedMessage)),
                () -> assertEquals(0, apiClient.updateCallCount));
    }

    @Test
    @DisplayName("La edición sin sesión activa pide reautenticarse y no llama a la API")
    void updateWithoutSessionShowsLoginError() {
        controller.init();
        tokenStore.clear();

        controller.handleUpdateProcedureSubmit(2L, updateRequest("TAC", "Tomografía", 30, ""));

        assertAll(
                () -> assertTrue(view.errorMessage.contains("No hay una sesión activa")),
                () -> assertEquals(0, apiClient.updateCallCount));
    }

    @Test
    @DisplayName("Un error de la API al editar mantiene abierto el formulario")
    void updateApiErrorKeepsFormOpen() {
        controller.init();
        apiClient.exceptionToThrow = new ProcedureApiException(
                ProcedureApiException.Kind.CONFLICT, 409, "Conflicto al actualizar");

        controller.handleUpdateProcedureSubmit(2L, updateRequest("TAC", "Tomografía", 30, ""));

        assertAll(
                () -> assertTrue(view.errorMessage.contains("Conflicto al actualizar")),
                () -> assertFalse(view.closedDialog));
    }

    // ------------------------------------------------------------------
    // Baja lógica (D-035)
    // ------------------------------------------------------------------

    @Test
    @DisplayName("La baja lógica pide confirmación y envía active=false por PUT (D-035)")
    void deactivateSendsActiveFalseAfterConfirmation() {
        controller.init();

        controller.handleDeactivateRequest(torax);

        assertAll(
                () -> assertSame(torax, view.promptedDeactivation),
                () -> assertNotNull(view.confirmDeactivationAction),
                () -> assertEquals(0, apiClient.updateCallCount));

        view.confirmDeactivationAction.run();

        assertAll(
                () -> assertEquals(1, apiClient.updateCallCount),
                () -> assertEquals(Long.valueOf(1L), apiClient.lastUpdatedId),
                () -> assertFalse(apiClient.lastUpdateRequest.active()),
                () -> assertEquals("Tórax", apiClient.lastUpdateRequest.name()),
                () -> assertEquals("Radiografía convencional", apiClient.lastUpdateRequest.type()),
                () -> assertEquals(15, apiClient.lastUpdateRequest.estimatedDuration().intValue()),
                () -> assertTrue(view.successMessage.contains("desactivado")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("casosDeBajaRechazada")
    @DisplayName("La baja rechaza selecciones no válidas sin llamar a la API")
    void deactivateRejectsInvalidRequests(String caseName, ProcedureModel procedure,
                                          String expectedMessage, boolean warning) {
        controller.init();

        controller.handleDeactivateRequest(procedure);

        String message = warning ? view.warningMessage : view.errorMessage;
        assertAll(
                () -> assertNotNull(message),
                () -> assertTrue(message.contains(expectedMessage)),
                () -> assertNull(view.promptedDeactivation),
                () -> assertEquals(0, apiClient.updateCallCount));
    }

    @Test
    @DisplayName("La baja sin sesión activa pide reautenticarse y no llama a la API")
    void deactivateWithoutSessionShowsLoginError() {
        controller.init();
        tokenStore.clear();

        controller.handleDeactivateRequest(torax);
        view.confirmDeactivationAction.run();

        assertAll(
                () -> assertTrue(view.errorMessage.contains("No hay una sesión activa")),
                () -> assertEquals(0, apiClient.updateCallCount));
    }

    @Test
    @DisplayName("Un error de la API al dar de baja se muestra al usuario")
    void deactivateApiErrorShowsMessage() {
        controller.init();
        apiClient.exceptionToThrow = new ProcedureApiException(
                ProcedureApiException.Kind.SERVER_ERROR, 500, "Fallo interno");

        controller.handleDeactivateRequest(torax);
        view.confirmDeactivationAction.run();

        assertTrue(view.errorMessage.contains("Error interno del servidor"));
    }

    @Test
    @DisplayName("Los roles no ADMIN no pueden crear, editar ni dar de baja")
    void readOnlyRoleCannotModifyCatalog() {
        useRole("DOCTOR");

        controller.handleCreateProcedureSubmit(createRequest("RM lumbar", "Resonancia", 40, ""));
        String createError = view.errorMessage;
        view.errorMessage = null;

        controller.handleUpdateProcedureSubmit(2L,
                updateRequest("TAC", "Tomografía", 30, ""));
        String updateError = view.errorMessage;
        view.errorMessage = null;

        controller.handleDeactivateRequest(torax);
        String deactivateError = view.errorMessage;

        assertAll(
                () -> assertTrue(createError.contains("no permite modificar")),
                () -> assertTrue(updateError.contains("no permite modificar")),
                () -> assertTrue(deactivateError.contains("no permite modificar")),
                () -> assertEquals(0, apiClient.createCallCount),
                () -> assertEquals(0, apiClient.updateCallCount),
                () -> assertNull(view.promptedDeactivation));
    }

    // ------------------------------------------------------------------
    // Errores de la API
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Error 409 Conflict muestra el mensaje del servidor y mantiene abierto el formulario")
    void conflictErrorKeepsFormOpen() {
        controller.init();
        apiClient.exceptionToThrow = new ProcedureApiException(
                ProcedureApiException.Kind.CONFLICT, 409,
                "Ya existe un tipo de prueba con esa denominación y modalidad");

        controller.handleCreateProcedureSubmit(
                createRequest("Tórax", "Radiografía convencional", 15, ""));

        assertAll(
                () -> assertTrue(view.errorMessage.contains("Ya existe")),
                () -> assertFalse(view.closedDialog));
    }

    @Test
    @DisplayName("Error 403 Forbidden activa el modo solo lectura")
    void forbiddenErrorSwitchesToReadOnly() {
        controller.init();
        apiClient.exceptionToThrow = new ProcedureApiException(
                ProcedureApiException.Kind.FORBIDDEN, 403, "Acceso denegado");

        controller.loadProcedures(ProcedureFilter.empty());

        assertAll(
                () -> assertTrue(view.readOnly),
                () -> assertTrue(view.errorMessage.contains("Administrador")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("casosDeErrorDeApi")
    @DisplayName("Los errores de la API se traducen a mensajes comprensibles")
    void apiErrorsAreMapped(String caseName,
                            ProcedureApiException exception,
                            String expectedMessage) {
        controller.init();
        apiClient.exceptionToThrow = exception;

        controller.loadProcedures(ProcedureFilter.empty());

        assertAll(
                () -> assertNotNull(view.errorMessage),
                () -> assertTrue(view.errorMessage.contains(expectedMessage)));
    }

    @Test
    @DisplayName("Una excepción inesperada al cargar se comunica al usuario")
    void unexpectedRuntimeExceptionOnLoadIsReported() {
        apiClient.runtimeException = new IllegalStateException("fallo inesperado");

        controller.loadProcedures(ProcedureFilter.empty());

        assertAll(
                () -> assertTrue(view.errorMessage.contains("Error inesperado")),
                () -> assertTrue(view.errorMessage.contains("fallo inesperado")));
    }

    @Test
    @DisplayName("Una excepción inesperada al crear se comunica al usuario")
    void unexpectedRuntimeExceptionOnCreateIsReported() {
        apiClient.runtimeException = new IllegalStateException("fallo al crear");

        controller.handleCreateProcedureSubmit(createRequest("RM", "Resonancia", 30, ""));

        assertTrue(view.errorMessage.contains("Error inesperado al crear"));
    }

    @Test
    @DisplayName("Una excepción inesperada al actualizar se comunica al usuario")
    void unexpectedRuntimeExceptionOnUpdateIsReported() {
        apiClient.runtimeException = new IllegalStateException("fallo al actualizar");

        controller.handleUpdateProcedureSubmit(2L,
                updateRequest("TAC", "Tomografía", 30, ""));

        assertTrue(view.errorMessage.contains("Error inesperado al actualizar"));
    }

    @Test
    @DisplayName("Una excepción inesperada al desactivar se comunica al usuario")
    void unexpectedRuntimeExceptionOnDeactivateIsReported() {
        apiClient.runtimeException = new IllegalStateException("fallo al desactivar");
        controller.init();

        controller.handleDeactivateRequest(torax);
        view.confirmDeactivationAction.run();

        assertTrue(view.errorMessage.contains("Error inesperado al desactivar"));
    }

    @Test
    @DisplayName("El filtro de modalidad se aplica en cliente tras la respuesta del servidor (D-037)")
    void modalityFilterIsAppliedClientSide() {
        controller.init();

        view.filterHandler.accept(new ProcedureFilter("", "Tomografía", null));

        assertAll(
                () -> assertEquals("Tomografía", apiClient.lastFilter.modality()),
                () -> assertEquals(1, view.displayedProcedures.size()),
                () -> assertEquals("TAC craneal", view.displayedProcedures.get(0).name()));
    }

    @Test
    @DisplayName("applyClientFilters combina nombre, modalidad y estado")
    void applyClientFiltersCombinesCriteria() {
        List<ProcedureModel> source = List.of(torax, tac);

        List<ProcedureModel> result = controller.applyClientFilters(
                source, new ProcedureFilter("tór", "radiografía convencional", true));

        assertAll(
                () -> assertEquals(1, result.size()),
                () -> assertEquals("Tórax", result.get(0).name()),
                () -> assertTrue(controller.applyClientFilters(null, ProcedureFilter.empty()).isEmpty()),
                () -> assertEquals(2, controller.applyClientFilters(source, null).size()));
    }

    @Test
    @DisplayName("El nombre se compara por subcadena e insensible a mayúsculas")
    void nameFilterIsSubstringAndCaseInsensitive() {
        List<ProcedureModel> source = List.of(torax, tac);

        assertAll(
                () -> assertEquals(1, controller.applyClientFilters(
                        source, new ProcedureFilter("TAC", "", null)).size()),
                () -> assertEquals(1, controller.applyClientFilters(
                        source, new ProcedureFilter("craneal", "", null)).size()),
                () -> assertTrue(controller.applyClientFilters(
                        source, new ProcedureFilter("RM", "", null)).isEmpty()));
    }

    @Test
    @DisplayName("La modalidad se compara de forma exacta e insensible a mayúsculas")
    void modalityFilterIsExactAndCaseInsensitive() {
        List<ProcedureModel> source = List.of(torax, tac);

        assertAll(
                () -> assertEquals(1, controller.applyClientFilters(
                        source, new ProcedureFilter("", "tomografía", null)).size()),
                () -> assertTrue(controller.applyClientFilters(
                        source, new ProcedureFilter("", "Tomograf", null)).isEmpty()));
    }

    @Test
    @DisplayName("Una carga con filtro nulo usa los criterios vacíos")
    void loadWithNullFilterUsesEmptyCriteria() {
        controller.init();
        apiClient.lastFilter = null;

        controller.loadProcedures(null);

        assertAll(
                () -> assertNotNull(apiClient.lastFilter),
                () -> assertEquals("", apiClient.lastFilter.name()),
                () -> assertEquals("", apiClient.lastFilter.modality()),
                () -> assertNull(apiClient.lastFilter.active()));
    }

    @Test
    @DisplayName("collectModalities devuelve modalidades distintas y ordenadas (D-038)")
    void collectModalitiesReturnsDistinctSortedNames() {
        ProcedureModel blankModality = new ProcedureModel(
                3L, "Prueba", "   ", 10, "", false, false, true);

        assertAll(
                () -> assertEquals(List.of("Radiografía convencional", "Tomografía"),
                        controller.collectModalities(List.of(torax, tac, torax))),
                () -> assertEquals(List.of("Radiografía convencional", "Tomografía"),
                        controller.collectModalities(Arrays.asList(torax, null, blankModality, tac))),
                () -> assertTrue(controller.collectModalities(null).isEmpty()));
    }

    @Test
    @DisplayName("mergeModalities une las conocidas con las nuevas sin duplicados (D-038)")
    void mergeModalitiesKeepsKnownAndAddsNew() {
        assertAll(
                () -> assertEquals(List.of("Ecografía", "Radiografía convencional", "Tomografía"),
                        controller.mergeModalities(List.of("Radiografía convencional"),
                                List.of("Tomografía", "Ecografía"))),
                () -> assertTrue(controller.mergeModalities(null, null).isEmpty()),
                () -> assertEquals(List.of("Tomografía"),
                        controller.mergeModalities(List.of("Tomografía"), null)),
                () -> assertEquals(List.of("Radiografía", "Tomografía"),
                        controller.mergeModalities(Arrays.asList("Radiografía", null, " "),
                                List.of("Tomografía"))));
    }

    @Test
    @DisplayName("init registra los manejadores de eventos y el refresco vuelve a consultar la API")
    void viewEventsAreWiredAndRefreshReloads() {
        controller.init();
        int callsAfterInit = apiClient.listCallCount;

        assertAll(
                () -> assertNotNull(view.refreshHandler),
                () -> assertNotNull(view.createHandler),
                () -> assertNotNull(view.editHandler),
                () -> assertNotNull(view.deactivateHandler),
                () -> assertNotNull(view.filterHandler),
                () -> assertNotNull(view.saveNewHandler),
                () -> assertNotNull(view.saveUpdateHandler));

        view.refreshHandler.run();

        assertEquals(callsAfterInit + 1, apiClient.listCallCount);
    }

    @Test
    @DisplayName("Los formularios de alta y edición se abren con las modalidades conocidas")
    void dialogsOpenWithKnownModalities() {
        controller.init();

        view.createHandler.run();
        view.editHandler.accept(tac);

        assertAll(
                () -> assertTrue(view.openedCreateDialog),
                () -> assertSame(tac, view.openedEditProcedure),
                () -> assertEquals(List.of("Radiografía convencional", "Tomografía"),
                        view.openedModalities));
    }

    @Test
    @DisplayName("La edición sin selección avisa y no abre el formulario")
    void editWithoutSelectionWarns() {
        controller.init();

        view.editHandler.accept(null);

        assertAll(
                () -> assertTrue(view.warningMessage.contains("Seleccione")),
                () -> assertNull(view.openedEditProcedure));
    }

    @Test
    @DisplayName("Los roles de solo lectura no pueden abrir los formularios de alta ni edición")
    void readOnlyHandlersDoNotOpenDialogs() {
        useRole("ADMISSION");

        view.createHandler.run();
        String createError = view.errorMessage;
        view.errorMessage = null;

        view.editHandler.accept(tac);

        assertAll(
                () -> assertTrue(createError.contains("no permite modificar")),
                () -> assertFalse(view.openedCreateDialog),
                () -> assertTrue(view.errorMessage.contains("no permite modificar")),
                () -> assertNull(view.openedEditProcedure));
    }
}
