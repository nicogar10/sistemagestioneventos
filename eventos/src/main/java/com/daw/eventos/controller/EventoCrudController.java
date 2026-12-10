package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;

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
public class EventoCrudController {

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