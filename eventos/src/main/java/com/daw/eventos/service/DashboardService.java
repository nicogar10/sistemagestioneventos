package com.daw.eventos.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.eventos.model.Asistente;
import com.daw.eventos.model.EstadoInscripcion;
import com.daw.eventos.repository.AsistenteRepository;

@Service
public class DashboardService {

    public record ResumenDashboard(long confirmadas, long canceladas,
            List<Asistente> proximos, List<Asistente> recientes) {
    }

    private final AsistenteRepository asistenteRepository;

    public DashboardService(AsistenteRepository asistenteRepository) {
        this.asistenteRepository = asistenteRepository;
    }

    @Transactional(readOnly = true)
    public ResumenDashboard resumen(Long usuarioId) {
        return new ResumenDashboard(
                asistenteRepository.countByUsuarioIdAndEstado(usuarioId, EstadoInscripcion.CONFIRMADA),
                asistenteRepository.countByUsuarioIdAndEstado(usuarioId, EstadoInscripcion.CANCELADA),
                asistenteRepository
                        .findTop3ByUsuarioIdAndEstadoAndEventoFechaInicioAfterOrderByEventoFechaInicioAsc(
                                usuarioId, EstadoInscripcion.CONFIRMADA, LocalDateTime.now()),
                asistenteRepository.findTop5ByUsuarioIdOrderByFechaInscripcionDesc(usuarioId));
    }
}
