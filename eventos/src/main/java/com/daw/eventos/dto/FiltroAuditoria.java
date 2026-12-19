package com.daw.eventos.dto;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import com.daw.eventos.model.TipoAccion;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FiltroAuditoria {

    @Size(max = 511)
    private String actor = "";

    private TipoAccion accion;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate desde;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate hasta;

    @Pattern(regexp = "asc|desc")
    private String orden = "desc";

    @AssertTrue
    public boolean isRangoValido() {
        return fechaValida(desde) && fechaValida(hasta)
                && (desde == null || hasta == null || !desde.isAfter(hasta));
    }

    private boolean fechaValida(LocalDate fecha) {
        return fecha == null || (fecha.getYear() >= 1000 && fecha.getYear() <= 9999);
    }
}
