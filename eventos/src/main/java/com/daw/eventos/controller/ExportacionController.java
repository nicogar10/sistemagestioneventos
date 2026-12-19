package com.daw.eventos.controller;

import java.time.LocalDate;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.daw.eventos.dto.FiltroAuditoria;
import com.daw.eventos.service.ExportacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class ExportacionController {

    private final ExportacionService exportacionService;

    @PostMapping("/admin/auditoria/exportar")
    public ResponseEntity<byte[]> exportar(@Valid @ModelAttribute("filtro") FiltroAuditoria filtro,
                                           BindingResult errores, @RequestParam long corte) {
        if (errores.hasErrors() || corte < 0) {
            return ResponseEntity.badRequest().build();
        }
        byte[] csv = exportacionService.generarCsv(filtro, corte);
        String nombre = "auditoria-" + LocalDate.now() + ".csv";

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nombre).build().toString())
                .cacheControl(CacheControl.noStore())
                .body(csv);
    }
}
