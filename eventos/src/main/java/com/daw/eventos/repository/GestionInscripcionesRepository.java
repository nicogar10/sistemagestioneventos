package com.daw.eventos.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import com.daw.eventos.model.Asistente;
import com.daw.eventos.model.EstadoInscripcion;
import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Ticket;

import jakarta.persistence.LockModeType;

public interface GestionInscripcionesRepository extends Repository<Asistente, Long> {

    @EntityGraph(attributePaths = {"usuario", "evento"})
    @Query("""
            select a from Asistente a
            where (:estado is null or a.estado = :estado)
              and (:texto = ''
                or locate(lower(:texto), lower(concat(a.usuario.nombre, ' ', a.usuario.apellidos))) > 0
                or locate(lower(:texto), lower(a.usuario.email)) > 0
                or locate(lower(:texto), lower(a.evento.nombre)) > 0)
            order by coalesce(a.fechaCancelacion, a.fechaInscripcion) desc, a.id desc
            """)
    Page<Asistente> buscar(String texto, EstadoInscripcion estado, Pageable pagina);

    // Recuperar todos los tickets de la página en una sola consulta.
    @Query("select t from Ticket t where t.asistente.id in :ids")
    List<Ticket> ticketsDe(List<Long> ids);

    // Primero bloqueamos el evento, igual que al inscribirse desde el catálogo.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Evento e where e.id = (select a.evento.id from Asistente a where a.id = :id)")
    Optional<Evento> bloquearEvento(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Asistente> findById(Long id);
}
