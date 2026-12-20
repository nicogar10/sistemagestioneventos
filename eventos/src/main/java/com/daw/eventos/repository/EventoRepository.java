package com.daw.eventos.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.daw.eventos.model.Evento;
import com.daw.eventos.model.EstadoEvento;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    List<Evento> findByEstado(EstadoEvento estado);

    @Query("""
        SELECT e FROM Evento e
        WHERE (:estado IS NULL OR e.estado = :estado)
        AND (:nombre IS NULL OR LOWER(e.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')))
        AND (:categoria IS NULL OR e.categoria = :categoria)
        AND (:lugarId IS NULL OR e.lugar.id = :lugarId)
        AND (:organizadorId IS NULL OR e.organizador.id = :organizadorId)
        AND (:desde IS NULL OR e.fechaInicio >= :desde)
        AND (:hasta IS NULL OR e.fechaInicio < :hasta)
        """)
    Page<Evento> buscarEventos(
        @Param("estado") EstadoEvento estado,
        @Param("nombre") String nombre,
        @Param("categoria") String categoria,
        @Param("lugarId") Long lugarId,
        @Param("organizadorId") Long organizadorId,
        @Param("desde") LocalDateTime desde,
        @Param("hasta") LocalDateTime hasta,
        Pageable pageable
    );

    @Query("SELECT DISTINCT e.categoria FROM Evento e ORDER BY e.categoria")
    List<String> buscarCategorias();


    boolean existsByLugarIdAndAforoMaximoGreaterThan(
        Long lugarId, Integer aforoMaximo);
}