package es.uclm.esi.iso2.c5.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class RoleCreateRequestDTO {

    @NotBlank(message = "El nombre del rol es obligatorio")
    @Size(min = 3, max = 50, message = "El nombre del rol debe tener entre 3 y 50 caracteres")
    @Pattern(regexp = "^ROLE_[A-Z0-9_]+$", message = "El nombre del rol debe seguir el formato ROLE_ seguido de mayúsculas, números o guiones bajos")
    private String name;

    @Size(max = 255, message = "La descripción no puede exceder los 255 caracteres")
    private String description;

    @NotEmpty(message = "Debe asignar al menos un permiso al rol")
    private List<Long> permissionIds = new ArrayList<>();

    public RoleCreateRequestDTO() {}

    public RoleCreateRequestDTO(String name, String description, List<Long> permissionIds) {
        this.name = name;
        this.description = description;
        this.permissionIds = permissionIds != null ? permissionIds : new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<Long> getPermissionIds() {
        return permissionIds;
    }

    public void setPermissionIds(List<Long> permissionIds) {
        this.permissionIds = permissionIds;
    }
}
