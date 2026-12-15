package com.daw.eventos.config;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.daw.eventos.model.Asistente;
import com.daw.eventos.model.EstadoInscripcion;
import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Ticket;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.AsistenteRepository;
import com.daw.eventos.repository.TicketRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import net.datafaker.Faker;

/**
 * Genera 60 asistentes y 60 tickets de prueba con DataFaker.
 * Solo se ejecuta con app.datos-prueba=true y cuando ya existen usuarios y eventos.
 * Respeta la unicidad (usuario, evento) y el aforo máximo de cada evento.
 */
@Component
@ConditionalOnProperty(name = "app.datos-prueba", havingValue = "true")
public class DatosPruebaInscripciones implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosPruebaInscripciones.class);
    private static final int OBJETIVO = 60;

    @PersistenceContext
    private EntityManager em;

    private final AsistenteRepository asistenteRepository;
    private final TicketRepository ticketRepository;

    public DatosPruebaInscripciones(AsistenteRepository asistenteRepository,
            TicketRepository ticketRepository) {
        this.asistenteRepository = asistenteRepository;
        this.ticketRepository = ticketRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        List<Usuario> usuarios = em.createQuery("select u from Usuario u", Usuario.class).getResultList();
        List<Evento> eventos = em.createQuery("select e from Evento e", Evento.class).getResultList();
        if (usuarios.isEmpty() || eventos.isEmpty()) {
            log.warn("Datos de prueba de inscripciones omitidos: faltan usuarios o eventos.");
            return;
        }

        Set<String> usados = new HashSet<>();
        Map<Long, Integer> confirmadasPorEvento = new HashMap<>();
        int existentes = 0;
        for (Asistente a : asistenteRepository.findAll()) {
            existentes++;
            usados.add(a.getUsuario().getId() + "-" + a.getEvento().getId());
            if (a.getEstado() == EstadoInscripcion.CONFIRMADA) {
                confirmadasPorEvento.merge(a.getEvento().getId(), 1, Integer::sum);
            }
        }

        Faker faker = new Faker();
        LocalDateTime ahora = LocalDateTime.now();
        int creados = existentes;
        int intentos = 0;
        while (creados < OBJETIVO && intentos < 5000) {
            intentos++;
            Usuario usuario = usuarios.get(faker.number().numberBetween(0, usuarios.size()));
            Evento evento = eventos.get(faker.number().numberBetween(0, eventos.size()));
            if (!usados.add(usuario.getId() + "-" + evento.getId())) {
                continue; // par usuario-evento ya existente
            }
            boolean cancelada = faker.number().numberBetween(0, 100) < 20;
            int confirmadas = confirmadasPorEvento.getOrDefault(evento.getId(), 0);
            if (!cancelada && evento.getAforoMaximo() != null && confirmadas >= evento.getAforoMaximo()) {
                continue; // aforo completo
            }

            LocalDateTime inscripcion = ahora
                    .minusDays(faker.number().numberBetween(1, 30))
                    .minusMinutes(faker.number().numberBetween(0, 1440));

            Asistente asistente = new Asistente();
            asistente.setUsuario(usuario);
            asistente.setEvento(evento);
            asistente.setFechaInscripcion(inscripcion);
            if (cancelada) {
                LocalDateTime cancelacion = inscripcion.plusHours(faker.number().numberBetween(1, 48));
                asistente.setEstado(EstadoInscripcion.CANCELADA);
                asistente.setFechaCancelacion(cancelacion.isAfter(ahora) ? ahora : cancelacion);
            } else {
                asistente.setEstado(EstadoInscripcion.CONFIRMADA);
                confirmadasPorEvento.merge(evento.getId(), 1, Integer::sum);
            }
            asistente = asistenteRepository.save(asistente);

            Ticket ticket = new Ticket();
            ticket.setAsistente(asistente);
            ticket.setCodigo(UUID.randomUUID().toString());
            ticket.setFechaEmision(inscripcion);
            ticketRepository.save(ticket);
            creados++;
        }
        log.info("Datos de prueba: {} asistentes en total ({} nuevos).", creados, creados - existentes);
    }
}
