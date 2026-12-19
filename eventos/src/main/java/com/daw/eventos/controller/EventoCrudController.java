package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;

import com.daw.eventos.model.Evento;
import com.daw.eventos.model.EstadoEvento;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.service.EventoService;
import com.daw.eventos.service.LugarService;
import com.daw.eventos.service.OrganizadorService;
import com.daw.eventos.service.AuditoriaService;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;

@Controller
@RequestMapping("/admin/eventos")
@RequiredArgsConstructor
public class EventoCrudController {

    private final EventoService eventoService;
    private final LugarService lugarService;
    private final OrganizadorService organizadorService;
    private final AuditoriaService auditoriaService;

    @GetMapping
    public String listar(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Long lugarId,
            @RequestParam(required = false) Long organizadorId,
            @RequestParam(required = false) EstadoEvento estado,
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
                Math.max(pagina, 0), 10, sort.and(Sort.by("id")));

        Page<Evento> eventos = eventoService.buscarEventos(
                estado, nombre, categoria, lugarId,
                organizadorId, desde, hasta, pageable);

        model.addAttribute("eventos", eventos.getContent());
        model.addAttribute("pagina", eventos);

        model.addAttribute("categorias", eventoService.listarCategorias());
        model.addAttribute("lugares", lugarService.listar());
        model.addAttribute("organizadores", organizadorService.listar());
        model.addAttribute("estados", EstadoEvento.values());

        model.addAttribute("nombre", nombre);
        model.addAttribute("categoria", categoria);
        model.addAttribute("lugarId", lugarId);
        model.addAttribute("organizadorId", organizadorId);
        model.addAttribute("estado", estado);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("orden", orden);

        // Auditoria de la consulta del listado
        auditoriaService.registrar(
                TipoAccion.CONSULTAR,
                "Evento",
                null,
                "Consulta del listado administrativo de eventos.");

        return "eventos/listado";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("evento", new Evento());

        cargarDatos(model);

        return "eventos/formulario";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {

        model.addAttribute("evento", eventoService.buscarPorId(id));

        cargarDatos(model);

        // Auditoria de la consulta para editar
        auditoriaService.registrar(
                TipoAccion.CONSULTAR,
                "Evento",
                id,
                "Consulta del formulario de edición de un evento.");

        return "eventos/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute Evento evento,
            BindingResult result,
            Model model,
            RedirectAttributes redirect) {

        if (result.hasErrors()) {
            cargarDatos(model);
            return "eventos/formulario";
        }

        try {
            eventoService.guardar(evento);

        } catch (IllegalArgumentException | EntityNotFoundException e) {

            model.addAttribute("error", e.getMessage());

            cargarDatos(model);

            return "eventos/formulario";
        }

        redirect.addFlashAttribute("mensaje",
                "Evento guardado correctamente");

        return "redirect:/admin/eventos";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id,
            RedirectAttributes redirect) {

        try {
            eventoService.eliminar(id);

            redirect.addFlashAttribute("mensaje",
                    "Evento eliminado correctamente");

        } catch (DataIntegrityViolationException e) {

            redirect.addFlashAttribute("error",
                    "No se puede eliminar un evento con registros asociados");
        }

        return "redirect:/admin/eventos";
    }

    private void cargarDatos(Model model) {
        model.addAttribute("lugares", lugarService.listar());
        model.addAttribute("organizadores", organizadorService.listar());
        model.addAttribute("estados", EstadoEvento.values());
    }
}