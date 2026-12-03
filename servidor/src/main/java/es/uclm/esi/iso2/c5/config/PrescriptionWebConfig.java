package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.security.PrescriptionAuthInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuración MVC para registrar el interceptor JWT/RBAC de prescripciones (CU-MED-01).
 */
@Configuration
public class PrescriptionWebConfig implements WebMvcConfigurer {

    private final ObjectProvider<PrescriptionAuthInterceptor> prescriptionAuthInterceptorProvider;

    public PrescriptionWebConfig(ObjectProvider<PrescriptionAuthInterceptor> prescriptionAuthInterceptorProvider) {
        this.prescriptionAuthInterceptorProvider = prescriptionAuthInterceptorProvider;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        prescriptionAuthInterceptorProvider.ifAvailable(interceptor ->
                registry.addInterceptor(interceptor)
                        .addPathPatterns("/api/v1/prescriptions", "/api/v1/prescriptions/**"));
    }
}
