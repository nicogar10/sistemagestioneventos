package com.daw.eventos.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.daw.eventos.model.Lugar;

public interface LugarRepository extends JpaRepository<Lugar, Long> {

    @Query("""
        SELECT l FROM Lugar l
        WHERE (:nombre IS NULL OR LOWER(l.nombre)
            LIKE LOWER(CONCAT('%', :nombre, '%')))
        AND (:ciudad IS NULL OR LOWER(l.ciudad)
            LIKE LOWER(CONCAT('%', :ciudad, '%')))
        AND (:provincia IS NULL OR LOWER(l.provincia)
            LIKE LOWER(CONCAT('%', :provincia, '%')))
        """)
    Page<Lugar> buscarLugares(
        @Param("nombre") String nombre,
        @Param("ciudad") String ciudad,
        @Param("provincia") String provincia,
        Pageable pageable
    );
}