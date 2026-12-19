package com.daw.eventos.dto;

import java.time.LocalDateTime;
import com.daw.eventos.model.TipoAccion;

// La consulta usa el nombre guardado en el momento de la operación.
public record FilaAuditoria(Long id, LocalDateTime fechaHora, Long usuarioId,
                            String nombreUsuario, TipoAccion accion, String entidad,
                            Long entidadId, String descripcion) {
}
