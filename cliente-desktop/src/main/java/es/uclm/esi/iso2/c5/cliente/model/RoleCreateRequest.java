package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.List;

/**
 * DTO para la petición de creación de un nuevo rol (POST /api/v1/roles).
 */
public record RoleCreateRequest(
        @JsonProperty("name") String name,
        @JsonProperty("description") String description,
        @JsonProperty("permissionIds") List<Long> permissionIds) {

    public RoleCreateRequest {
        permissionIds = permissionIds == null ? Collections.emptyList() : List.copyOf(permissionIds);
    }
}
