package com.daw.eventos.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.daw.eventos.model.Evento;
import com.daw.eventos.model.EstadoEvento;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    List<Evento> findByEstado(EstadoEvento estado);

}