package com.daw.eventos.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.eventos.exception.InscripcionException;
import com.daw.eventos.model.Asistente;
import com.daw.eventos.model.EstadoEvento;
import com.daw.eventos.model.EstadoInscripcion;
import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Ticket;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.GestionInscripcionesRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GestionInscripcionesService {

    private final GestionInscripcionesRepository gestion;
    private final InscripcionService inscripciones;

    public record Fila(Long id, String nombre, String email, String evento, LocalDateTime inicio,
            boolean confirmada, LocalDateTime cambio, String codigoBreve, boolean valido,
            boolean editable) {}

    @Transactional(readOnly = true)
    public Page<Fila> listar(String texto, EstadoInscripcion estado, int pagina) {
        int tamano = 10;
        int numero = pagina < 0 || pagina > Integer.MAX_VALUE / tamano ? 0 : pagina;
        PageRequest solicitud = PageRequest.of(numero, tamano);
        Page<Asistente> filas = gestion.buscar(texto, estado, solicitud);
        // Un cambio de estado puede vaciar la última página del filtro.
        if (numero > 0 && filas.isEmpty()) {
            int ultima = Math.max(0, filas.getTotalPages() - 1);
            filas = gestion.buscar(texto, estado, solicitud.withPage(ultima));
        }
        Map<Long, Ticket> tickets = new HashMap<>();
        if (filas.hasContent()) {
            var ids = filas.stream().map(Asistente::getId).toList();
            for (Ticket ticket : gestion.ticketsDe(ids)) {
                tickets.put(ticket.getAsistente().getId(), ticket);
            }
        }
        return filas.map(a -> fila(a, tickets.get(a.getId())));
    }

    private Fila fila(Asistente a, Ticket ticket) {
        Usuario u = a.getUsuario();
        Evento e = a.getEvento();
        boolean confirmada = a.getEstado() == EstadoInscripcion.CONFIRMADA;
        String codigo = ticket == null ? null : ticket.getCodigo();
        String breve = codigo == null ? null : codigo.substring(0, Math.min(8, codigo.length()));
        return new Fila(a.getId(), u.getNombre() + " " + u.getApellidos(), u.getEmail(),
                e.getNombre(), e.getFechaInicio(), confirmada,
                confirmada ? a.getFechaInscripcion() : a.getFechaCancelacion(),
                breve, ticket != null && inscripciones.ticketValido(ticket),
                disponible(e) && (confirmada || (u.isActivo() && u.isEmailConfirmado())));
    }

    private boolean disponible(Evento evento) {
        return evento.getEstado() == EstadoEvento.PUBLICADO && evento.getFechaInicio() != null
                && evento.getFechaInicio().isAfter(LocalDateTime.now());
    }

    @Transactional
    public void cambiarEstado(Long id, boolean reactivar) {
        Evento evento = gestion.bloquearEvento(id)
                .orElseThrow(() -> new InscripcionException("No se encontró la inscripción."));
        Asistente a = gestion.findById(id)
                .orElseThrow(() -> new InscripcionException("No se encontró la inscripción."));
        if (!disponible(evento)) {
            throw new InscripcionException("Solo se pueden modificar inscripciones de eventos publicados y futuros.");
        }
        Usuario titular = a.getUsuario();
        // La sesión identifica al administrador que audita el servicio original.
        // El titular y su evento se obtienen de la base de datos.
        if (reactivar) {
            if (a.getEstado() != EstadoInscripcion.CANCELADA) {
                throw new InscripcionException("La inscripción ya está confirmada.");
            }
            if (!titular.isActivo() || !titular.isEmailConfirmado()) {
                throw new InscripcionException("La cuenta debe estar activa y tener el correo confirmado.");
            }
            inscripciones.inscribir(titular.getId(), evento.getId());
        } else {
            inscripciones.cancelar(titular.getId(), evento.getId());
        }
    }
}
