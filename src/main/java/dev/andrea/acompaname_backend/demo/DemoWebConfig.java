package dev.andrea.acompaname_backend.demo;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Registra la comprobación de las acciones no disponibles en la demostración (ACOM-309).
// Está siempre registrada, aunque DEMO_ACTIVO esté apagado: si quedaran cuentas demo en la base de datos,
// seguirían protegidas.
@Configuration
public class DemoWebConfig implements WebMvcConfigurer {

    private final RestriccionesDemoInterceptor interceptor;

    public DemoWebConfig(RestriccionesDemoInterceptor interceptor) {
        this.interceptor = interceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor);
    }
}
