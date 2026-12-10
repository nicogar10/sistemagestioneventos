package com.daw.eventos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.daw.eventos.model.Evento;

public interface EventoRepository extends JpaRepository<Evento, Long> {

}