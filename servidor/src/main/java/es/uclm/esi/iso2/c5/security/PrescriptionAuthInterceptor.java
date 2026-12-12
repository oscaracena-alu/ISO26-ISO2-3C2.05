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

/**
 * Interceptor JWT/RBAC para el endpoint de prescripciones (CU-MED-01, D-020).
 */
@Component
@ConditionalOnBean(JwtTokenProvider.class)
public class PrescriptionAuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String DOCTOR_ROLE = "DOCTOR";
    private static final String DOCTOR_ROLE_PREFIXED = "ROLE_DOCTOR";

    private final JwtTokenProvider jwtTokenProvider;

    public PrescriptionAuthInterceptor(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!HttpMethod.POST.matches(request.getMethod())) {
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
        if (!DOCTOR_ROLE.equals(normalizedRole) && !DOCTOR_ROLE_PREFIXED.equals(normalizedRole)) {
            throw new ForbiddenAccessException(
                    "Acceso denegado: solo los facultativos pueden solicitar pruebas diagnósticas");
        }

        return true;
    }
}
