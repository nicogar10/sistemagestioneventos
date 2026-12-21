package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.daw.eventos.exception.InscripcionException;
import com.daw.eventos.model.EstadoInscripcion;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.service.AuditoriaService;
import com.daw.eventos.service.GestionInscripcionesService;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin/inscripciones")
@RequiredArgsConstructor
public class GestionInscripcionesController {

    private final GestionInscripcionesService gestion;
    private final AuditoriaService auditoria;

    @GetMapping
    public String listar(@RequestParam(defaultValue = "") String texto,
            @RequestParam(required = false) EstadoInscripcion estado,
            @RequestParam(defaultValue = "0") int pagina, Model model) {
        var filas = gestion.listar(texto.strip(), estado, pagina);
        auditoria.registrar(TipoAccion.CONSULTAR, "Asistente", null,
                "Consulta administrativa de asistentes y tickets. Página " + (filas.getNumber() + 1) + ".");
        model.addAttribute("filas", filas);
        model.addAttribute("texto", texto.strip());
        model.addAttribute("estado", estado == null ? "" : estado.name());
        return "admin/inscripciones";
    }

    @PostMapping("/{id}/{accion:cancelar|reactivar}")
    public String cambiarEstado(@PathVariable Long id, @PathVariable String accion,
            @RequestParam(defaultValue = "") String texto,
            @RequestParam(required = false) EstadoInscripcion estado,
            @RequestParam(defaultValue = "0") int pagina, RedirectAttributes redireccion) {
        boolean reactivar = "reactivar".equals(accion);
        try {
            gestion.cambiarEstado(id, reactivar);
            redireccion.addFlashAttribute("exito", reactivar
                    ? "Inscripción reactivada. El ticket vuelve a ser válido."
                    : "Inscripción cancelada. El ticket ya no es válido.");
        } catch (InscripcionException ex) {
            redireccion.addFlashAttribute("aviso", ex.getMessage());
        }
        if (!texto.isBlank()) {
            redireccion.addAttribute("texto", texto.strip());
        }
        if (estado != null) {
            redireccion.addAttribute("estado", estado.name());
        }
        redireccion.addAttribute("pagina", Math.max(0, pagina));
        return "redirect:/admin/inscripciones";
    }
}
