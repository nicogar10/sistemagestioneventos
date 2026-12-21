package com.daw.eventos.controller;

import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.security.UsuarioPrincipal;
import com.daw.eventos.service.AdminService;
import com.daw.eventos.service.AdminService.FilaUsuario;
import com.daw.eventos.service.AdminService.ResultadoEstado;
import com.daw.eventos.service.AuditoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final AuditoriaService auditoriaService;

    @GetMapping({"", "/"})
    public String panel(@RequestParam(defaultValue = "0") int pagina,
                        @AuthenticationPrincipal UsuarioPrincipal principal, Model model) {
        Page<FilaUsuario> usuarios = adminService.listarUsuarios(pagina);
        // La transacción de lectura ha terminado. El registro se guarda en otra de escritura.
        auditoriaService.registrar(TipoAccion.CONSULTAR, "Usuario", null,
                "Consulta del listado de usuarios. Página " + (usuarios.getNumber() + 1));
        model.addAttribute("usuarios", usuarios);
        model.addAttribute("usuarioActualId", principal.getId());
        return "admin/index";
    }

    @PostMapping("/usuarios/{id}/{accion:activar|desactivar}")
    public String cambiarEstado(@PathVariable Long id, @PathVariable String accion,
                                @RequestParam(defaultValue = "0") int pagina,
                                @AuthenticationPrincipal UsuarioPrincipal principal,
                                RedirectAttributes redireccion) {
        ResultadoEstado resultado = adminService.cambiarEstado(principal.getId(), id, "activar".equals(accion));
        redireccion.addFlashAttribute(resultado.cambiado() ? "exito" : "aviso", resultado.mensaje());
        redireccion.addAttribute("pagina", Math.max(0, pagina));
        return "redirect:/admin";
    }
}
