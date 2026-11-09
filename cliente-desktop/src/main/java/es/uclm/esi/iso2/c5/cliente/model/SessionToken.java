package es.uclm.esi.iso2.c5.cliente.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.Objects;

/**
 * Sesión autenticada que se conserva en el cliente.
 *
 * Los instantes se almacenan como segundos epoch para que la serialización
 * JSON no dependa de módulos adicionales de Jackson y para mantener el formato
 * estable entre versiones.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SessionToken(
        String token,
        String role,
        String name,
        Long issuedAtEpochSecond,
        Long expiresAtEpochSecond) {

    public SessionToken {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("El token de sesión es obligatorio");
        }
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("El rol de sesión es obligatorio");
        }
        name = name == null ? "" : name;
    }

    /**
     * Construye la sesión a partir de la respuesta del servidor, extrayendo la
     * caducidad del claim {@code exp} del JWT cuando esté presente.
     */
    public static SessionToken from(AuthResponse response) {
        Objects.requireNonNull(response, "response");
        Instant issuedAt = JwtUtils.extractIssuedAt(response.token());
        Instant expiresAt = JwtUtils.extractExpiration(response.token());

        return new SessionToken(
                response.token(),
                response.role(),
                response.name(),
                issuedAt != null ? issuedAt.getEpochSecond() : Instant.now().getEpochSecond(),
                expiresAt != null ? expiresAt.getEpochSecond() : null);
    }

    public Instant issuedAtInstant() {
        return issuedAtEpochSecond == null ? null : Instant.ofEpochSecond(issuedAtEpochSecond);
    }

    public Instant expiresAtInstant() {
        return expiresAtEpochSecond == null ? null : Instant.ofEpochSecond(expiresAtEpochSecond);
    }

    public boolean isExpired() {
        return expiresAtEpochSecond != null
                && Instant.now().isAfter(Instant.ofEpochSecond(expiresAtEpochSecond));
    }

    public UserRole userRole() {
        return UserRole.from(role);
    }
}
