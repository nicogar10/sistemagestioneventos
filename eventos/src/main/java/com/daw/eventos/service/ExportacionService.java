package com.daw.eventos.service;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.eventos.dto.FilaAuditoria;
import com.daw.eventos.dto.FiltroAuditoria;
import com.daw.eventos.model.TipoAccion;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ExportacionService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS");
    private static final Pattern FORMULA = Pattern.compile("^[\\p{Z}\\p{Cc}\\p{Cf}]*[=+@\\-＝＋＠－]");
    private final AuditoriaService auditoriaService;

    @Transactional
    public byte[] generarCsv(FiltroAuditoria filtro, long corte) {
        long limite = auditoriaService.obtenerCorte(corte);
        // BOM de UTF-8 y separador habitual en Excel con configuración española.
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("id;fecha_hora;usuario_id;nombre_usuario;accion;entidad;entidad_id;descripcion\r\n");

        // El historial ya sabe filtrar y ordenar. Siempre empezamos por la primera página.
        int numero = 0;
        long total = 0;
        Page<FilaAuditoria> pagina;
        do {
            pagina = auditoriaService.buscar(filtro, limite, numero);
            for (FilaAuditoria fila : pagina) {
                csv.append(fila.id()).append(';')
                   .append(FECHA.format(fila.fechaHora())).append(';')
                   .append(fila.usuarioId() == null ? "" : fila.usuarioId().toString()).append(';')
                   .append(texto(fila.nombreUsuario())).append(';')
                   .append(fila.accion().name()).append(';')
                   .append(texto(fila.entidad())).append(';')
                   .append(fila.entidadId() == null ? "" : fila.entidadId().toString()).append(';')
                   .append(texto(fila.descripcion())).append("\r\n");
                total++;
            }
            numero++;
        } while (pagina.hasNext());

        // El registro de esta exportación queda fuera del archivo que acabamos de generar.
        auditoriaService.registrar(TipoAccion.EXPORTAR, "Auditoria", null,
                "CSV de auditoría generado con " + total + (total == 1 ? " registro." : " registros."));
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String texto(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "";
        }
        // El apóstrofo indica a la hoja de cálculo que debe tratar la celda como texto.
        if (FORMULA.matcher(valor).find() || "\t\r\n".indexOf(valor.charAt(0)) >= 0) {
            valor = "'" + valor;
        }
        // Las comillas dobles protegen los separadores y los saltos de línea internos.
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }
}
