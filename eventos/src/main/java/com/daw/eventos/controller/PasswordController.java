package com.daw.eventos.controller;

import com.daw.eventos.dto.RestablecerPasswordDto;
import com.daw.eventos.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PasswordController {

    private final UsuarioService usuarioService;

    public PasswordController(UsuarioService usuarioService) {
        
        this.usuarioService = usuarioService;

    }

    @GetMapping("/recuperar")
    public String mostrarRecuperar() {

        return "auth/recuperar";

    }

    @PostMapping("/recuperar")
    public String recuperar(@RequestParam String email) {

        usuarioService.solicitarRecuperacion(email);

        return "redirect:/recuperar?enviado";

    }

    @GetMapping("/restablecer")
    public String mostrarRestablecer(@RequestParam String token, Model model) {

        if (!usuarioService.tokenRecuperacionValido(token)) {
            return "redirect:/login?tokenInvalido";
        }

        RestablecerPasswordDto dto = new RestablecerPasswordDto();
        dto.setToken(token);
        model.addAttribute("restablecerDto", dto);

        return "auth/restablecer";

    }

    @PostMapping("/restablecer")
    public String restablecer(@Valid @ModelAttribute("restablecerDto") RestablecerPasswordDto dto, BindingResult result) {

        if (!result.hasFieldErrors("password") && !dto.getPassword().equals(dto.getConfirmarPassword())) {
            result.rejectValue("confirmarPassword", "no.coincide", "Las contraseñas no coinciden");
        }

        if (result.hasErrors()) {
            return "auth/restablecer";
        }

        if (!usuarioService.restablecerPassword(dto.getToken(), dto.getPassword())) {
            return "redirect:/login?tokenInvalido";
        }

        return "redirect:/login?passwordCambiada";

    }

}