package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.LoginRequest;
import es.uclm.esi.iso2.c5.exception.BadCredentialsException;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.AuditLogRepository;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.security.JwtTokenProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Prueba de seguridad específica para verificar la mitigación de ataques de temporización (Timing Attacks / User Enumeration).
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTimingTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    // Empleamos una instancia real de BCryptPasswordEncoder para medir tiempos de CPU reales
    @Spy
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("Mitigación de Timing Attack: El usuario inexistente debe consumir tiempo de CPU equivalente (BCrypt dummy) para evitar enumeración")
    void testMitigationOfTimingAttackUserEnumeration() {
        String realPasswordHash = passwordEncoder.encode("correct_password");
        User existingUser = new User("existing.doctor", realPasswordHash, "Dr. Real", "DOCTOR", User.STATUS_ACTIVE);

        when(userRepository.findByUsername("existing.doctor")).thenReturn(Optional.of(existingUser));
        when(userRepository.findByUsername("nonexistent.user")).thenReturn(Optional.empty());

        // Calentamiento previo de la JVM
        try {
            authService.login(new LoginRequest("existing.doctor", "warmup"));
        } catch (BadCredentialsException ignored) {}

        // Medición 1: Usuario existente con contraseña incorrecta (ejecuta BCrypt)
        long startExisting = System.nanoTime();
        assertThrows(BadCredentialsException.class, () ->
                authService.login(new LoginRequest("existing.doctor", "wrong_password"))
        );
        long elapsedExistingMs = (System.nanoTime() - startExisting) / 1_000_000;

        // Medición 2: Usuario inexistente (debe ejecutar el hash dummy BCrypt para consumir tiempo similar)
        long startNonExistent = System.nanoTime();
        assertThrows(BadCredentialsException.class, () ->
                authService.login(new LoginRequest("nonexistent.user", "wrong_password"))
        );
        long elapsedNonExistentMs = (System.nanoTime() - startNonExistent) / 1_000_000;

        // Si no existiera la mitigación, el usuario inexistente tardaría < 1ms mientras que el existente tarda > 30ms.
        // Verificamos que ambos computan BCrypt de forma sustancial (>= 10ms)
        assertTrue(elapsedExistingMs >= 10, "El chequeo de usuario existente debe calcular BCrypt (>= 10ms)");
        assertTrue(elapsedNonExistentMs >= 10, "El chequeo de usuario inexistente debe calcular el dummy BCrypt (>= 10ms)");

        // Verificamos que la diferencia entre ambos es pequeña para no delatar la existencia del usuario
        long diff = Math.abs(elapsedExistingMs - elapsedNonExistentMs);
        assertTrue(diff < 150, "La diferencia temporal (" + diff + "ms) debe ser reducida para prevenir enumeración");
    }
}
