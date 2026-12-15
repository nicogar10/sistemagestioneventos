package com.daw.eventos.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.daw.eventos.model.Ticket;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByAsistenteId(Long asistenteId);

    // Solo devuelve el ticket si pertenece al usuario indicado
    Optional<Ticket> findByIdAndAsistenteUsuarioId(Long id, Long usuarioId);
}
