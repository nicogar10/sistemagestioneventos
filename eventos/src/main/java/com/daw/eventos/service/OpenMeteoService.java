package com.daw.eventos.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import com.daw.eventos.dto.MeteorologiaDTO;
import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Lugar;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class OpenMeteoService {

    @Value("${openmeteo.api.url}")
    private String apiUrl;

    private final RestClient restClient;

    public OpenMeteoService() {

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));

        restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    public MeteorologiaDTO obtenerPrevision(Evento evento) {

        if (!evento.isAireLibre()) {
            return null;
        }

        Lugar lugar = evento.getLugar();

        if (lugar == null || lugar.getLatitud() == null
                || lugar.getLongitud() == null
                || evento.getFechaInicio() == null) {
            return null;
        }

        LocalDate fecha = evento.getFechaInicio().toLocalDate();

        LocalDate hoy = LocalDate.now(
                ZoneId.of("Europe/Madrid"));

        if (fecha.isBefore(hoy)
                || fecha.isAfter(hoy.plusDays(15))) {
            return null;
        }

        try {

            String url = UriComponentsBuilder
                    .fromUriString(apiUrl)
                    .queryParam("latitude", lugar.getLatitud())
                    .queryParam("longitude", lugar.getLongitud())
                    .queryParam("daily",
                            "temperature_2m_max,"
                            + "temperature_2m_min,"
                            + "precipitation_probability_max,"
                            + "weather_code")
                    .queryParam("timezone", "Europe/Madrid")
                    .queryParam("start_date", fecha)
                    .queryParam("end_date", fecha)
                    .build()
                    .encode()
                    .toUriString();

            Map<?, ?> respuesta = restClient.get()
                    .uri(url)
                    .retrieve()
                    .body(Map.class);

            if (respuesta == null
                    || !(respuesta.get("daily") instanceof Map<?, ?> daily)) {
                return null;
            }

            Number maxima = obtenerValor(daily, "temperature_2m_max");
            Number minima = obtenerValor(daily, "temperature_2m_min");
            Number lluvia = obtenerValor(daily, "precipitation_probability_max");
            Number codigo = obtenerValor(daily, "weather_code");

            if (maxima == null || minima == null
                    || lluvia == null || codigo == null) {
                return null;
            }

            return new MeteorologiaDTO(
                    maxima.doubleValue(),
                    minima.doubleValue(),
                    lluvia.intValue(),
                    interpretarCodigo(codigo.intValue())
            );

        } catch (Exception e) {

            log.warn("No se pudo consultar Open-Meteo: {}",
                    e.getMessage());

            return null;
        }
    }

    private Number obtenerValor(Map<?, ?> datos, String clave) {

        if (datos.get(clave) instanceof List<?> valores
                && !valores.isEmpty()
                && valores.get(0) instanceof Number numero) {

            return numero;
        }

        return null;
    }

    private String interpretarCodigo(int codigo) {

        return switch (codigo) {

            case 0 -> "Despejado";

            case 1, 2 -> "Parcialmente nuboso";

            case 3 -> "Nublado";

            case 45, 48 -> "Niebla";

            case 51, 53, 55, 56, 57 -> "Llovizna";

            case 61, 63, 65, 66, 67 -> "Lluvia";

            case 71, 73, 75, 77, 85, 86 -> "Nieve";

            case 80, 81, 82 -> "Chubascos";

            case 95, 96, 99 -> "Tormenta";

            default -> "Sin información";
        };
    }
}