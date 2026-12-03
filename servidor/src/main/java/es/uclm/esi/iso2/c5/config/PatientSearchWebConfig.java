package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.security.PatientSearchAuthInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuración MVC para registrar el interceptor de seguridad JWT/RBAC en /api/v1/patients/**.
 */
@Configuration
public class PatientSearchWebConfig implements WebMvcConfigurer {

    private final ObjectProvider<PatientSearchAuthInterceptor> patientSearchAuthInterceptorProvider;

    public PatientSearchWebConfig(
            ObjectProvider<PatientSearchAuthInterceptor> patientSearchAuthInterceptorProvider) {
        this.patientSearchAuthInterceptorProvider = patientSearchAuthInterceptorProvider;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        patientSearchAuthInterceptorProvider.ifAvailable(interceptor ->
                registry.addInterceptor(interceptor)
                        .addPathPatterns("/api/v1/patients", "/api/v1/patients/**"));
    }
}
