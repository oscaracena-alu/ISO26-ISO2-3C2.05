package es.uclm.esi.iso2.c5.service;

import es.uclm.esi.iso2.c5.dto.AuthResponse;
import es.uclm.esi.iso2.c5.dto.LoginRequest;
import es.uclm.esi.iso2.c5.exception.AccountLockedException;
import es.uclm.esi.iso2.c5.exception.BadCredentialsException;
import es.uclm.esi.iso2.c5.model.AuditLog;
import es.uclm.esi.iso2.c5.model.User;
import es.uclm.esi.iso2.c5.repository.AuditLogRepository;
import es.uclm.esi.iso2.c5.repository.UserRepository;
import es.uclm.esi.iso2.c5.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    private User activeUser;

    @BeforeEach
    void setUp() {
        activeUser = new User("doctor.garcia", "hashed_pwd", "Dr. García", "DOCTOR", User.STATUS_ACTIVE);
    }

    @Test
    @DisplayName("Login exitoso debe emitir token, resetear intentos fallidos y registrar auditoría")
    void testLoginSuccess() {
        LoginRequest request = new LoginRequest("doctor.garcia", "secret123");
        when(userRepository.findByUsername("doctor.garcia")).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("secret123", "hashed_pwd")).thenReturn(true);
        when(jwtTokenProvider.generateToken(activeUser)).thenReturn("fake.jwt.token");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("fake.jwt.token", response.getToken());
        assertEquals("DOCTOR", response.getRole());
        assertEquals("Dr. García", response.getName());

        verify(userRepository).save(activeUser);
        assertEquals(0, activeUser.getFailedAttempts());

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        assertTrue(auditCaptor.getValue().isSuccess());
        assertEquals("LOGIN_SUCCESS", auditCaptor.getValue().getEventType());
    }

    @Test
    @DisplayName("Usuario inexistente debe lanzar BadCredentialsException, calcular hash dummy y auditar fallo")
    void testLoginUserNotFound() {
        LoginRequest request = new LoginRequest("desconocido", "password");
        when(userRepository.findByUsername("desconocido")).thenReturn(Optional.empty());
        when(passwordEncoder.matches(eq("password"), anyString())).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> authService.login(request));

        // Verifica que se invocó BCrypt contra el hash dummy para mitigar Timing Attack
        verify(passwordEncoder).matches(eq("password"), anyString());

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        assertFalse(auditCaptor.getValue().isSuccess());
        assertEquals("LOGIN_FAILED", auditCaptor.getValue().getEventType());
    }

    @Test
    @DisplayName("Contraseña incorrecta debe incrementar fallos, auditar y lanzar BadCredentialsException")
    void testLoginInvalidPassword() {
        LoginRequest request = new LoginRequest("doctor.garcia", "wrongpassword");
        when(userRepository.findByUsername("doctor.garcia")).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("wrongpassword", "hashed_pwd")).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> authService.login(request));

        assertEquals(1, activeUser.getFailedAttempts());
        verify(userRepository).save(activeUser);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        assertFalse(auditCaptor.getValue().isSuccess());
        assertEquals("LOGIN_FAILED", auditCaptor.getValue().getEventType());
    }

    @Test
    @DisplayName("Alcanzar el máximo de 5 intentos fallidos debe bloquear la cuenta")
    void testLoginExceedMaxFailedAttemptsLocksAccount() {
        activeUser.setFailedAttempts(4);
        LoginRequest request = new LoginRequest("doctor.garcia", "wrongpassword");
        when(userRepository.findByUsername("doctor.garcia")).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("wrongpassword", "hashed_pwd")).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> authService.login(request));

        assertEquals(5, activeUser.getFailedAttempts());
        assertEquals(User.STATUS_LOCKED, activeUser.getAccountStatus());
        assertFalse(activeUser.isAccountActive());
        verify(userRepository).save(activeUser);
    }

    @Test
    @DisplayName("Cuenta inactiva o bloqueada debe lanzar AccountLockedException sin comprobar contraseña")
    void testLoginAccountLocked() {
        activeUser.setAccountStatus(User.STATUS_LOCKED);
        LoginRequest request = new LoginRequest("doctor.garcia", "secret123");
        when(userRepository.findByUsername("doctor.garcia")).thenReturn(Optional.of(activeUser));

        assertThrows(AccountLockedException.class, () -> authService.login(request));

        verify(passwordEncoder, never()).matches(anyString(), anyString());

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        assertFalse(auditCaptor.getValue().isSuccess());
        assertEquals("ACCOUNT_LOCKED_ACCESS_ATTEMPT", auditCaptor.getValue().getEventType());
    }
}
