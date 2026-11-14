package es.uclm.esi.iso2.c5.cliente.model;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionTokenTest {

    @Test
    void buildsSessionFromJwtClaims() {
        long issuedAt = Instant.now().minusSeconds(60).getEpochSecond();
        long expiresAt = Instant.now().plusSeconds(3600).getEpochSecond();
        String token = jwt("{\"sub\":\"doctor.garcia\",\"iat\":" + issuedAt
                + ",\"exp\":" + expiresAt + "}");

        SessionToken session = SessionToken.from(new AuthResponse(token, "DOCTOR", "Dra. García"));

        assertEquals(token, session.token());
        assertEquals("DOCTOR", session.role());
        assertEquals("Dra. García", session.name());
        assertEquals(issuedAt, session.issuedAtEpochSecond());
        assertEquals(expiresAt, session.expiresAtEpochSecond());
        assertEquals(Instant.ofEpochSecond(issuedAt), session.issuedAtInstant());
        assertEquals(Instant.ofEpochSecond(expiresAt), session.expiresAtInstant());
        assertFalse(session.isExpired());
        assertEquals(UserRole.DOCTOR, session.userRole());
    }

    @Test
    void toleratesJwtWithoutExpiration() {
        String token = jwt("{\"sub\":\"paciente.perez\"}");

        SessionToken session = SessionToken.from(new AuthResponse(token, "PATIENT", null));

        assertNull(session.expiresAtEpochSecond());
        assertNull(session.expiresAtInstant());
        assertNotNull(session.issuedAtEpochSecond());
        assertFalse(session.isExpired());
        assertEquals("", session.name());
        assertEquals(UserRole.PATIENT, session.userRole());
    }

    @Test
    void detectsExpiredSession() {
        String token = jwt("{\"exp\":" + Instant.now().minusSeconds(10).getEpochSecond() + "}");

        SessionToken session = SessionToken.from(new AuthResponse(token, "ADMIN", "Admin"));

        assertTrue(session.isExpired());
    }

    @Test
    void rejectsBlankTokenAndRole() {
        assertThrows(IllegalArgumentException.class,
                () -> new SessionToken("  ", "DOCTOR", "Dra.", 1L, 2L));
        assertThrows(IllegalArgumentException.class,
                () -> new SessionToken("token", " ", "Dra.", 1L, 2L));
        assertThrows(IllegalArgumentException.class,
                () -> new SessionToken(null, "DOCTOR", "Dra.", 1L, 2L));
    }

    @Test
    void mapsRolesCaseInsensitivelyAndInSpanish() {
        assertEquals(UserRole.PATIENT, UserRole.from("patient"));
        assertEquals(UserRole.PATIENT, UserRole.from("PACIENTE"));
        assertEquals(UserRole.DOCTOR, UserRole.from(" doctor "));
        assertEquals(UserRole.DOCTOR, UserRole.from("MÉDICO"));
        assertEquals(UserRole.ADMISSION, UserRole.from("admission"));
        assertEquals(UserRole.ADMISSION, UserRole.from("ADMISIÓN"));
        assertEquals(UserRole.ADMIN, UserRole.from("admin"));
        assertEquals(UserRole.ADMIN, UserRole.from("Administrador"));
        assertEquals(UserRole.UNKNOWN, UserRole.from(null));
        assertEquals(UserRole.UNKNOWN, UserRole.from("FARMACEUTICO"));
    }

    @Test
    void everyRoleProvidesNavigationModules() {
        for (UserRole role : UserRole.values()) {
            assertNotNull(role.displayName());
            assertNotNull(role.description());
            assertFalse(role.modules().isEmpty());
            role.modules().forEach(module -> {
                assertNotNull(module.title());
                assertNotNull(module.description());
            });
        }
    }

    @Test
    void jwtUtilsReturnNullForMalformedTokens() {
        assertNull(JwtUtils.extractExpiration(null));
        assertNull(JwtUtils.extractExpiration("sin-puntos"));
        assertNull(JwtUtils.extractExpiration("a.b"));
        assertNull(JwtUtils.extractExpiration("a.@@@.c"));
        assertNull(JwtUtils.extractExpiration(jwt("{\"exp\":0}")));
        assertNull(JwtUtils.extractExpiration(jwt("{\"exp\":\"no-numerico\"}")));
        assertNull(JwtUtils.extractIssuedAt(jwt("{\"iat\":-5}")));
    }

    @Test
    void formatsInstantForPresentation() {
        assertEquals("No especificada", UserRole.formatInstant(null));
        assertEquals("2026-01-01T00:00:00Z",
                UserRole.formatInstant(Instant.parse("2026-01-01T00:00:00Z")));
    }

    private static String jwt(String payloadJson) {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String header = encoder.encodeToString(
                "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = encoder.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        return header + "." + payload + ".firma";
    }
}
