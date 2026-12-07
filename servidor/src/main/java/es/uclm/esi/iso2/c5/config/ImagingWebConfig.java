package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.security.ImagingAuthInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuración MVC para registrar el interceptor JWT/RBAC de consulta DICOM (CU-MED-07).
 */
@Configuration
public class ImagingWebConfig implements WebMvcConfigurer {

    private final ObjectProvider<ImagingAuthInterceptor> authInterceptorProvider;

    public ImagingWebConfig(ObjectProvider<ImagingAuthInterceptor> authInterceptorProvider) {
        this.authInterceptorProvider = authInterceptorProvider;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        authInterceptorProvider.ifAvailable(interceptor ->
                registry.addInterceptor(interceptor)
                        .addPathPatterns(
                                "/api/v1/patients/*/imaging-studies",
                                "/api/v1/imaging-studies/*/dicom"));
    }
}
