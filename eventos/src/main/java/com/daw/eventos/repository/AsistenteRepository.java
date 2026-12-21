package com.daw.eventos.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.daw.eventos.model.Asistente;
import com.daw.eventos.model.EstadoInscripcion;

@Repository
public interface AsistenteRepository extends JpaRepository<Asistente, Long> {

    Optional<Asistente> findByUsuarioIdAndEventoId(Long usuarioId, Long eventoId);

    long countByEventoIdAndEstado(Long eventoId, EstadoInscripcion estado);

    long countByUsuarioIdAndEstado(Long usuarioId, EstadoInscripcion estado);

    @EntityGraph(attributePaths = { "evento" })
    Page<Asistente> findByUsuarioId(Long usuarioId, Pageable pageable);

    // Asistente con usuario y evento ya cargados (para emails fuera de transacción)
    @EntityGraph(attributePaths = { "usuario", "evento" })
    Optional<Asistente> findWithUsuarioAndEventoById(Long id);

    @EntityGraph(attributePaths = { "evento" })
    List<Asistente> findTop5ByUsuarioIdOrderByFechaInscripcionDesc(Long usuarioId);

    @EntityGraph(attributePaths = { "evento" })
    List<Asistente> findTop3ByUsuarioIdAndEstadoAndEventoFechaInicioAfterOrderByEventoFechaInicioAsc(
            Long usuarioId, EstadoInscripcion estado, LocalDateTime desde);

    @EntityGraph(attributePaths = { "evento" })
    List<Asistente> findByUsuarioIdAndFechaInscripcionAfterOrderByFechaInscripcionDesc(
            Long usuarioId, LocalDateTime desde);

    @EntityGraph(attributePaths = { "evento" })
    List<Asistente> findByUsuarioIdAndFechaCancelacionAfterOrderByFechaCancelacionDesc(
            Long usuarioId, LocalDateTime desde);
}