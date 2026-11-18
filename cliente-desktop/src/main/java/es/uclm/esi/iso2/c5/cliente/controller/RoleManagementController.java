package es.uclm.esi.iso2.c5.cliente.controller;

import es.uclm.esi.iso2.c5.cliente.model.AssignRoleRequest;
import es.uclm.esi.iso2.c5.cliente.model.AssignRoleResponse;
import es.uclm.esi.iso2.c5.cliente.model.PermissionModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.RoleModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleTableModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleUpdateRequest;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import es.uclm.esi.iso2.c5.cliente.net.RoleApiClient;
import es.uclm.esi.iso2.c5.cliente.net.RoleApiException;
import es.uclm.esi.iso2.c5.cliente.security.TokenStore;
import es.uclm.esi.iso2.c5.cliente.ui.RoleManagementView;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/**
 * Controlador de gestión de roles y permisos (RBAC) para el cliente de escritorio.
 *
 * Coordina las llamadas al backend, valida las reglas de negocio antes de la
 * comunicación HTTP y actualiza la vista de forma reactiva y asíncrona.
 */
public class RoleManagementController {

    private static final Pattern ROLE_NAME_PATTERN = Pattern.compile("^ROLE_[A-Z0-9_]+$");

    private final RoleManagementView view;
    private final RoleApiClient apiClient;
    private final TokenStore tokenStore;
    private final Executor asyncExecutor;
    private final Executor uiExecutor;

    private List<PermissionModel> cachedPermissions = new ArrayList<>();
    private List<RoleModel> cachedRoles = new ArrayList<>();

    public RoleManagementController(RoleManagementView view,
                                    RoleApiClient apiClient,
                                    TokenStore tokenStore) {
        this(view, apiClient, tokenStore,
                Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "role-controller-worker");
                    t.setDaemon(true);
                    return t;
                }),
                SwingUtilities::invokeLater);
    }

    public RoleManagementController(RoleManagementView view,
                                    RoleApiClient apiClient,
                                    TokenStore tokenStore,
                                    Executor asyncExecutor,
                                    Executor uiExecutor) {
        this.view = Objects.requireNonNull(view, "view");
        this.apiClient = Objects.requireNonNull(apiClient, "apiClient");
        this.tokenStore = Objects.requireNonNull(tokenStore, "tokenStore");
        this.asyncExecutor = Objects.requireNonNull(asyncExecutor, "asyncExecutor");
        this.uiExecutor = Objects.requireNonNull(uiExecutor, "uiExecutor");
    }

    public void init() {
        bindEvents();
        view.render();
        loadCatalogData();
    }

    private void bindEvents() {
        view.onRefreshRequested(this::loadCatalogData);
        view.onCreateRequested(this::handleOpenCreateDialog);
        view.onEditRequested(this::handleOpenEditDialog);
        view.onDeleteRequested(this::handleDeleteRoleRequest);
        view.onAssignRoleRequested(this::handleOpenAssignDialog);
        view.onSaveNewRole(this::handleCreateRoleSubmit);
        view.onSaveUpdatedRole(this::handleUpdateRoleSubmit);
        view.onAssignRoleSubmit(this::handleAssignRoleSubmit);
    }

    public void loadCatalogData() {
        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                List<PermissionModel> permissions = apiClient.listPermissions(token);
                List<RoleModel> roles = apiClient.listRoles(null, token);

                uiExecutor.execute(() -> {
                    this.cachedPermissions = permissions != null ? permissions : new ArrayList<>();
                    this.cachedRoles = roles != null ? roles : new ArrayList<>();
                    view.setAvailablePermissions(this.cachedPermissions);
                    view.displayRoles(this.cachedRoles);
                    view.setLoading(false);
                });
            } catch (RoleApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showErrorMessage("Error inesperado al cargar el catálogo de roles: " + ex.getMessage());
                });
            }
        });
    }

    private void handleOpenCreateDialog() {
        if (cachedPermissions.isEmpty()) {
            loadCatalogData();
        }
        view.openCreateRoleDialog(cachedPermissions);
    }

    private void handleOpenEditDialog(RoleModel role) {
        if (role == null) {
            view.showWarningMessage("Seleccione un rol primero.");
            return;
        }
        if (cachedPermissions.isEmpty()) {
            loadCatalogData();
        }
        view.openEditRoleDialog(role, cachedPermissions);
    }

    private void handleOpenAssignDialog(RoleModel role) {
        if (role == null) {
            view.showWarningMessage("Seleccione un rol primero.");
            return;
        }
        view.openAssignRoleDialog(role);
    }

    public void handleCreateRoleSubmit(RoleCreateRequest request) {
        String validationError = validateCreateRequest(request);
        if (validationError != null) {
            view.showErrorMessage(validationError);
            return;
        }

        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                RoleModel created = apiClient.createRole(request, token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.closeRoleDialog();
                    view.showSuccessMessage("Rol '" + created.name() + "' creado correctamente.");
                    loadCatalogData();
                });
            } catch (RoleApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showErrorMessage("Error inesperado al crear el rol: " + ex.getMessage());
                });
            }
        });
    }

    public void handleUpdateRoleSubmit(Long roleId, RoleUpdateRequest request) {
        if (roleId == null) {
            view.showErrorMessage("Identificador de rol no válido.");
            return;
        }

        String validationError = validateUpdateRequest(request);
        if (validationError != null) {
            view.showErrorMessage(validationError);
            return;
        }

        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                RoleModel updated = apiClient.updateRole(roleId, request, token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.closeRoleDialog();
                    view.showSuccessMessage("Rol '" + updated.name() + "' actualizado correctamente.");
                    loadCatalogData();
                });
            } catch (RoleApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showErrorMessage("Error inesperado al actualizar el rol: " + ex.getMessage());
                });
            }
        });
    }

    public void handleDeleteRoleRequest(RoleModel role) {
        if (role == null) {
            view.showWarningMessage("Seleccione un rol primero.");
            return;
        }

        if (role.isProtected() || "ROLE_ADMIN".equalsIgnoreCase(role.name())) {
            view.showErrorMessage("No está permitido eliminar un rol protegido del sistema (" + role.name() + ").");
            return;
        }

        view.promptDeleteConfirmation(role, () -> executeDeleteRole(role));
    }

    private void executeDeleteRole(RoleModel role) {
        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                apiClient.deleteRole(role.id(), token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showSuccessMessage("Rol '" + role.name() + "' eliminado correctamente.");
                    loadCatalogData();
                });
            } catch (RoleApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showErrorMessage("Error inesperado al eliminar el rol: " + ex.getMessage());
                });
            }
        });
    }

    public void handleAssignRoleSubmit(Long userId, Long roleId) {
        if (userId == null || userId <= 0) {
            view.showErrorMessage("Debe indicar un identificador de usuario válido.");
            return;
        }
        if (roleId == null || roleId <= 0) {
            view.showErrorMessage("Debe seleccionar un rol para asignar.");
            return;
        }

        String token = requireSessionToken();
        if (token == null) {
            return;
        }

        view.setLoading(true);
        asyncExecutor.execute(() -> {
            try {
                AssignRoleResponse response = apiClient.assignRoleToUser(userId, new AssignRoleRequest(roleId), token);
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showSuccessMessage(response != null && response.message() != null
                            ? response.message()
                            : "Rol asignado correctamente al usuario #" + userId);
                });
            } catch (RoleApiException ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    handleApiError(ex);
                });
            } catch (Exception ex) {
                uiExecutor.execute(() -> {
                    view.setLoading(false);
                    view.showErrorMessage("Error inesperado al asignar el rol: " + ex.getMessage());
                });
            }
        });
    }

    // Validaciones de lógica cliente (MINIMAX)
    String validateCreateRequest(RoleCreateRequest request) {
        if (request == null) {
            return "La información del rol es obligatoria.";
        }
        String name = request.name() != null ? request.name().trim() : "";
        if (name.isEmpty()) {
            return "El nombre del rol es obligatorio.";
        }
        if (name.length() < 3 || name.length() > 50) {
            return "El nombre del rol debe tener entre 3 y 50 caracteres.";
        }
        if (!ROLE_NAME_PATTERN.matcher(name).matches()) {
            return "El nombre debe comenzar por 'ROLE_' seguido de letras mayúsculas, números o guiones bajos.";
        }

        if (request.description() != null && request.description().length() > 255) {
            return "La descripción no puede superar los 255 caracteres.";
        }

        if (request.permissionIds() == null || request.permissionIds().isEmpty()) {
            return "Debe seleccionar al menos un permiso para el rol.";
        }

        return null;
    }

    String validateUpdateRequest(RoleUpdateRequest request) {
        if (request == null) {
            return "La información de actualización es obligatoria.";
        }
        if (request.description() != null && request.description().length() > 255) {
            return "La descripción no puede superar los 255 caracteres.";
        }
        if (request.permissionIds() == null || request.permissionIds().isEmpty()) {
            return "Debe seleccionar al menos un permiso para el rol.";
        }
        return null;
    }

    private void handleApiError(RoleApiException ex) {
        String msg = ex.getMessage();
        switch (ex.kind()) {
            case VALIDATION_ERROR -> view.showErrorMessage(msg != null ? msg : "Datos de rol no válidos (HTTP 400).");
            case UNAUTHORIZED -> view.showErrorMessage("Sesión no válida o expirada. Por favor, vuelva a iniciar sesión.");
            case FORBIDDEN -> view.showErrorMessage("Acceso denegado: Se requieren privilegios de Administrador para gestionar roles.");
            case NOT_FOUND -> view.showErrorMessage(msg != null ? msg : "El rol o permiso no existe en el servidor.");
            case CONFLICT -> view.showErrorMessage(msg != null ? msg : "Conflicto: El nombre de rol ya existe o tiene usuarios asignados.");
            case SERVER_ERROR -> view.showErrorMessage("Error interno del servidor. Inténtelo más tarde.");
            case CONNECTIVITY_ERROR -> view.showErrorMessage("No se pudo conectar con el servidor: " + msg);
            default -> view.showErrorMessage("Error en la operación (" + ex.statusCode() + "): " + msg);
        }
    }

    private String requireSessionToken() {
        Optional<SessionToken> session = tokenStore.load();
        if (session.isEmpty() || session.get().token() == null || session.get().token().isBlank()) {
            view.showErrorMessage("No hay una sesión activa con token JWT. Inicie sesión de nuevo.");
            return null;
        }
        return session.get().token();
    }
}
