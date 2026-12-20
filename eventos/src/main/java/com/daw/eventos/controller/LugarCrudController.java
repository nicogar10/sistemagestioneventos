package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;

import com.daw.eventos.model.Lugar;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.service.LugarService;
import com.daw.eventos.service.AuditoriaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import jakarta.persistence.EntityNotFoundException;

@Controller
@RequestMapping("/admin/lugares")
@RequiredArgsConstructor
public class LugarCrudController {

    private final LugarService lugarService;
    private final AuditoriaService auditoriaService;

    @GetMapping
    public String listar(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String ciudad,
            @RequestParam(required = false) String provincia,
            @RequestParam(defaultValue = "nombre") String orden,
            @RequestParam(defaultValue = "0") int pagina,
            Model model) {

        Sort sort = switch (orden) {
            case "ciudad" -> Sort.by("ciudad").ascending();
            case "capacidadAsc" -> Sort.by("capacidad").ascending();
            case "capacidadDesc" -> Sort.by("capacidad").descending();
            default -> Sort.by("nombre").ascending();
        };

        PageRequest pageable = PageRequest.of(
                Math.max(pagina, 0), 10, sort.and(Sort.by("id")));

        Page<Lugar> lugares = lugarService.buscarLugares(
                nombre, ciudad, provincia, pageable);

        model.addAttribute("lugares", lugares.getContent());
        model.addAttribute("pagina", lugares);

        model.addAttribute("nombre", nombre);
        model.addAttribute("ciudad", ciudad);
        model.addAttribute("provincia", provincia);
        model.addAttribute("orden", orden);

        // Auditoria de la consulta del listado
        auditoriaService.registrar(
                TipoAccion.CONSULTAR,
                "Lugar",
                null,
                "Consulta del listado administrativo de lugares.");

        return "lugares/listado";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        model.addAttribute("lugar", new Lugar());

        return "lugares/formulario";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {

        model.addAttribute("lugar",
                lugarService.buscarPorId(id));

        // Auditoria de la consulta para editar
        auditoriaService.registrar(
                TipoAccion.CONSULTAR,
                "Lugar",
                id,
                "Consulta del formulario de edición de un lugar.");

        return "lugares/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute Lugar lugar,
            BindingResult result,
            Model model,
            RedirectAttributes redirect) {

        if (result.hasErrors()) {

            return "lugares/formulario";
        }

        try {

            lugarService.guardar(lugar);

        } catch (IllegalArgumentException | EntityNotFoundException e) {

            model.addAttribute("error", e.getMessage());

            return "lugares/formulario";
        }

        redirect.addFlashAttribute("mensaje",
                "Lugar guardado correctamente");

        return "redirect:/admin/lugares";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id,
            RedirectAttributes redirect) {

        try {
            lugarService.eliminar(id);

            redirect.addFlashAttribute("mensaje",
                    "Lugar eliminado correctamente");

        } catch (DataIntegrityViolationException e) {
            redirect.addFlashAttribute("error",
                    "No se puede eliminar un lugar con eventos asociados");
        }

        return "redirect:/admin/lugares";
    }
}