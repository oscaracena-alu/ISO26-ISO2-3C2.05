package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO para la respuesta de asignación de rol a un usuario (PUT /api/v1/users/{id}/role).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AssignRoleResponse(
        @JsonProperty("userId") Long userId,
        @JsonProperty("username") String username,
        @JsonProperty("roleId") Long roleId,
        @JsonProperty("roleName") String roleName,
        @JsonProperty("message") String message) {
}
