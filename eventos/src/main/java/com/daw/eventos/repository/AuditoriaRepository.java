package com.daw.eventos.repository;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.daw.eventos.dto.FilaAuditoria;
import com.daw.eventos.model.Auditoria;
import com.daw.eventos.model.TipoAccion;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    @Query("select coalesce(max(a.id), 0) from Auditoria a")
    long ultimoId();

    // LEFT JOIN conserva las operaciones de invitados. LOCATE busca texto literal.
    @Query("""
            select new com.daw.eventos.dto.FilaAuditoria(
                a.id, a.fechaHora, u.id, a.nombreUsuario, a.accion,
                a.entidad, a.entidadId, a.descripcion)
            from Auditoria a left join a.usuario u
            where a.id <= :corte
              and (:actor = '' or locate(lower(:actor), lower(a.nombreUsuario)) > 0)
              and (:accion is null or a.accion = :accion)
              and (:desde is null or a.fechaHora >= :desde)
              and (:fin is null or a.fechaHora < :fin)
            """)
    Page<FilaAuditoria> buscar(String actor, TipoAccion accion, LocalDateTime desde,
                               LocalDateTime fin, long corte, Pageable pageable);
}
