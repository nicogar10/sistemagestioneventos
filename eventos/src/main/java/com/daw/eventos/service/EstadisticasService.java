package com.daw.eventos.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.repository.EstadisticasRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EstadisticasService {

    private final EstadisticasRepository estadisticas;
    private final AuditoriaService auditoria;

    public record Dia(LocalDate fecha, long cantidad) {}
    public record Accion(TipoAccion tipo, long cantidad) {}
    public record Resumen(long usuarios, long activas, long desactivadas, long porcentajeActivas,
                          long operaciones, long operacionesPeriodo, long corte,
                          List<Dia> dias, List<Accion> acciones) {}

    @Transactional(readOnly = true)
    public Resumen calcular(int periodo) {
        LocalDate hoy = LocalDate.now();
        // La serie incluye el día de hoy y los 6 o 29 anteriores.
        LocalDate inicio = hoy.minusDays(periodo == 30 ? 29 : 6);
        long corte = auditoria.obtenerCorte(null);
        var cuentas = estadisticas.contarCuentas();
        long total = cuentas.getTotal();
        long activas = cuentas.getActivas();
        long porcentaje = total == 0 ? 0 : Math.round(100.0 * activas / total);

        List<Accion> acciones = new ArrayList<>();
        long operaciones = 0;
        for (var fila : estadisticas.contarPorAccion(corte)) {
            acciones.add(new Accion(fila.getAccion(), fila.getCantidad()));
            operaciones += fila.getCantidad();
        }

        // GROUP BY omite fechas sin actividad. Completamos esos días con cero.
        Map<LocalDate, Long> cantidades = new HashMap<>();
        for (var fila : estadisticas.contarPorDia(corte, inicio.atStartOfDay(), hoy.plusDays(1).atStartOfDay())) {
            cantidades.put(fila.getDia(), fila.getCantidad());
        }
        List<Dia> dias = new ArrayList<>();
        long operacionesPeriodo = 0;
        for (LocalDate fecha = inicio; !fecha.isAfter(hoy); fecha = fecha.plusDays(1)) {
            long cantidad = cantidades.getOrDefault(fecha, 0L);
            dias.add(new Dia(fecha, cantidad));
            operacionesPeriodo += cantidad;
        }
        return new Resumen(total, activas, total - activas, porcentaje, operaciones,
                operacionesPeriodo, corte, dias, acciones);
    }
}
