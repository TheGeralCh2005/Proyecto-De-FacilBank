package facilbank.app;

import facilbank.service.PerfilService;
import facilbank.service.PermisoService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final PerfilService perfilService;
    private final PermisoService permisoService;

    public WebConfig(PerfilService perfilService, PermisoService permisoService) {
        this.perfilService = perfilService;
        this.permisoService = permisoService;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor(permisoService))
                .addPathPatterns("/cliente/**", "/asesor/**", "/cajero/**", "/auditor/**", "/admin/**",
                        "/reportes/**", "/perfil", "/perfil/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String ruta = perfilService.getCarpeta().toUri().toString();
        registry.addResourceHandler("/fotos/**")
                .addResourceLocations(ruta.endsWith("/") ? ruta : ruta + "/");
    }
}
