package com.daw.eventos.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import com.daw.eventos.dto.PeriodoResumen;
import com.daw.eventos.exception.PerfilException;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Asistente;
import com.daw.eventos.model.EstadoInscripcion;
import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.AsistenteRepository;

/**
 * Correos de mi módulo. Reutiliza el EmailService (MailJet) de la Persona 1.
 * Si cambia la firma de EmailService, solo hay que tocar las dos llamadas
 * a emailService.enviar(...) de esta clase.
 */
@Service
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final AuditoriaService auditoriaService;
    private final EmailService emailService;
    private final AsistenteRepository asistenteRepository;

    public NotificacionService(AuditoriaService auditoriaService,
            EmailService emailService, AsistenteRepository asistenteRepository) {
        this.auditoriaService = auditoriaService;
        this.emailService = emailService;
        this.asistenteRepository = asistenteRepository;
    }

    /** Confirmación de inscripción. Si el correo falla, la inscripción sigue siendo válida. */
    public void confirmarInscripcion(Long asistenteId) {
        try {
            Asistente asistente = asistenteRepository.findWithUsuarioAndEventoById(asistenteId).orElse(null);
            if (asistente == null) {
                return;
            }
            Usuario usuario = asistente.getUsuario();
            Evento evento = asistente.getEvento();
            String html = "<h2>Inscripción confirmada</h2>"
                    + "<p>Hola " + HtmlUtils.htmlEscape(usuario.getNombre()) + ",</p>"
                    + "<p>Te has inscrito en <strong>" + HtmlUtils.htmlEscape(evento.getNombre()) + "</strong>"
                    + " (" + evento.getFechaInicio().format(FORMATO) + ").</p>"
                    + "<p>Puedes consultar tu ticket en la sección «Mis tickets».</p>";
            boolean enviado = emailService.enviar(usuario.getEmail(),
                    "Inscripción confirmada: " + evento.getNombre(), html);
            if (!enviado) {
                log.warn("No se pudo enviar la confirmación de la inscripción {}", asistenteId);
                return;
            }
        } catch (RuntimeException e) {
            log.warn("Error al preparar o enviar la confirmación de la inscripción {}", asistenteId);
            return;
        }
        registrarEnvio("Asistente", asistenteId, "Correo de confirmación de inscripción enviado.");
    }

    /** Resumen de actividad diario o semanal. Si falla, avisa al usuario. */
    public void enviarResumen(Usuario usuario, PeriodoResumen periodo) {
        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime desde = ahora.minusDays(periodo.getDias());
        Long id = usuario.getId();

        List<Asistente> nuevas = asistenteRepository
                .findByUsuarioIdAndFechaInscripcionAfterOrderByFechaInscripcionDesc(id, desde).stream()
                .filter(a -> a.getEstado() == EstadoInscripcion.CONFIRMADA)
                .toList();
        List<Asistente> canceladas = asistenteRepository
                .findByUsuarioIdAndFechaCancelacionAfterOrderByFechaCancelacionDesc(id, desde);
        List<Asistente> proximos = asistenteRepository
                .findTop3ByUsuarioIdAndEstadoAndEventoFechaInicioAfterOrderByEventoFechaInicioAsc(
                        id, EstadoInscripcion.CONFIRMADA, ahora);

        StringBuilder html = new StringBuilder();
        html.append("<h2>Tu resumen de actividad ").append(periodo.getEtiqueta()).append("</h2>");
        html.append("<p>Hola ").append(HtmlUtils.htmlEscape(usuario.getNombre())).append(",</p>");
        html.append(seccion("Nuevas inscripciones", nuevas));
        html.append(seccion("Inscripciones canceladas", canceladas));
        html.append(seccion("Próximos eventos", proximos));

        boolean enviado = emailService.enviar(usuario.getEmail(),
                "Resumen de actividad " + periodo.getEtiqueta(), html.toString());
        if (!enviado) {
            throw new PerfilException("No se ha podido enviar el correo. Inténtalo más tarde.");
        }
        registrarEnvio("Usuario", id, "Resumen de actividad " + periodo.getEtiqueta() + " enviado.");
    }

    // Un correo aceptado por el servidor no se puede deshacer ni debe enviarse dos veces.
    private void registrarEnvio(String entidad, Long id, String descripcion) {
        try {
            auditoriaService.registrar(TipoAccion.ENVIAR_EMAIL, entidad, id, descripcion);
        } catch (RuntimeException e) {
            log.error("Correo enviado sin poder registrar la auditoría de {} {}", entidad, id, e);
        }
    }

    private String seccion(String titulo, List<Asistente> items) {
        StringBuilder sb = new StringBuilder("<h3>").append(titulo).append("</h3>");
        if (items.isEmpty()) {
            return sb.append("<p>Sin actividad.</p>").toString();
        }
        sb.append("<ul>");
        for (Asistente a : items) {
            sb.append("<li>").append(HtmlUtils.htmlEscape(a.getEvento().getNombre()))
                    .append(" — ").append(a.getEvento().getFechaInicio().format(FORMATO)).append("</li>");
        }
        return sb.append("</ul>").toString();
    }
}
