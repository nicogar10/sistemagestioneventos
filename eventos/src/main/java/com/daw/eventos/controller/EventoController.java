package com.daw.eventos.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.daw.eventos.model.Evento;
import com.daw.eventos.model.EstadoEvento;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.security.UsuarioPrincipal;
import com.daw.eventos.service.EventoService;
import com.daw.eventos.service.InscripcionService;
import com.daw.eventos.service.LugarService;
import com.daw.eventos.service.OrganizadorService;
import com.daw.eventos.service.OpenMeteoService;
import com.daw.eventos.service.GoogleMapsService;
import com.daw.eventos.service.AuditoriaService;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/eventos")
@RequiredArgsConstructor
public class EventoController {

    private final EventoService eventoService;
    private final InscripcionService inscripcionService;
    private final LugarService lugarService;
    private final OrganizadorService organizadorService;
    private final OpenMeteoService openMeteoService;
    private final GoogleMapsService googleMapsService;
    private final AuditoriaService auditoriaService;

    @GetMapping
    public String catalogo(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Long lugarId,
            @RequestParam(required = false) Long organizadorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(defaultValue = "fechaAsc") String orden,
            @RequestParam(defaultValue = "0") int pagina,
            Model model) {

        Sort sort = switch (orden) {
            case "fechaDesc" -> Sort.by("fechaInicio").descending();
            case "precioAsc" -> Sort.by("precio").ascending();
            case "precioDesc" -> Sort.by("precio").descending();
            case "nombre" -> Sort.by("nombre").ascending();
            default -> Sort.by("fechaInicio").ascending();
        };

        PageRequest pageable = PageRequest.of(
                Math.max(pagina, 0), 6, sort.and(Sort.by("id")));

        Page<Evento> eventos = eventoService.buscarEventos(
                EstadoEvento.PUBLICADO,
                nombre,
                categoria,
                lugarId,
                organizadorId,
                desde,
                hasta,
                pageable);

        model.addAttribute("eventos", eventos.getContent());
        model.addAttribute("pagina", eventos);

        model.addAttribute("categorias", eventoService.listarCategorias());
        model.addAttribute("lugares", lugarService.listar());
        model.addAttribute("organizadores", organizadorService.listar());

        model.addAttribute("nombre", nombre);
        model.addAttribute("categoria", categoria);
        model.addAttribute("lugarId", lugarId);
        model.addAttribute("organizadorId", organizadorId);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("orden", orden);

        // Auditoria de la consulta del catalogo
        auditoriaService.registrar(
                TipoAccion.CONSULTAR,
                "Evento",
                null,
                "Consulta del catálogo público de eventos.");

        return "eventos/catalogo";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id,
            @AuthenticationPrincipal UsuarioPrincipal principal, Model model) {

        Evento evento;

        try {

            evento = eventoService.buscarPorId(id);

        } catch (EntityNotFoundException e) {

            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        if (evento.getEstado() != EstadoEvento.PUBLICADO) {

            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        model.addAttribute("evento", evento);

        // El servicio vuelve a comprobar el aforo al confirmar la inscripción.
        long ocupadas = inscripcionService.plazasOcupadas(id);
        boolean inscrito = principal != null && inscripcionService.estaInscrito(principal.getId(), id);
        model.addAttribute("inscrito", inscrito);
        model.addAttribute("plazasLibres", Math.max(0L, evento.getAforoMaximo() - ocupadas));
        model.addAttribute("inicioPendiente", evento.getFechaInicio().isAfter(LocalDateTime.now()));

        model.addAttribute("meteorologia",
                openMeteoService.obtenerPrevision(evento));

        model.addAttribute("mapaUrl",
                googleMapsService.generarMapa(evento.getLugar()));

        // Auditoria de la consulta del detalle
        auditoriaService.registrar(
                TipoAccion.CONSULTAR,
                "Evento",
                evento.getId(),
                "Consulta del detalle de un evento.");

        return "eventos/detalle";
    }
}