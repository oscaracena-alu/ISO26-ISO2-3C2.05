package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.security.StudyExecutionAuthInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuración MVC para registrar el interceptor JWT/RBAC de ejecución de estudios (CU-MED-05).
 */
@Configuration
public class StudyExecutionWebConfig implements WebMvcConfigurer {

    private final ObjectProvider<StudyExecutionAuthInterceptor> authInterceptorProvider;

    public StudyExecutionWebConfig(ObjectProvider<StudyExecutionAuthInterceptor> authInterceptorProvider) {
        this.authInterceptorProvider = authInterceptorProvider;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        authInterceptorProvider.ifAvailable(interceptor ->
                registry.addInterceptor(interceptor)
                        .addPathPatterns("/api/v1/appointments/*/execution"));
    }
}
