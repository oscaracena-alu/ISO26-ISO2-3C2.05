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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Servicio de negocio encargado de la autenticación de usuarios, auditoría y emisión de tokens.
 */
@Service
public class AuthService implements AuthServiceContract {

    // Hash BCrypt precomputado de coste equivalente para mitigar ataques de temporización (Timing Attacks / User Enumeration)
    private static final String DUMMY_BCRYPT_HASH = "$2a$10$7EqJtq98hPqEX7fNZaOdWOi.V1eT6a7gK6kP9z8hPqEX7fNZaOdWO";

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(
            UserRepository userRepository,
            AuditLogRepository auditLogRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        Optional<User> userOpt = userRepository.findByUsername(request.getUsername());

        // Flujo Alternativo 4a: Usuario inexistente
        if (userOpt.isEmpty()) {
            // Mitigación de Timing Attack: se evalúa BCrypt contra el hash dummy para consumir el mismo tiempo de CPU
            passwordEncoder.matches(request.getPassword(), DUMMY_BCRYPT_HASH);

            auditLogRepository.save(new AuditLog(
                    request.getUsername(),
                    "LOGIN_FAILED",
                    false,
                    "Usuario no encontrado en base de datos"
            ));
            throw new BadCredentialsException("Credenciales no válidas");
        }

        User user = userOpt.get();

        // Flujo Alternativo 5a: Cuenta bloqueada o inactiva
        if (!user.isAccountActive()) {
            auditLogRepository.save(new AuditLog(
                    user.getUsername(),
                    "ACCOUNT_LOCKED_ACCESS_ATTEMPT",
                    false,
                    "Intento de acceso sobre cuenta con estado: " + user.getAccountStatus()
            ));
            throw new AccountLockedException("La cuenta se encuentra bloqueada o inactiva. Contacte con soporte");
        }

        // Flujo Alternativo 4b: Contraseña errónea
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            user.incrementFailedAttempts();
            userRepository.save(user);

            auditLogRepository.save(new AuditLog(
                    user.getUsername(),
                    "LOGIN_FAILED",
                    false,
                    "Contraseña incorrecta. Intentos acumulados: " + user.getFailedAttempts()
            ));
            throw new BadCredentialsException("Credenciales no válidas");
        }

        // Flujo Principal: Éxito en autenticación
        user.resetFailedAttempts();
        userRepository.save(user);

        String token = jwtTokenProvider.generateToken(user);

        auditLogRepository.save(new AuditLog(
                user.getUsername(),
                "LOGIN_SUCCESS",
                true,
                "Autenticación exitosa. Token JWT emitido"
        ));

        return new AuthResponse(token, user.getRole(), user.getFullName());
    }
}
