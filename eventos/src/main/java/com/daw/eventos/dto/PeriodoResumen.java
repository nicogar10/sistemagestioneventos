package com.daw.eventos.dto;

public enum PeriodoResumen {
    DIARIO(1, "diario"),
    SEMANAL(7, "semanal");

    private final int dias;
    private final String etiqueta;

    PeriodoResumen(int dias, String etiqueta) {
        this.dias = dias;
        this.etiqueta = etiqueta;
    }

    public int getDias() {
        return dias;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
