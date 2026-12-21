package com.daw.eventos.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import com.daw.eventos.model.Auditoria;
import com.daw.eventos.model.TipoAccion;

// Solo leemos agregados. No hace falta cargar las entidades ni los datos personales.
public interface EstadisticasRepository extends Repository<Auditoria, Long> {

    interface Cuentas {
        long getTotal();
        long getActivas();
    }

    interface PorAccion {
        TipoAccion getAccion();
        long getCantidad();
    }

    interface PorDia {
        LocalDate getDia();
        long getCantidad();
    }

    @Query("""
            select count(u) as total, count(case when u.activo = true then 1 end) as activas
            from Usuario u
            """)
    Cuentas contarCuentas();

    @Query("""
            select a.accion as accion, count(a) as cantidad
            from Auditoria a
            where a.id <= :corte
            group by a.accion
            order by count(a) desc, a.accion
            """)
    List<PorAccion> contarPorAccion(long corte);

    @Query("""
            select cast(a.fechaHora as LocalDate) as dia, count(a) as cantidad
            from Auditoria a
            where a.id <= :corte and a.fechaHora >= :desde and a.fechaHora < :fin
            group by cast(a.fechaHora as LocalDate)
            """)
    List<PorDia> contarPorDia(long corte, LocalDateTime desde, LocalDateTime fin);
}
