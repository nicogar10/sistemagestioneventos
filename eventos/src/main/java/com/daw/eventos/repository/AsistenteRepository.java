package com.daw.eventos.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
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

    // Cada inscripción aparece una vez, ordenada según su último cambio.
    @EntityGraph(attributePaths = { "evento" })
    @Query("""
            select a from Asistente a
            where a.usuario.id = :usuarioId
            order by coalesce(a.fechaCancelacion, a.fechaInscripcion) desc, a.id desc
            """)
    List<Asistente> actividadReciente(Long usuarioId, Pageable limite);

    // La agenda y el resumen por correo comparten el mismo criterio.
    @EntityGraph(attributePaths = { "evento", "evento.lugar" })
    @Query("""
            select a from Asistente a
            where a.usuario.id = :usuarioId
              and a.estado = com.daw.eventos.model.EstadoInscripcion.CONFIRMADA
              and a.evento.estado = com.daw.eventos.model.EstadoEvento.PUBLICADO
              and a.evento.fechaInicio > :ahora
            order by a.evento.fechaInicio, a.id
            """)
    Page<Asistente> proximos(Long usuarioId, LocalDateTime ahora, Pageable limite);

    @EntityGraph(attributePaths = { "evento" })
    List<Asistente> findByUsuarioIdAndFechaInscripcionAfterOrderByFechaInscripcionDesc(
            Long usuarioId, LocalDateTime desde);

    @EntityGraph(attributePaths = { "evento" })
    List<Asistente> findByUsuarioIdAndFechaCancelacionAfterOrderByFechaCancelacionDesc(
            Long usuarioId, LocalDateTime desde);
}