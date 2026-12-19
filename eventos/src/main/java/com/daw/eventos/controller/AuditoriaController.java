package com.daw.eventos.controller;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import com.daw.eventos.dto.FilaAuditoria;
import com.daw.eventos.dto.FiltroAuditoria;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.service.AuditoriaService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    @GetMapping("/admin/auditoria")
    public String listar(@Valid @ModelAttribute("filtro") FiltroAuditoria filtro,
                         BindingResult errores,
                         @RequestParam(defaultValue = "0") int pagina,
                         @RequestParam(required = false) Long corte, Model model) {
        model.addAttribute("acciones", TipoAccion.values());
        if (errores.hasErrors()) {
            String mensaje = errores.hasFieldErrors("rangoValido")
                    ? "Revisa las fechas. La fecha inicial debe ser anterior o igual a la final."
                    : "Revisa los filtros y selecciona valores válidos.";
            model.addAttribute("errorFiltros", mensaje);
            return "admin/auditoria";
        }

        long limite = auditoriaService.obtenerCorte(corte);
        Page<FilaAuditoria> registros = auditoriaService.buscar(filtro, limite, pagina);
        model.addAttribute("registros", registros);
        model.addAttribute("corte", limite);
        auditoriaService.registrar(TipoAccion.CONSULTAR, "Auditoria", null,
                "Consulta del historial de auditoría. Página " + (registros.getNumber() + 1));
        return "admin/auditoria";
    }
}
