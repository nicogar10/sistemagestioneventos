package com.daw.eventos.service;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.eventos.exception.InscripcionException;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Asistente;
import com.daw.eventos.model.EstadoEvento;
import com.daw.eventos.model.EstadoInscripcion;
import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Ticket;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.AsistenteRepository;
import com.daw.eventos.repository.TicketRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

@Service
public class InscripcionService {

    private final AuditoriaService auditoriaService;
    private final AsistenteRepository asistenteRepository;
    private final TicketRepository ticketRepository;

    @PersistenceContext
    private EntityManager em;

    public InscripcionService(AuditoriaService auditoriaService,
            AsistenteRepository asistenteRepository,
            TicketRepository ticketRepository) {
        this.auditoriaService = auditoriaService;
        this.asistenteRepository = asistenteRepository;
        this.ticketRepository = ticketRepository;
    }

    /**
     * Inscribe al usuario en el evento y genera su ticket (misma transacción).
     * Bloquea la fila del evento para que dos inscripciones simultáneas
     * no superen el aforo.
     */
    @Transactional
    public Asistente inscribir(Long usuarioId, Long eventoId) {
        Evento evento = em.find(Evento.class, eventoId, LockModeType.PESSIMISTIC_WRITE);
        if (evento == null) {
            throw new InscripcionException("El evento no existe.");
        }
        if (evento.getEstado() != EstadoEvento.PUBLICADO) {
            throw new InscripcionException("El evento no está disponible para inscripciones.");
        }
        if (evento.getFechaInicio() != null && !evento.getFechaInicio().isAfter(LocalDateTime.now())) {
            throw new InscripcionException("El evento ya ha comenzado.");
        }

        Usuario usuario = em.find(Usuario.class, usuarioId);
        if (usuario == null) {
            throw new InscripcionException("El usuario no existe.");
        }

        Asistente asistente = asistenteRepository
                .findByUsuarioIdAndEventoId(usuarioId, eventoId)
                .orElse(null);

        if (asistente != null && asistente.getEstado() == EstadoInscripcion.CONFIRMADA) {
            throw new InscripcionException("Ya estás inscrito en este evento.");
        }

        if (!hayAforoDisponible(evento)) {
            throw new InscripcionException("No quedan plazas disponibles.");
        }

        boolean reactivada = asistente != null;
        LocalDateTime ahora = LocalDateTime.now();
        if (asistente == null) {
            asistente = new Asistente();
            asistente.setUsuario(usuario);
            asistente.setEvento(evento);
        }
        // Nueva inscripción o reactivación de una cancelada
        asistente.setEstado(EstadoInscripcion.CONFIRMADA);
        asistente.setFechaInscripcion(ahora);
        asistente.setFechaCancelacion(null);
        asistente = asistenteRepository.save(asistente);

        // El alta, la emisión de ticket y sus registros se confirman juntos.
        String descripcion = reactivada ? "Inscripción reactivada" : "Inscripción confirmada";
        auditoriaService.registrar(TipoAccion.INSCRIBIR, "Asistente", asistente.getId(),
                descripcion + " en el evento " + eventoId + ".");
        crearTicketSiNoExiste(asistente);
        return asistente;
    }

    /** Cancela la inscripción propia. El ticket se conserva pero deja de ser válido. */
    @Transactional
    public void cancelar(Long usuarioId, Long eventoId) {
        Asistente asistente = asistenteRepository
                .findByUsuarioIdAndEventoId(usuarioId, eventoId)
                .orElseThrow(() -> new InscripcionException("No estás inscrito en este evento."));

        if (asistente.getEstado() == EstadoInscripcion.CANCELADA) {
            throw new InscripcionException("La inscripción ya está cancelada.");
        }
        asistente.setEstado(EstadoInscripcion.CANCELADA);
        asistente.setFechaCancelacion(LocalDateTime.now());
        asistenteRepository.save(asistente);
        auditoriaService.registrar(TipoAccion.CANCELAR, "Asistente", asistente.getId(),
                "Inscripción cancelada en el evento " + eventoId + ".");
    }

    @Transactional(readOnly = true)
    public long plazasOcupadas(Long eventoId) {
        return asistenteRepository.countByEventoIdAndEstado(eventoId, EstadoInscripcion.CONFIRMADA);
    }

    @Transactional(readOnly = true)
    public boolean estaInscrito(Long usuarioId, Long eventoId) {
        return asistenteRepository.findByUsuarioIdAndEventoId(usuarioId, eventoId)
                .map(a -> a.getEstado() == EstadoInscripcion.CONFIRMADA)
                .orElse(false);
    }

    /** Ticket solo si pertenece al usuario; si no, se trata como inexistente. */
    @Transactional(readOnly = true)
    public Ticket obtenerTicketPropio(Long ticketId, Long usuarioId) {
        return ticketRepository.findByIdAndAsistenteUsuarioId(ticketId, usuarioId)
                .orElseThrow(() -> new InscripcionException("Ticket no encontrado."));
    }

    @Transactional(readOnly = true)
    public Page<Ticket> ticketsDelUsuario(Long usuarioId, Pageable pageable) {
        return ticketRepository.findByAsistenteUsuarioId(usuarioId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Asistente> inscripcionesDelUsuario(Long usuarioId, Pageable pageable) {
        return asistenteRepository.findByUsuarioId(usuarioId, pageable);
    }

    /** Un ticket es válido si la inscripción está confirmada, el evento publicado y no ha empezado. */
    public boolean ticketValido(Ticket ticket) {
        Asistente a = ticket.getAsistente();
        Evento e = a.getEvento();
        return a.getEstado() == EstadoInscripcion.CONFIRMADA
                && e.getEstado() == EstadoEvento.PUBLICADO
                && e.getFechaInicio() != null
                && e.getFechaInicio().isAfter(LocalDateTime.now());
    }

    private boolean hayAforoDisponible(Evento evento) {
        if (evento.getAforoMaximo() == null) {
            return true;
        }
        long ocupadas = asistenteRepository
                .countByEventoIdAndEstado(evento.getId(), EstadoInscripcion.CONFIRMADA);
        return ocupadas < evento.getAforoMaximo();
    }

    private void crearTicketSiNoExiste(Asistente asistente) {
        if (ticketRepository.findByAsistenteId(asistente.getId()).isPresent()) {
            return;
        }
        Ticket ticket = new Ticket();
        ticket.setAsistente(asistente);
        ticket.setCodigo(UUID.randomUUID().toString());
        ticket.setFechaEmision(LocalDateTime.now());
        Ticket guardado = ticketRepository.save(ticket);
        auditoriaService.registrar(TipoAccion.CREAR, "Ticket", guardado.getId(),
                "Ticket emitido para la inscripción " + asistente.getId() + ".");
    }
}