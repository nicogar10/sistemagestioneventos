package com.daw.eventos.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.daw.eventos.dto.PerfilForm;
import com.daw.eventos.exception.PerfilException;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.security.UsuarioPrincipal;
import com.daw.eventos.service.AuditoriaService;
import com.daw.eventos.service.PerfilService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/perfil")
public class PerfilController {

    private final AuditoriaService auditoriaService;
    private final PerfilService perfilService;

    public PerfilController(AuditoriaService auditoriaService,
            PerfilService perfilService) {
        this.auditoriaService = auditoriaService;
        this.perfilService = perfilService;
    }

    @GetMapping
    public String ver(@AuthenticationPrincipal UsuarioPrincipal principal, Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        Usuario usuario = perfilService.obtener(principal.getId());
        PerfilForm form = new PerfilForm();
        form.setNombre(usuario.getNombre());
        form.setApellidos(usuario.getApellidos());
        model.addAttribute("usuario", usuario);
        model.addAttribute("perfilForm", form);
        auditoriaService.registrar(TipoAccion.CONSULTAR, "Usuario", usuario.getId(),
                "Consulta del perfil propio.");
        return "usuario/perfil";
    }

    @PostMapping("/datos")
    public String guardarDatos(@Valid @ModelAttribute("perfilForm") PerfilForm form,
            BindingResult resultado, @AuthenticationPrincipal UsuarioPrincipal principal,
            Model model, RedirectAttributes ra) {
        if (principal == null) {
            return "redirect:/login";
        }
        if (resultado.hasErrors()) {
            model.addAttribute("usuario", perfilService.obtener(principal.getId()));
            return "usuario/perfil";
        }
        try {
            perfilService.actualizarDatos(principal.getId(), form);
            ra.addFlashAttribute("mensaje", "Datos actualizados correctamente.");
        } catch (PerfilException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/perfil";
    }

    @PostMapping("/foto")
    public String subirFoto(@RequestParam("archivo") MultipartFile archivo,
            @AuthenticationPrincipal UsuarioPrincipal principal, RedirectAttributes ra) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            perfilService.subirFoto(principal.getId(), archivo);
            ra.addFlashAttribute("mensaje", "Foto de perfil actualizada.");
        } catch (PerfilException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/perfil";
    }

    @PostMapping("/foto-aleatoria")
    public String fotoAleatoria(@AuthenticationPrincipal UsuarioPrincipal principal,
            RedirectAttributes ra) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            perfilService.fotoAleatoria(principal.getId());
            ra.addFlashAttribute("mensaje", "Foto de perfil actualizada con Random User.");
        } catch (PerfilException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/perfil";
    }
}
