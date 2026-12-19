package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.daw.eventos.dto.RegistroDto;
import com.daw.eventos.service.UsuarioService;

import jakarta.validation.Valid;

@Controller
public class AuthController {
    
    private final UsuarioService usuarioService;

    public AuthController(UsuarioService usuarioService) {

        this.usuarioService = usuarioService;

    }

    @GetMapping("/login")
    public String login() {

        return "auth/login";

    }

    @GetMapping("/registro")
    public String mostrarRegistro(Model model) {

        model.addAttribute("registroDto", new RegistroDto());
        return "auth/registro";

    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registroDto") RegistroDto dto, BindingResult result) {
        
        if (!result.hasFieldErrors("password") && !dto.getPassword().equals(dto.getConfirmarPassword())) {
            result.rejectValue("confirmarPassword", "no.coincide", "Las contraseñas no coinciden");
        }

        if (result.hasErrors()) {
            return "auth/registro";
        }

        try {

            usuarioService.registrar(dto.getNombre(), dto.getApellidos(), dto.getEmail(), dto.getPassword());
        
        } catch (IllegalArgumentException e) {

            result.rejectValue("email", "duplicado", e.getMessage());
            return "auth/registro";
        
        }

        return "redirect:/login?registrado";

    }

    @GetMapping("/confirmar")
    public String confirmar(@RequestParam String token) {
        boolean ok = usuarioService.confirmarEmail(token);
        return ok ? "redirect:/login?confirmado" : "redirect:/login?tokenInvalido";
    }

}