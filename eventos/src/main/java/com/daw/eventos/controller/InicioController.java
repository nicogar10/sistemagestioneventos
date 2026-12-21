package com.daw.eventos.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import com.daw.eventos.security.UsuarioPrincipal;

@Controller
public class InicioController {

    @GetMapping("/")
    public String inicio(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return usuario == null ? "redirect:/eventos" : "redirect:/dashboard";
    }
}
