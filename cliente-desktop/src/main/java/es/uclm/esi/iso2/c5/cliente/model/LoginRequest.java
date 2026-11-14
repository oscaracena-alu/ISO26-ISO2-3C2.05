package es.uclm.esi.iso2.c5.cliente.model;

/**
 * Payload acordado para {@code POST /api/v1/auth/login}.
 */
public record LoginRequest(String username, String password) {
}
