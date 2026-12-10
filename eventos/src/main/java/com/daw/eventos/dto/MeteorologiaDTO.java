package com.daw.eventos.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class MeteorologiaDTO {

    private Double temperaturaMaxima;
    private Double temperaturaMinima;
    private Integer probabilidadLluvia;
    private String estadoTiempo;
}