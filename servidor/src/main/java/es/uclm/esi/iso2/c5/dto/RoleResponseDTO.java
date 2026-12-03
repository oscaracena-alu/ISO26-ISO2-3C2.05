package es.uclm.esi.iso2.c5.dto;

import java.util.ArrayList;
import java.util.List;

public class RoleResponseDTO {

    private Long id;
    private String name;
    private String description;
    private boolean active;
    private boolean isProtected;
    private List<PermissionResponseDTO> permissions = new ArrayList<>();

    public RoleResponseDTO() {}

    public RoleResponseDTO(Long id, String name, String description, boolean active, boolean isProtected, List<PermissionResponseDTO> permissions) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.active = active;
        this.isProtected = isProtected;
        this.permissions = permissions != null ? permissions : new ArrayList<>();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isProtected() {
        return isProtected;
    }

    public void setProtected(boolean isProtected) {
        this.isProtected = isProtected;
    }

    public List<PermissionResponseDTO> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<PermissionResponseDTO> permissions) {
        this.permissions = permissions;
    }
}
