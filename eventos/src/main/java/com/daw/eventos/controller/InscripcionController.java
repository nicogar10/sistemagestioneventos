package com.daw.eventos.controller;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.daw.eventos.exception.InscripcionException;
import com.daw.eventos.exception.PerfilException;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Asistente;
import com.daw.eventos.model.Ticket;
import com.daw.eventos.security.UsuarioPrincipal;
import com.daw.eventos.service.AuditoriaService;
import com.daw.eventos.service.InscripcionService;
import com.daw.eventos.service.NotificacionService;
import com.daw.eventos.service.PerfilService;

@Controller
public class InscripcionController {

    private static final int TAMANO_PAGINA = 5;

    private final AuditoriaService auditoriaService;
    private final InscripcionService inscripcionService;
    private final NotificacionService notificacionService;
    private final PerfilService perfilService;

    public InscripcionController(AuditoriaService auditoriaService,
            InscripcionService inscripcionService,
            NotificacionService notificacionService, PerfilService perfilService) {
        this.auditoriaService = auditoriaService;
        this.inscripcionService = inscripcionService;
        this.notificacionService = notificacionService;
        this.perfilService = perfilService;
    }

    @PostMapping("/eventos/{eventoId}/inscribir")
    public String inscribir(@PathVariable Long eventoId,
            @AuthenticationPrincipal UsuarioPrincipal principal, RedirectAttributes ra,
            @RequestHeader(value = "Referer", required = false) String referer) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            Asistente asistente = inscripcionService.inscribir(principal.getId(), eventoId);
            notificacionService.confirmarInscripcion(asistente.getId());
            ra.addFlashAttribute("mensaje", "Inscripción confirmada. Tu ticket está en «Mis tickets».");
        } catch (InscripcionException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + destinoSeguro(referer);
    }

    @PostMapping("/eventos/{eventoId}/cancelar")
    public String cancelar(@PathVariable Long eventoId,
            @AuthenticationPrincipal UsuarioPrincipal principal, RedirectAttributes ra,
            @RequestHeader(value = "Referer", required = false) String referer) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            inscripcionService.cancelar(principal.getId(), eventoId);
            ra.addFlashAttribute("mensaje", "Inscripción cancelada.");
        } catch (InscripcionException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + destinoSeguro(referer);
    }

    @GetMapping("/mis-inscripciones")
    public String misInscripciones(@RequestParam(defaultValue = "0") int page,
            @AuthenticationPrincipal UsuarioPrincipal principal, Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        PageRequest pageable = PageRequest.of(Math.max(page, 0), TAMANO_PAGINA,
                Sort.by(Sort.Direction.DESC, "fechaInscripcion"));
        Page<Asistente> resultado = inscripcionService.inscripcionesDelUsuario(principal.getId(), pageable);
        model.addAttribute("page", resultado);
        auditoriaService.registrar(TipoAccion.CONSULTAR, "Asistente", null,
                "Consulta de mis inscripciones. Página " + (resultado.getNumber() + 1L) + ".");
        return "usuario/inscripciones";
    }

    @GetMapping("/mis-tickets")
    public String misTickets(@RequestParam(defaultValue = "0") int page,
            @AuthenticationPrincipal UsuarioPrincipal principal, Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        PageRequest pageable = PageRequest.of(Math.max(page, 0), TAMANO_PAGINA,
                Sort.by(Sort.Direction.DESC, "fechaEmision"));
        Page<Ticket> resultado = inscripcionService.ticketsDelUsuario(principal.getId(), pageable);
        Map<Long, Boolean> validez = new HashMap<>();
        resultado.forEach(t -> validez.put(t.getId(), inscripcionService.ticketValido(t)));
        model.addAttribute("page", resultado);
        model.addAttribute("validez", validez);
        auditoriaService.registrar(TipoAccion.CONSULTAR, "Ticket", null,
                "Consulta de mis tickets. Página " + (resultado.getNumber() + 1L) + ".");
        return "usuario/tickets";
    }

    @GetMapping("/mis-tickets/{id}")
    public String detalleTicket(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioPrincipal principal, Model model, RedirectAttributes ra) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            // Solo devuelve el ticket si es del usuario autenticado
            Ticket ticket = inscripcionService.obtenerTicketPropio(id, principal.getId());
            model.addAttribute("ticket", ticket);
            model.addAttribute("valido", inscripcionService.ticketValido(ticket));
            model.addAttribute("usuario", perfilService.obtener(principal.getId()));
            auditoriaService.registrar(TipoAccion.CONSULTAR, "Ticket", ticket.getId(),
                    "Consulta del detalle de un ticket propio.");
            return "usuario/ticket-detalle";
        } catch (InscripcionException | PerfilException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/mis-tickets";
        }
    }

    /** Solo redirige a rutas internas: se usa el path del Referer, nunca su host. */
    private String destinoSeguro(String referer) {
        String porDefecto = "/mis-inscripciones";
        if (referer == null) {
            return porDefecto;
        }
        try {
            String path = URI.create(referer).getPath();
            if (path != null && path.startsWith("/") && !path.startsWith("//")) {
                return path;
            }
        } catch (IllegalArgumentException e) {
            // referer mal formado
        }
        return porDefecto;
    }
}
