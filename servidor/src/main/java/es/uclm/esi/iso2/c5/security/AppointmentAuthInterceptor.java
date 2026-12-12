package es.uclm.esi.iso2.c5.security;

import es.uclm.esi.iso2.c5.exception.ForbiddenAccessException;
import es.uclm.esi.iso2.c5.exception.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Locale;
import java.util.Set;

/**
 * Interceptor JWT/RBAC para el endpoint de citas diagnósticas (CU-ADM-04, D-020).
 *
 * <p>Valida el token Bearer, exige rol {@code ADMISSION} o {@code ADMIN} y publica
 * el usuario autenticado como atributo {@code authUsername} de la petición.</p>
 */
@Component
@ConditionalOnBean(JwtTokenProvider.class)
public class AppointmentAuthInterceptor implements HandlerInterceptor {

    public static final String AUTH_USERNAME_ATTRIBUTE = "authUsername";

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<String> ALLOWED_ROLES = Set.of(
            "ADMISSION", "ADMIN",
            "ROLE_ADMISSION", "ROLE_ADMIN");

    private final JwtTokenProvider jwtTokenProvider;

    public AppointmentAuthInterceptor(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            throw new UnauthorizedException("Token de autenticación ausente o mal formado");
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty() || !jwtTokenProvider.validateToken(token)) {
            throw new UnauthorizedException("Token JWT inválido o expirado");
        }

        String role = jwtTokenProvider.getRoleFromToken(token);
        String normalizedRole = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_ROLES.contains(normalizedRole)) {
            throw new ForbiddenAccessException(
                    "Acceso denegado: solo el personal de admisión o un administrador pueden asignar citas");
        }

        String username = jwtTokenProvider.getUsernameFromToken(token);
        if (username == null || username.trim().isEmpty()) {
            throw new UnauthorizedException("El token JWT no identifica a ningún usuario");
        }
        request.setAttribute(AUTH_USERNAME_ATTRIBUTE, username.trim());
        return true;
    }
}
