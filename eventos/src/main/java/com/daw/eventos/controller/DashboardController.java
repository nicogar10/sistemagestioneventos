package com.daw.eventos.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.daw.eventos.dto.PeriodoResumen;
import com.daw.eventos.exception.PerfilException;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.security.UsuarioPrincipal;
import com.daw.eventos.service.AuditoriaService;
import com.daw.eventos.service.DashboardService;
import com.daw.eventos.service.NotificacionService;
import com.daw.eventos.service.PerfilService;

@Controller
public class DashboardController {

    private final AuditoriaService auditoriaService;
    private final DashboardService dashboardService;
    private final NotificacionService notificacionService;
    private final PerfilService perfilService;

    public DashboardController(AuditoriaService auditoriaService,
            DashboardService dashboardService,
            NotificacionService notificacionService, PerfilService perfilService) {
        this.auditoriaService = auditoriaService;
        this.dashboardService = dashboardService;
        this.notificacionService = notificacionService;
        this.perfilService = perfilService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UsuarioPrincipal principal, Model model) {
        if (principal == null) {
            return "redirect:/login";
        }
        model.addAttribute("usuario", perfilService.obtener(principal.getId()));
        model.addAttribute("resumen", dashboardService.resumen(principal.getId()));
        auditoriaService.registrar(TipoAccion.CONSULTAR, "Dashboard", principal.getId(),
                "Consulta del panel personal.");
        return "usuario/dashboard";
    }

    @PostMapping("/dashboard/resumen")
    public String enviarResumen(@RequestParam PeriodoResumen periodo,
            @AuthenticationPrincipal UsuarioPrincipal principal, RedirectAttributes ra) {
        if (principal == null) {
            return "redirect:/login";
        }
        try {
            Usuario usuario = perfilService.obtener(principal.getId());
            notificacionService.enviarResumen(usuario, periodo);
            ra.addFlashAttribute("mensaje", "Te hemos enviado el resumen " + periodo.getEtiqueta() + " por correo.");
        } catch (PerfilException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/dashboard";
    }
}
