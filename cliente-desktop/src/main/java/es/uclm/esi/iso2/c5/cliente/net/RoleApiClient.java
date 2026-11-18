package es.uclm.esi.iso2.c5.cliente.net;

import es.uclm.esi.iso2.c5.cliente.model.AssignRoleRequest;
import es.uclm.esi.iso2.c5.cliente.model.AssignRoleResponse;
import es.uclm.esi.iso2.c5.cliente.model.PermissionModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleCreateRequest;
import es.uclm.esi.iso2.c5.cliente.model.RoleModel;
import es.uclm.esi.iso2.c5.cliente.model.RoleUpdateRequest;

import java.util.List;

/**
 * Contrato del cliente HTTP para las operaciones del módulo RBAC (CU-SYS-03).
 */
public interface RoleApiClient {

    /**
     * Lista los roles registrados en el catálogo.
     *
     * @param active si no es null, filtra por roles activos (true) o inactivos (false).
     * @param token  token JWT Bearer del usuario autenticado.
     * @return lista de roles.
     * @throws RoleApiException si la llamada falla.
     */
    List<RoleModel> listRoles(Boolean active, String token) throws RoleApiException;

    /**
     * Obtiene el detalle de un rol por su ID.
     */
    RoleModel getRoleById(Long id, String token) throws RoleApiException;

    /**
     * Da de alta un nuevo rol.
     */
    RoleModel createRole(RoleCreateRequest request, String token) throws RoleApiException;

    /**
     * Actualiza la descripción, estado y permisos de un rol existente.
     */
    RoleModel updateRole(Long id, RoleUpdateRequest request, String token) throws RoleApiException;

    /**
     * Elimina un rol existente por su ID.
     */
    void deleteRole(Long id, String token) throws RoleApiException;

    /**
     * Consulta el catálogo maestro de permisos del sistema.
     */
    List<PermissionModel> listPermissions(String token) throws RoleApiException;

    /**
     * Asigna un rol a un usuario del sistema.
     */
    AssignRoleResponse assignRoleToUser(Long userId, AssignRoleRequest request, String token) throws RoleApiException;
}
