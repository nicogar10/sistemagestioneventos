package com.daw.eventos.controller;

import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.service.AdminService;
import com.daw.eventos.service.AdminService.FilaUsuario;
import com.daw.eventos.service.AuditoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final AuditoriaService auditoriaService;

    @GetMapping({"", "/"})
    public String panel(@RequestParam(defaultValue = "0") int pagina, Model model) {
        Page<FilaUsuario> usuarios = adminService.listarUsuarios(pagina);
        // La transacción de lectura ha terminado. El registro se guarda en otra de escritura.
        auditoriaService.registrar(TipoAccion.CONSULTAR, "Usuario", null,
                "Consulta del listado de usuarios. Página " + (usuarios.getNumber() + 1));
        model.addAttribute("usuarios", usuarios);
        return "admin/index";
    }
}
