package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.AssignRoleRequest;
import es.uclm.esi.iso2.c5.cliente.model.AssignRoleResponse;
import es.uclm.esi.iso2.c5.cliente.model.PermissionModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.RoleModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleTableModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleUpdateRequest;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.model.UserRole;
import es.uclm.esi.iso2.c5.cliente.net.RoleApiClient;
import es.uclm.esi.iso2.c5.cliente.net.RoleApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.RoleManagementView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleManagementControllerTest {

    private static final String VALID_TOKEN = "jwt.admin.token.test";

    private FakeRoleManagementView view;
    private InMemoryTokenStore tokenStore;
    private MockRoleApiClient apiClient;
    private RoleManagementController controller;

    private RoleModel adminRole;
    private RoleModel doctorRole;
    private PermissionModel perm1;

    @BeforeEach
    void setUp() {
        view = new FakeRoleManagementView();
        tokenStore = new InMemoryTokenStore();
        tokenStore.save(new SessionToken(
                VALID_TOKEN,
                "ADMIN",
                "Administrador General",
                Instant.now().getEpochSecond(),
                Instant.now().plusSeconds(3600).getEpochSecond()));

        perm1 = new PermissionModel(1L, "ROLES_GESTION", "Gestión de roles", "SISTEMA");
        adminRole = new RoleModel(1L, "ROLE_ADMIN", "Administrador del sistema", true, true, List.of(perm1));
        doctorRole = new RoleModel(2L, "ROLE_MEDICO", "Facultativo", true, false, List.of(perm1));

        apiClient = new MockRoleApiClient();
        apiClient.permissionsToReturn = List.of(perm1);
        apiClient.rolesToReturn = new ArrayList<>(List.of(adminRole, doctorRole));

        controller = new RoleManagementController(view, apiClient, tokenStore, Runnable::run, Runnable::run);
    }

    @Test
    @DisplayName("init renderiza la vista y carga el catálogo inicial de permisos y roles")
    void initRendersAndLoadsCatalog() {
        controller.init();

        assertTrue(view.rendered);
        assertFalse(view.loading);
        assertEquals(2, view.displayedRoles.size());
        assertEquals(1, view.availablePermissions.size());
        assertEquals(1, apiClient.listPermissionsCallCount);
        assertEquals(1, apiClient.listRolesCallCount);
    }

    @Test
    @DisplayName("CE1 (Válida): Creación exitosa de rol con nombre ROLE_*, descripción y permisos")
    void ce1CreateRoleSuccess() {
        controller.init();

        RoleModel createdRole = new RoleModel(5L, "ROLE_TECNICO_SALA", "Técnico de sala", true, false, List.of(perm1));
        apiClient.roleToReturnOnCreate = createdRole;

        RoleCreateRequest request = new RoleCreateRequest("ROLE_TECNICO_SALA", "Técnico de sala", List.of(1L));
        controller.handleCreateRoleSubmit(request);

        assertNotNull(apiClient.lastCreateRequest);
        assertEquals("ROLE_TECNICO_SALA", apiClient.lastCreateRequest.name());
        assertTrue(view.closedRoleDialog);
        assertNotNull(view.successMessage);
        assertTrue(view.successMessage.contains("ROLE_TECNICO_SALA"));
        assertNull(view.errorMessage);
    }

    @Test
    @DisplayName("CE2 (Inválida): Creación rechazada por nombre vacío o menor a 3 caracteres")
    void ce2CreateRoleInvalidName() {
        controller.init();

        // Caso nombre vacío
        controller.handleCreateRoleSubmit(new RoleCreateRequest("", "Descripción", List.of(1L)));
        assertTrue(view.errorMessage.contains("obligatorio"));
        assertNull(apiClient.lastCreateRequest);

        // Caso nombre menor a 3 caracteres
        controller.handleCreateRoleSubmit(new RoleCreateRequest("RO", "Descripción", List.of(1L)));
        assertTrue(view.errorMessage.contains("entre 3 y 50 caracteres"));
        assertNull(apiClient.lastCreateRequest);

        // Caso formato no cumple ROLE_*
        controller.handleCreateRoleSubmit(new RoleCreateRequest("role_admin", "Descripción", List.of(1L)));
        assertTrue(view.errorMessage.contains("ROLE_"));
        assertNull(apiClient.lastCreateRequest);
    }

    @Test
    @DisplayName("CE3 (Inválida): Creación rechazada si no se marca ningún permiso")
    void ce3CreateRoleNoPermissionsSelected() {
        controller.init();

        RoleCreateRequest request = new RoleCreateRequest("ROLE_OPERADOR", "Descripción", Collections.emptyList());
        controller.handleCreateRoleSubmit(request);

        assertTrue(view.errorMessage.contains("al menos un permiso"));
        assertNull(apiClient.lastCreateRequest);
    }

    @Test
    @DisplayName("CE4 (Inválida): Creación rechazada si la descripción supera 255 caracteres")
    void ce4CreateRoleDescriptionTooLong() {
        controller.init();

        String longDesc = "a".repeat(256);
        RoleCreateRequest request = new RoleCreateRequest("ROLE_OPERADOR", longDesc, List.of(1L));
        controller.handleCreateRoleSubmit(request);

        assertTrue(view.errorMessage.contains("255 caracteres"));
        assertNull(apiClient.lastCreateRequest);
    }

    @Test
    @DisplayName("CE5 (Válida): Edición exitosa de rol estándar")
    void ce5UpdateRoleSuccess() {
        controller.init();

        RoleModel updated = new RoleModel(2L, "ROLE_MEDICO", "Descripción actualizada", true, false, List.of(perm1));
        apiClient.roleToReturnOnUpdate = updated;

        RoleUpdateRequest updateReq = new RoleUpdateRequest("Descripción actualizada", true, List.of(1L));
        controller.handleUpdateRoleSubmit(2L, updateReq);

        assertNotNull(apiClient.lastUpdateRequest);
        assertEquals("Descripción actualizada", apiClient.lastUpdateRequest.description());
        assertTrue(view.closedRoleDialog);
        assertNotNull(view.successMessage);
    }

    @Test
    @DisplayName("CE6 (Válida - Protegido): Intento de eliminación de ROLE_ADMIN bloqueado en cliente")
    void ce6DeleteProtectedRoleBlockedInClient() {
        controller.init();

        controller.handleDeleteRoleRequest(adminRole);

        assertTrue(view.errorMessage.contains("rol protegido del sistema"));
        assertNull(view.promptedDeleteRole);
        assertEquals(0, apiClient.deleteRoleCallCount);
    }

    @Test
    @DisplayName("Eliminación exitosa de rol no protegido tras confirmación")
    void deleteStandardRoleAfterConfirmation() {
        controller.init();

        controller.handleDeleteRoleRequest(doctorRole);

        assertNotNull(view.promptedDeleteRole);
        assertSame(doctorRole, view.promptedDeleteRole);

        // Simulamos confirmación del usuario en el diálogo
        view.confirmDeleteAction.run();

        assertEquals(1, apiClient.deleteRoleCallCount);
        assertEquals(2L, apiClient.lastDeletedRoleId);
        assertNotNull(view.successMessage);
        assertTrue(view.successMessage.contains("eliminado correctamente"));
    }

    @Test
    @DisplayName("CE7 (Inválida): Acciones de edición o borrado con rol nulo muestran aviso informativo")
    void ce7NullRoleActionsShowWarning() {
        controller.init();

        controller.handleDeleteRoleRequest(null);
        assertTrue(view.warningMessage.contains("Seleccione un rol"));

        view.warningMessage = null;
        if (view.editHandler != null) {
            view.editHandler.accept(null);
            assertTrue(view.warningMessage.contains("Seleccione un rol"));
        }
    }

    @Test
    @DisplayName("CE8 (Válida): Asignación correcta de rol a usuario")
    void ce8AssignRoleSuccess() {
        controller.init();

        apiClient.assignResponseToReturn = new AssignRoleResponse(14L, "dr.garcia", 2L, "ROLE_MEDICO", "Asignado con éxito");

        controller.handleAssignRoleSubmit(14L, 2L);

        assertEquals(14L, apiClient.lastAssignedUserId);
        assertEquals(2L, apiClient.lastAssignedRoleId);
        assertTrue(view.successMessage.contains("Asignado con éxito"));
    }

    @Test
    @DisplayName("CE9 (Inválida): Asignación rechazada si userId o roleId son nulos o inválidos")
    void ce9AssignRoleInvalidInputs() {
        controller.init();

        controller.handleAssignRoleSubmit(null, 2L);
        assertTrue(view.errorMessage.contains("identificador de usuario válido"));

        controller.handleAssignRoleSubmit(0L, 2L);
        assertTrue(view.errorMessage.contains("identificador de usuario válido"));

        controller.handleAssignRoleSubmit(14L, null);
        assertTrue(view.errorMessage.contains("seleccionar un rol"));
    }

    @Test
    @DisplayName("Error 409 Conflict de backend muestra mensaje del servidor sin cerrar diálogo")
    void handle409ConflictFromApi() {
        controller.init();

        apiClient.exceptionToThrow = new RoleApiException(RoleApiException.Kind.CONFLICT, 409, "Ya existe un rol con el nombre ROLE_MEDICO");

        RoleCreateRequest req = new RoleCreateRequest("ROLE_MEDICO", "Facultativo", List.of(1L));
        controller.handleCreateRoleSubmit(req);

        assertNotNull(view.errorMessage);
        assertTrue(view.errorMessage.contains("Ya existe un rol con el nombre ROLE_MEDICO"));
        assertFalse(view.closedRoleDialog);
    }

    @Test
    @DisplayName("Error 403 Forbidden muestra alerta de privilegios administrativos")
    void handle403ForbiddenFromApi() {
        controller.init();

        apiClient.exceptionToThrow = new RoleApiException(RoleApiException.Kind.FORBIDDEN, 403, "Acceso denegado");
        controller.loadCatalogData();

        assertNotNull(view.errorMessage);
        assertTrue(view.errorMessage.contains("privilegios de Administrador"));
    }

    @Test
    @DisplayName("Mapeo de errores NOT_FOUND, SERVER_ERROR y CONNECTIVITY_ERROR")
    void handleOtherApiErrors() {
        controller.init();

        apiClient.exceptionToThrow = new RoleApiException(RoleApiException.Kind.NOT_FOUND, 404, "No existe");
        controller.loadCatalogData();
        assertTrue(view.errorMessage.contains("No existe"));

        apiClient.exceptionToThrow = new RoleApiException(RoleApiException.Kind.SERVER_ERROR, 500, "Error 500");
        controller.loadCatalogData();
        assertTrue(view.errorMessage.contains("servidor"));

        apiClient.exceptionToThrow = new RoleApiException(RoleApiException.Kind.CONNECTIVITY_ERROR, "Fallo red");
        controller.loadCatalogData();
        assertTrue(view.errorMessage.contains("conectar"));
    }

    @Test
    @DisplayName("Disparo de eventos registrados en la vista")
    void testViewEventHandlers() {
        controller.init();

        assertNotNull(view.refreshHandler);
        view.refreshHandler.run();

        assertNotNull(view.createHandler);
        view.createHandler.run();
        assertTrue(view.openedCreateDialog);

        assertNotNull(view.editHandler);
        view.editHandler.accept(doctorRole);
        assertSame(doctorRole, view.openedEditRole);

        assertNotNull(view.assignRoleHandler);
        view.assignRoleHandler.accept(doctorRole);
        assertSame(doctorRole, view.openedAssignRole);

        // Submit handlers
        assertNotNull(view.saveNewHandler);
        view.saveNewHandler.accept(new RoleCreateRequest("ROLE_PRUEBA", "Desc", List.of(1L)));

        assertNotNull(view.saveUpdateHandler);
        view.saveUpdateHandler.accept(2L, new RoleUpdateRequest("Desc", true, List.of(1L)));

        assertNotNull(view.assignRoleSubmitHandler);
        view.assignRoleSubmitHandler.accept(14L, 2L);
    }

    @Test
    @DisplayName("Excepciones no controladas en llamadas asíncronas")
    void testUnexpectedRuntimeExceptions() {
        controller.init();

        RoleApiClient brokenClient = new MockRoleApiClient() {
            @Override
            public List<RoleModel> listRoles(Boolean active, String token) {
                throw new RuntimeException("fallo inesperado");
            }
        };

        RoleManagementController brokenController = new RoleManagementController(view, brokenClient, tokenStore, Runnable::run, Runnable::run);
        brokenController.loadCatalogData();

        assertTrue(view.errorMessage.contains("Error inesperado"));
    }

    @Test
    @DisplayName("Constructor por defecto de RoleManagementController")
    void testDefaultConstructor() {
        RoleManagementController defaultCtrl = new RoleManagementController(view, apiClient, tokenStore);
        assertNotNull(defaultCtrl);
    }

    @Test
    @DisplayName("Sin sesión activa muestra mensaje de reautenticación")
    void noSessionShowsLoginWarning() {
        tokenStore.clear();

        controller.loadCatalogData();

        assertTrue(view.errorMessage.contains("No hay una sesión activa"));
        assertEquals(0, apiClient.listRolesCallCount);
    }

    // Clases Fake / Mock auxiliares
    private static final class FakeRoleManagementView implements RoleManagementView {

        private boolean rendered;
        private boolean loading;
        private List<RoleModel> displayedRoles = new ArrayList<>();
        private List<PermissionModel> availablePermissions = new ArrayList<>();
        private String successMessage;
        private String errorMessage;
        private String warningMessage;

        private RoleModel promptedDeleteRole;
        private Runnable confirmDeleteAction;

        private boolean closedRoleDialog;
        private RoleModel openedEditRole;
        private boolean openedCreateDialog;
        private RoleModel openedAssignRole;

        private Runnable refreshHandler;
        private Runnable createHandler;
        private Consumer<RoleModel> editHandler;
        private Consumer<RoleModel> deleteHandler;
        private Consumer<RoleModel> assignRoleHandler;
        private Consumer<RoleTableModel.StatusFilter> filterHandler;
        private Consumer<RoleCreateRequest> saveNewHandler;
        private BiConsumer<Long, RoleUpdateRequest> saveUpdateHandler;
        private BiConsumer<Long, Long> assignRoleSubmitHandler;

        @Override
        public void render() {
            rendered = true;
        }

        @Override
        public void displayRoles(List<RoleModel> roles) {
            this.displayedRoles = roles != null ? roles : new ArrayList<>();
        }

        @Override
        public void setAvailablePermissions(List<PermissionModel> permissions) {
            this.availablePermissions = permissions != null ? permissions : new ArrayList<>();
        }

        @Override
        public void setLoading(boolean loading) {
            this.loading = loading;
        }

        @Override
        public void showSuccessMessage(String message) {
            this.successMessage = message;
        }

        @Override
        public void showErrorMessage(String message) {
            this.errorMessage = message;
        }

        @Override
        public void showWarningMessage(String message) {
            this.warningMessage = message;
        }

        @Override
        public void promptDeleteConfirmation(RoleModel role, Runnable onConfirm) {
            this.promptedDeleteRole = role;
            this.confirmDeleteAction = onConfirm;
        }

        @Override
        public void openCreateRoleDialog(List<PermissionModel> permissions) {
            this.openedCreateDialog = true;
        }

        @Override
        public void openEditRoleDialog(RoleModel role, List<PermissionModel> permissions) {
            this.openedEditRole = role;
        }

        @Override
        public void openAssignRoleDialog(RoleModel role) {
            this.openedAssignRole = role;
        }

        @Override
        public void closeRoleDialog() {
            this.closedRoleDialog = true;
        }

        @Override
        public void onRefreshRequested(Runnable handler) { this.refreshHandler = handler; }
        @Override
        public void onCreateRequested(Runnable handler) { this.createHandler = handler; }
        @Override
        public void onEditRequested(Consumer<RoleModel> handler) { this.editHandler = handler; }
        @Override
        public void onDeleteRequested(Consumer<RoleModel> handler) { this.deleteHandler = handler; }
        @Override
        public void onAssignRoleRequested(Consumer<RoleModel> handler) { this.assignRoleHandler = handler; }
        @Override
        public void onFilterChanged(Consumer<RoleTableModel.StatusFilter> handler) { this.filterHandler = handler; }
        @Override
        public void onSaveNewRole(Consumer<RoleCreateRequest> handler) { this.saveNewHandler = handler; }
        @Override
        public void onSaveUpdatedRole(BiConsumer<Long, RoleUpdateRequest> handler) { this.saveUpdateHandler = handler; }
        @Override
        public void onAssignRoleSubmit(BiConsumer<Long, Long> handler) { this.assignRoleSubmitHandler = handler; }
    }

    private static class MockRoleApiClient implements RoleApiClient {

        private List<RoleModel> rolesToReturn = new ArrayList<>();
        private List<PermissionModel> permissionsToReturn = new ArrayList<>();
        private RoleModel roleToReturnOnCreate;
        private RoleModel roleToReturnOnUpdate;
        private AssignRoleResponse assignResponseToReturn;

        private RoleApiException exceptionToThrow;

        private int listRolesCallCount;
        private int listPermissionsCallCount;
        private int deleteRoleCallCount;

        private RoleCreateRequest lastCreateRequest;
        private RoleUpdateRequest lastUpdateRequest;
        private Long lastDeletedRoleId;
        private Long lastAssignedUserId;
        private Long lastAssignedRoleId;

        @Override
        public List<RoleModel> listRoles(Boolean active, String token) throws RoleApiException {
            if (exceptionToThrow != null) throw exceptionToThrow;
            listRolesCallCount++;
            return rolesToReturn;
        }

        @Override
        public RoleModel getRoleById(Long id, String token) throws RoleApiException {
            if (exceptionToThrow != null) throw exceptionToThrow;
            return rolesToReturn.stream().filter(r -> id.equals(r.id())).findFirst().orElse(null);
        }

        @Override
        public RoleModel createRole(RoleCreateRequest request, String token) throws RoleApiException {
            if (exceptionToThrow != null) throw exceptionToThrow;
            this.lastCreateRequest = request;
            return roleToReturnOnCreate != null ? roleToReturnOnCreate : new RoleModel(10L, request.name(), request.description(), true, false, List.of());
        }

        @Override
        public RoleModel updateRole(Long id, RoleUpdateRequest request, String token) throws RoleApiException {
            if (exceptionToThrow != null) throw exceptionToThrow;
            this.lastUpdateRequest = request;
            return roleToReturnOnUpdate != null ? roleToReturnOnUpdate : new RoleModel(id, "ROLE_UPDATED", request.description(), request.active(), false, List.of());
        }

        @Override
        public void deleteRole(Long id, String token) throws RoleApiException {
            if (exceptionToThrow != null) throw exceptionToThrow;
            deleteRoleCallCount++;
            lastDeletedRoleId = id;
        }

        @Override
        public List<PermissionModel> listPermissions(String token) throws RoleApiException {
            if (exceptionToThrow != null) throw exceptionToThrow;
            listPermissionsCallCount++;
            return permissionsToReturn;
        }

        @Override
        public AssignRoleResponse assignRoleToUser(Long userId, AssignRoleRequest request, String token) throws RoleApiException {
            if (exceptionToThrow != null) throw exceptionToThrow;
            lastAssignedUserId = userId;
            lastAssignedRoleId = request.roleId();
            return assignResponseToReturn != null ? assignResponseToReturn : new AssignRoleResponse(userId, "user" + userId, request.roleId(), "ROLE_TEST", "OK");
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
