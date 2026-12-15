package com.daw.eventos.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.daw.eventos.model.Asistente;
import com.daw.eventos.model.EstadoInscripcion;

@Repository
public interface AsistenteRepository extends JpaRepository<Asistente, Long> {

    Optional<Asistente> findByUsuarioIdAndEventoId(Long usuarioId, Long eventoId);

    long countByEventoIdAndEstado(Long eventoId, EstadoInscripcion estado);
}
