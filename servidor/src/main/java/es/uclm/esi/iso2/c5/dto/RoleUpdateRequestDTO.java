package es.uclm.esi.iso2.c5.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class RoleUpdateRequestDTO {

    @Size(max = 255, message = "La descripción no puede exceder los 255 caracteres")
    private String description;

    private Boolean active;

    @NotEmpty(message = "Debe asignar al menos un permiso al rol")
    private List<Long> permissionIds = new ArrayList<>();

    public RoleUpdateRequestDTO() {}

    public RoleUpdateRequestDTO(String description, Boolean active, List<Long> permissionIds) {
        this.description = description;
        this.active = active;
        this.permissionIds = permissionIds != null ? permissionIds : new ArrayList<>();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public List<Long> getPermissionIds() {
        return permissionIds;
    }

    public void setPermissionIds(List<Long> permissionIds) {
        this.permissionIds = permissionIds;
    }
}
