package cl.costostock.ofertas.config;

import cl.costostock.ofertas.service.FotoStorage;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.concurrent.TimeUnit;

import org.springframework.http.CacheControl;

/** Publica las fotos subidas en /uploads/** */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final FotoStorage fotos;

    public WebConfig(FotoStorage fotos) {
        this.fotos = fotos;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String ubicacion = fotos.getDirectorio().toUri().toString(); // file:///.../uploads/
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(ubicacion)
                .setCacheControl(CacheControl.maxAge(7, TimeUnit.DAYS));
    }
}
