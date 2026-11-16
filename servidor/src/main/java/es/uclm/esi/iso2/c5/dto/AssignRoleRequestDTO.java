package es.uclm.esi.iso2.c5.dto;

import jakarta.validation.constraints.NotNull;

public class AssignRoleRequestDTO {

    @NotNull(message = "El identificador del rol es obligatorio")
    private Long roleId;

    public AssignRoleRequestDTO() {}

    public AssignRoleRequestDTO(Long roleId) {
        this.roleId = roleId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }
}
