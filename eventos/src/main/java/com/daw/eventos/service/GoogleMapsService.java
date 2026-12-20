package com.daw.eventos.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import com.daw.eventos.model.Lugar;

@Service
public class GoogleMapsService {

    @Value("${google.maps.api.key}")
    private String apiKey;

    public String generarMapa(Lugar lugar) {

        if (lugar == null || apiKey.isBlank()) {
            return null;
        }

        String ubicacion;

        if (lugar.getLatitud() != null
                && lugar.getLongitud() != null) {

            ubicacion = lugar.getLatitud() + ","
                    + lugar.getLongitud();

        } else {

            ubicacion = lugar.getDireccion() + ", "
                    + lugar.getCiudad() + ", "
                    + lugar.getProvincia() + ", "
                    + lugar.getCodigoPostal() + ", España";
        }

        return UriComponentsBuilder
                .fromUriString("https://www.google.com/maps/embed/v1/place")
                .queryParam("key", apiKey)
                .queryParam("q", ubicacion)
                .build()
                .encode()
                .toUriString();
    }
}