package es.uclm.esi.iso2.c5.model;

import es.uclm.esi.iso2.c5.dto.AuthResponse;
import es.uclm.esi.iso2.c5.dto.LoginRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ModelAndDtoTest {

    @Test
    @DisplayName("Verificación completa de getters, setters y lógica de dominio de User")
    void testUserEntity() {
        User user = new User();
        user.setId(10L);
        user.setUsername("test.user");
        user.setPasswordHash("hash123");
        user.setFullName("Nombre Completo");
        user.setRole("DOCTOR");
        user.setAccountStatus(User.STATUS_ACTIVE);
        user.setFailedAttempts(2);

        assertEquals(10L, user.getId());
        assertEquals("test.user", user.getUsername());
        assertEquals("hash123", user.getPasswordHash());
        assertEquals("Nombre Completo", user.getFullName());
        assertEquals("DOCTOR", user.getRole());
        assertEquals(User.STATUS_ACTIVE, user.getAccountStatus());
        assertEquals(2, user.getFailedAttempts());
        assertTrue(user.isAccountActive());

        // Constructor con parámetros
        User paramUser = new User("usr", "pwd", "Nom", "PATIENT", null);
        assertEquals(User.STATUS_ACTIVE, paramUser.getAccountStatus());

        // Incremento y reseteo
        paramUser.incrementFailedAttempts();
        assertEquals(1, paramUser.getFailedAttempts());
        paramUser.resetFailedAttempts();
        assertEquals(0, paramUser.getFailedAttempts());
    }

    @Test
    @DisplayName("Verificación completa de getters, setters y constructores de AuditLog")
    void testAuditLogEntity() {
        LocalDateTime now = LocalDateTime.now();
        AuditLog audit = new AuditLog();
        audit.setId(1L);
        audit.setTimestamp(now);
        audit.setUsername("audit.user");
        audit.setEventType("LOGIN_SUCCESS");
        audit.setSuccess(true);
        audit.setDetails("Detalle auditoría");

        assertEquals(1L, audit.getId());
        assertEquals(now, audit.getTimestamp());
        assertEquals("audit.user", audit.getUsername());
        assertEquals("LOGIN_SUCCESS", audit.getEventType());
        assertTrue(audit.isSuccess());
        assertEquals("Detalle auditoría", audit.getDetails());

        // Constructor con parámetros
        AuditLog paramAudit = new AuditLog("user2", "LOGIN_FAILED", false, "Error");
        assertNotNull(paramAudit.getTimestamp());
        assertEquals("user2", paramAudit.getUsername());
        assertEquals("LOGIN_FAILED", paramAudit.getEventType());
        assertFalse(paramAudit.isSuccess());
        assertEquals("Error", paramAudit.getDetails());
    }

    @Test
    @DisplayName("Verificación completa de DTOs: LoginRequest y AuthResponse")
    void testDtos() {
        LoginRequest req = new LoginRequest();
        req.setUsername("myuser");
        req.setPassword("mypass");

        assertEquals("myuser", req.getUsername());
        assertEquals("mypass", req.getPassword());

        AuthResponse resp = new AuthResponse();
        resp.setToken("tok123");
        resp.setRole("ADMIN");
        resp.setName("Admin Name");

        assertEquals("tok123", resp.getToken());
        assertEquals("ADMIN", resp.getRole());
        assertEquals("Admin Name", resp.getName());
    }
}
