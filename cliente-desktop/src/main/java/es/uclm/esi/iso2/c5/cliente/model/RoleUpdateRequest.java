package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.List;

/**
 * DTO para la petición de actualización de rol existente (PUT /api/v1/roles/{id}).
 */
public record RoleUpdateRequest(
        @JsonProperty("description") String description,
        @JsonProperty("active") boolean active,
        @JsonProperty("permissionIds") List<Long> permissionIds) {

    public RoleUpdateRequest {
        permissionIds = permissionIds == null ? Collections.emptyList() : List.copyOf(permissionIds);
    }
}
