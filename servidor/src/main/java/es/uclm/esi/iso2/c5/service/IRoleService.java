package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.PermissionResponseDTO;
import es.uclm.esi.iso2.c5.dto.RoleCreateRequestDTO;
import es.uclm.esi.iso2.c5.dto.RoleResponseDTO;
import es.uclm.esi.iso2.c5.dto.RoleUpdateRequestDTO;

import java.util.List;

public interface IRoleService {
    List<RoleResponseDTO> getAllRoles(Boolean active);
    RoleResponseDTO getRoleById(Long id);
    RoleResponseDTO createRole(RoleCreateRequestDTO dto);
    RoleResponseDTO updateRole(Long id, RoleUpdateRequestDTO dto);
    void deleteRole(Long id);
    List<PermissionResponseDTO> getAllPermissions();
    void assignRoleToUser(Long userId, Long roleId);
}
