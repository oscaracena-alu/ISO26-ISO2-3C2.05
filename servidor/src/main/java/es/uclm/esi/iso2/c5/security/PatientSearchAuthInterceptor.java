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
 * Interceptor que valida el token JWT y los roles autorizados (ADMISSION, DOCTOR, ADMIN)
 * en las peticiones GET de búsqueda y consulta de pacientes (CU-ADM-10, D-020, RNF-07).
 */
@Component
@ConditionalOnBean(JwtTokenProvider.class)
public class PatientSearchAuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<String> ALLOWED_ROLES = Set.of(
            "ADMISSION", "DOCTOR", "ADMIN",
            "ROLE_ADMISSION", "ROLE_DOCTOR", "ROLE_ADMIN");

    private final JwtTokenProvider jwtTokenProvider;

    public PatientSearchAuthInterceptor(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!HttpMethod.GET.matches(request.getMethod())) {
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
        if (role == null || !ALLOWED_ROLES.contains(role.trim().toUpperCase(Locale.ROOT))) {
            throw new ForbiddenAccessException(
                    "Acceso denegado: el rol actual no tiene permisos para consultar el censo de pacientes");
        }

        return true;
    }
}
