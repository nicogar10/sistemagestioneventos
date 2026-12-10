package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import com.daw.eventos.model.Evento;
import com.daw.eventos.model.EstadoEvento;
import com.daw.eventos.service.EventoService;
import com.daw.eventos.service.LugarService;
import com.daw.eventos.service.OrganizadorService;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin/eventos")
@RequiredArgsConstructor
public class EventoController {

    private final EventoService eventoService;
    private final LugarService lugarService;
    private final OrganizadorService organizadorService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("eventos", eventoService.listar());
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
        return "eventos/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute Evento evento,
                          BindingResult result, Model model) {

        if (result.hasErrors()) {
            cargarDatos(model);
            return "eventos/formulario";
        }

        try {

            evento.setLugar(
                lugarService.buscarPorId(evento.getLugar().getId())
            );

            evento.setOrganizador(
                organizadorService.buscarPorId(evento.getOrganizador().getId())
            );

            if (evento.getId() != null) {
                Evento original = eventoService.buscarPorId(evento.getId());
                evento.setFechaCreacion(original.getFechaCreacion());
            } else {
                evento.setFechaCreacion(null);
            }

            eventoService.guardar(evento);

        } catch (IllegalArgumentException | EntityNotFoundException e) {
            model.addAttribute("error", e.getMessage());
            cargarDatos(model);
            return "eventos/formulario";
        }

        return "redirect:/admin/eventos";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id) {
        eventoService.eliminar(id);
        return "redirect:/admin/eventos";
    }

    private void cargarDatos(Model model) {
        model.addAttribute("lugares", lugarService.listar());
        model.addAttribute("organizadores", organizadorService.listar());
        model.addAttribute("estados", EstadoEvento.values());
    }
}