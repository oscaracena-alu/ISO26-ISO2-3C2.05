package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.List;

/**
 * Modelo de datos inmutable que representa un rol del catálogo RBAC.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RoleModel(
        @JsonProperty("id") Long id,
        @JsonProperty("name") String name,
        @JsonProperty("description") String description,
        @JsonProperty("active") boolean active,
        @JsonProperty("isProtected") boolean isProtected,
        @JsonProperty("permissions") List<PermissionModel> permissions) {

    public RoleModel {
        if (permissions == null) {
            permissions = Collections.emptyList();
        } else {
            permissions = List.copyOf(permissions);
        }
    }

    public int permissionsCount() {
        return permissions.size();
    }

    public boolean hasPermission(Long permissionId) {
        if (permissionId == null) {
            return false;
        }
        return permissions.stream().anyMatch(p -> permissionId.equals(p.id()));
    }

    public String permissionsSummary() {
        int count = permissionsCount();
        return count == 1 ? "1 permiso" : count + " permisos";
    }

    public String typeDisplayName() {
        return isProtected ? "Sistema" : "Personalizado";
    }
}
