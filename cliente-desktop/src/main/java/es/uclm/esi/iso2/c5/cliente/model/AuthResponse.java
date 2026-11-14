package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Respuesta acordada de {@code POST /api/v1/auth/login}.
 *
 * El servidor devuelve el JWT firmado, el rol RBAC y el nombre visible del
 * usuario autenticado.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AuthResponse(String token, String role, String name) {
}
