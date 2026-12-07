package es.uclm.esi.iso2.c5.config;

import es.uclm.esi.iso2.c5.security.AppointmentAuthInterceptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuración MVC para registrar el interceptor JWT/RBAC de citas (CU-ADM-04).
 */
@Configuration
public class AppointmentWebConfig implements WebMvcConfigurer {

    private final ObjectProvider<AppointmentAuthInterceptor> appointmentAuthInterceptorProvider;

    public AppointmentWebConfig(ObjectProvider<AppointmentAuthInterceptor> appointmentAuthInterceptorProvider) {
        this.appointmentAuthInterceptorProvider = appointmentAuthInterceptorProvider;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        appointmentAuthInterceptorProvider.ifAvailable(interceptor ->
                registry.addInterceptor(interceptor)
                        .addPathPatterns("/api/v1/appointments", "/api/v1/appointments/**")
                        .excludePathPatterns("/api/v1/appointments/*/execution"));
    }
}
