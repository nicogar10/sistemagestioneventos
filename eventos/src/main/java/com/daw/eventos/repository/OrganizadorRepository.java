package com.daw.eventos.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.daw.eventos.model.Organizador;

public interface OrganizadorRepository
        extends JpaRepository<Organizador, Long> {

    @Query("""
        SELECT o FROM Organizador o
        WHERE (:nombre IS NULL OR LOWER(o.nombre)
            LIKE LOWER(CONCAT('%', :nombre, '%')))
        AND (:email IS NULL OR LOWER(o.email)
            LIKE LOWER(CONCAT('%', :email, '%')))
        """)
    Page<Organizador> buscarOrganizadores(
        @Param("nombre") String nombre,
        @Param("email") String email,
        Pageable pageable
    );
}