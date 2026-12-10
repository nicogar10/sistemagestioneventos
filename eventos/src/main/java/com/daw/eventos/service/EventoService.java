package com.daw.eventos.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.daw.eventos.model.Evento;
import com.daw.eventos.repository.EventoRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EventoService {

    private final EventoRepository eventoRepository;

    public List<Evento> listar() {
        return eventoRepository.findAll();
    }

    public Evento buscarPorId(Long id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Evento no encontrado"));
    }

    public Evento guardar(Evento evento) {

        if (evento.getFechaFin().isBefore(evento.getFechaInicio())
                || evento.getFechaFin().isEqual(evento.getFechaInicio())) {
            throw new IllegalArgumentException(
                    "La fecha de finalización debe ser posterior a la de inicio");
        }

        if (evento.getAforoMaximo() <= 0) {
            throw new IllegalArgumentException("El aforo debe ser mayor que cero");
        }

        if (evento.getAforoMaximo() > evento.getLugar().getCapacidad()) {
            throw new IllegalArgumentException(
                    "El aforo no puede superar la capacidad del lugar");
        }

        return eventoRepository.save(evento);
    }

    public void eliminar(Long id) {
        eventoRepository.deleteById(id);
    }
}