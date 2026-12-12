package com.daw.eventos.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.daw.eventos.security.UsuarioPrincipal;
import com.daw.eventos.service.UsuarioService;

@ControllerAdvice
public class UsuarioActualAdvice {

    private final UsuarioService usuarioService;

    public UsuarioActualAdvice(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // nombre del usuario o null si es invitado
    @ModelAttribute("usuarioNombre")
    public String usuarioNombre(@AuthenticationPrincipal UsuarioPrincipal principal) {
        if (principal == null) {
            return null;
        }
        return usuarioService.buscarPorId(principal.getId())
                .map(u -> u.getNombre() + " " + u.getApellidos())
                .orElse(null);
    }

    @ModelAttribute("esAdmin")
    public boolean esAdmin(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return principal != null && principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}