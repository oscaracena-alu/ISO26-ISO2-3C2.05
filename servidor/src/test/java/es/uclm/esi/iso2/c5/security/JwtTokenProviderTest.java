package es.uclm.esi.iso2.c5.security;

import es.uclm.esi.iso2.c5.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private static final String TEST_SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private static final long TEST_EXPIRATION = 3600000; // 1 hora

    private JwtTokenProvider jwtTokenProvider;
    private User testUser;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider(TEST_SECRET, TEST_EXPIRATION);
        testUser = new User("admin.test", "hash", "Administrador Principal", "ADMIN", User.STATUS_ACTIVE);
    }

    @Test
    @DisplayName("Generar token JWT debe producir un token válido que permita extraer el username")
    void testGenerateAndValidateToken() {
        String token = jwtTokenProvider.generateToken(testUser);

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertTrue(jwtTokenProvider.validateToken(token));
        assertEquals("admin.test", jwtTokenProvider.getUsernameFromToken(token));
    }

    @Test
    @DisplayName("Token corrupto o manipulado debe ser rechazado por validateToken")
    void testValidateTamperedTokenReturnsFalse() {
        String token = jwtTokenProvider.generateToken(testUser);
        String tamperedToken = token + "corrupted";

        assertFalse(jwtTokenProvider.validateToken(tamperedToken));
    }
}
