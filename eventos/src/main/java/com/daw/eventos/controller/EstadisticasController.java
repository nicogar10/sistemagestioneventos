package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.service.AuditoriaService;
import com.daw.eventos.service.EstadisticasService;

import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class EstadisticasController {

    private final EstadisticasService estadisticas;
    private final AuditoriaService auditoria;

    @GetMapping("/admin/estadisticas")
    public String panel(@RequestParam(defaultValue = "7") int periodo, Model model) {
        var resumen = estadisticas.calcular(periodo);
        model.addAttribute("resumen", resumen);
        // Primero calculamos los datos. Esta consulta aparecerá en la siguiente actualización.
        auditoria.registrar(TipoAccion.CONSULTAR, "Estadisticas", null,
                "Consulta del panel de estadísticas. Periodo de " + resumen.dias().size() + " días.");
        return "admin/estadisticas";
    }
}
