package com.daw.eventos.service;

import java.util.List;
import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Lugar;
import com.daw.eventos.model.Organizador;
import com.daw.eventos.model.EstadoEvento;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.repository.EventoRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EventoService {

    private final EventoRepository eventoRepository;
    private final LugarService lugarService;
    private final OrganizadorService organizadorService;
    private final AuditoriaService auditoriaService;

    public List<Evento> listar() {
        return eventoRepository.findAll();
    }

    public List<Evento> listarPublicados() {
        return eventoRepository.findByEstado(EstadoEvento.PUBLICADO);
    }

    public Evento buscarPorId(Long id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Evento no encontrado"));
    }

    @Transactional
    public Evento guardar(Evento evento) {

        if (evento.getLugar() == null
                || evento.getLugar().getId() == null) {

            throw new IllegalArgumentException(
                    "Debes seleccionar un lugar");
        }

        if (evento.getOrganizador() == null
                || evento.getOrganizador().getId() == null) {

            throw new IllegalArgumentException(
                    "Debes seleccionar un organizador");
        }

        Lugar lugar = lugarService.buscarPorId(
                evento.getLugar().getId());

        Organizador organizador = organizadorService.buscarPorId(
                evento.getOrganizador().getId());

        evento.setLugar(lugar);
        evento.setOrganizador(organizador);

        if (evento.getFechaInicio() == null
                || evento.getFechaFin() == null) {

            throw new IllegalArgumentException(
                    "Las fechas son obligatorias");
        }

        if (!evento.getFechaFin().isAfter(evento.getFechaInicio())) {

            throw new IllegalArgumentException(
                    "La fecha de fin debe ser posterior a la de inicio");
        }

        if (evento.getAforoMaximo() == null
                || evento.getAforoMaximo() <= 0) {

            throw new IllegalArgumentException(
                    "El aforo debe ser mayor que 0");
        }

        if (evento.getAforoMaximo() > lugar.getCapacidad()) {

            throw new IllegalArgumentException(
                    "El aforo supera la capacidad del lugar");
        }

        if (evento.getPrecio() == null
                || evento.getPrecio().signum() < 0) {

            throw new IllegalArgumentException(
                    "El precio no puede ser negativo");
        }

        if (evento.getId() != null) {

            Evento original = buscarPorId(evento.getId());

            evento.setFechaCreacion(original.getFechaCreacion());

        } else {

            evento.setFechaCreacion(null);
        }

        // Guardamos el evento y registramos la operacion
        boolean nuevo = evento.getId() == null;

        Evento guardado = eventoRepository.save(evento);

        auditoriaService.registrar(
                nuevo ? TipoAccion.CREAR : TipoAccion.MODIFICAR,
                "Evento",
                guardado.getId(),
                nuevo ? "Evento creado." : "Evento modificado.");

        return guardado;
    }

    @Transactional
    public void eliminar(Long id) {

        // Comprobamos que el evento existe
        buscarPorId(id);

        eventoRepository.deleteById(id);

        auditoriaService.registrar(
                TipoAccion.ELIMINAR,
                "Evento",
                id,
                "Evento eliminado.");
    }

    public Page<Evento> buscarEventos(
            EstadoEvento estado,
            String nombre,
            String categoria,
            Long lugarId,
            Long organizadorId,
            LocalDate desde,
            LocalDate hasta,
            Pageable pageable) {

        if (nombre != null && nombre.isBlank()) {
            nombre = null;
        }

        if (categoria != null && categoria.isBlank()) {
            categoria = null;
        }

        return eventoRepository.buscarEventos(
                estado,
                nombre,
                categoria,
                lugarId,
                organizadorId,
                desde != null ? desde.atStartOfDay() : null,
                hasta != null ? hasta.plusDays(1).atStartOfDay() : null,
                pageable);
    }

    public List<String> listarCategorias() {
        return eventoRepository.buscarCategorias();
    }
}