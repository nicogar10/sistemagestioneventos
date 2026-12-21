package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;

import com.daw.eventos.model.Organizador;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.service.OrganizadorService;
import com.daw.eventos.service.AuditoriaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@Controller
@RequestMapping("/admin/organizadores")
@RequiredArgsConstructor
public class OrganizadorCrudController {

    private final OrganizadorService organizadorService;
    private final AuditoriaService auditoriaService;

    @GetMapping
    public String listar(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "nombreAsc") String orden,
            @RequestParam(defaultValue = "0") int pagina,
            Model model) {

        Sort sort = switch (orden) {
            case "nombreDesc" -> Sort.by("nombre").descending();
            case "email" -> Sort.by("email").ascending();
            default -> Sort.by("nombre").ascending();
        };

        PageRequest pageable = PageRequest.of(
                Math.max(pagina, 0), 10, sort.and(Sort.by("id")));

        Page<Organizador> organizadores =
                organizadorService.buscarOrganizadores(
                        nombre, email, pageable);

        model.addAttribute("organizadores", organizadores.getContent());
        model.addAttribute("pagina", organizadores);

        model.addAttribute("nombre", nombre);
        model.addAttribute("email", email);
        model.addAttribute("orden", orden);

        // Auditoria de la consulta del listado
        auditoriaService.registrar(
                TipoAccion.CONSULTAR,
                "Organizador",
                null,
                "Consulta del listado administrativo de organizadores.");

        return "organizadores/listado";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        model.addAttribute("organizador", new Organizador());

        return "organizadores/formulario";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {

        model.addAttribute("organizador",
                organizadorService.buscarPorId(id));

        // Auditoria de la consulta para editar
        auditoriaService.registrar(
                TipoAccion.CONSULTAR,
                "Organizador",
                id,
                "Consulta del formulario de edición de un organizador.");

        return "organizadores/formulario";
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute Organizador organizador,
            BindingResult result,
            RedirectAttributes redirect) {

        if (result.hasErrors()) {

            return "organizadores/formulario";
        }

        organizadorService.guardar(organizador);

        redirect.addFlashAttribute("mensaje",
                "Organizador guardado correctamente");

        return "redirect:/admin/organizadores";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id,
            RedirectAttributes redirect) {

        try {
            organizadorService.eliminar(id);

            redirect.addFlashAttribute("mensaje",
                    "Organizador eliminado correctamente");

        } catch (DataIntegrityViolationException e) {
            redirect.addFlashAttribute("error",
                    "No se puede eliminar un organizador con eventos asociados");
        }

        return "redirect:/admin/organizadores";
    }
}