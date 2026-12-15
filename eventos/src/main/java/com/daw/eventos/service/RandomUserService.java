package com.daw.eventos.service;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Obtiene imágenes de usuario de la API pública Random User (randomuser.me). */
@Service
public class RandomUserService {

    private static final Logger log = LoggerFactory.getLogger(RandomUserService.class);
    private static final String URL = "https://randomuser.me/api/?inc=picture&noinfo";

    private final RestTemplate restTemplate;

    public RandomUserService() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(3000);
        this.restTemplate = new RestTemplate(factory);
    }

    /** Devuelve la URL de una foto aleatoria, o vacío si la API no responde. */
    public Optional<String> obtenerUrlFoto() {
        try {
            RandomUserResponse respuesta = restTemplate.getForObject(URL, RandomUserResponse.class);
            if (respuesta != null && respuesta.results() != null && !respuesta.results().isEmpty()) {
                Picture foto = respuesta.results().get(0).picture();
                if (foto != null && foto.large() != null && foto.large().startsWith("https://")) {
                    return Optional.of(foto.large());
                }
            }
        } catch (RestClientException e) {
            log.warn("Random User no disponible: {}", e.getMessage());
        }
        return Optional.empty();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RandomUserResponse(List<Result> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(Picture picture) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Picture(String large, String medium, String thumbnail) {
    }
}
