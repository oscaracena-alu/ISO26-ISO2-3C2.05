package es.uclm.esi.iso2.c5.cliente.ui;

import es.uclm.esi.iso2.c5.cliente.model.PermissionModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.RoleModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleTableModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleUpdateRequest;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Interfaz Humble View para la pantalla de gestión de roles y permisos (RBAC).
 *
 * Desacopla la lógica de control Swing de la implementación gráfica para
 * permitir pruebas unitarias automáticas y deterministas sin EDT.
 */
public interface RoleManagementView {

    void render();

    void displayRoles(List<RoleModel> roles);

    void setAvailablePermissions(List<PermissionModel> permissions);

    void setLoading(boolean loading);

    void showSuccessMessage(String message);

    void showErrorMessage(String message);

    void showWarningMessage(String message);

    void promptDeleteConfirmation(RoleModel role, Runnable onConfirm);

    void openCreateRoleDialog(List<PermissionModel> permissions);

    void openEditRoleDialog(RoleModel role, List<PermissionModel> permissions);

    void openAssignRoleDialog(RoleModel role);

    void closeRoleDialog();

    // Eventos emitidos hacia el controlador
    void onRefreshRequested(Runnable handler);

    void onCreateRequested(Runnable handler);

    void onEditRequested(Consumer<RoleModel> handler);

    void onDeleteRequested(Consumer<RoleModel> handler);

    void onAssignRoleRequested(Consumer<RoleModel> handler);

    void onFilterChanged(Consumer<RoleTableModel.StatusFilter> handler);

    void onSaveNewRole(Consumer<RoleCreateRequest> handler);

    void onSaveUpdatedRole(BiConsumer<Long, RoleUpdateRequest> handler);

    void onAssignRoleSubmit(BiConsumer<Long, Long> handler);
}
