package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO para la petición de asignación de rol a un usuario (PUT /api/v1/users/{id}/role).
 */
public record AssignRoleRequest(
        @JsonProperty("roleId") Long roleId) {
}
