package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import com.daw.eventos.model.Organizador;
import com.daw.eventos.service.OrganizadorService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin/organizadores")
@RequiredArgsConstructor
public class OrganizadorController {

    private final OrganizadorService organizadorService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("organizadores", organizadorService.listar());
        return "organizadores/listado";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("organizador", new Organizador());
        return "organizadores/formulario";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("organizador", organizadorService.buscarPorId(id));
        return "organizadores/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute Organizador organizador,
                          BindingResult result) {

        if (result.hasErrors()) {
            return "organizadores/formulario";
        }

        organizadorService.guardar(organizador);

        return "redirect:/admin/organizadores";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id) {
        organizadorService.eliminar(id);
        return "redirect:/admin/organizadores";
    }
}