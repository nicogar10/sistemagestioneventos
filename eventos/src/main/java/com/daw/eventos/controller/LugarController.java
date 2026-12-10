package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import com.daw.eventos.model.Lugar;
import com.daw.eventos.service.LugarService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin/lugares")
@RequiredArgsConstructor
public class LugarController {

    private final LugarService lugarService;

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("lugares", lugarService.listar());
        return "lugares/listado";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("lugar", new Lugar());
        return "lugares/formulario";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("lugar", lugarService.buscarPorId(id));
        return "lugares/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute Lugar lugar,
                          BindingResult result) {

        if (result.hasErrors()) {
            return "lugares/formulario";
        }

        lugarService.guardar(lugar);

        return "redirect:/admin/lugares";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id) {
        lugarService.eliminar(id);
        return "redirect:/admin/lugares";
    }
}