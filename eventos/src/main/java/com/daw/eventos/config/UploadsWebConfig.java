package com.daw.eventos.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.daw.eventos.service.PerfilService;

/** Sirve las fotos de perfil subidas (carpeta uploads/perfiles) en /uploads/perfiles/**. */
@Configuration
public class UploadsWebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String ubicacion = PerfilService.CARPETA_FOTOS.toAbsolutePath().toUri().toString();
        registry.addResourceHandler("/uploads/perfiles/**").addResourceLocations(ubicacion);
    }
}
