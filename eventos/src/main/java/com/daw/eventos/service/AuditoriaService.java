package com.daw.eventos.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.eventos.dto.FilaAuditoria;
import com.daw.eventos.dto.FiltroAuditoria;
import com.daw.eventos.model.Auditoria;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.AuditoriaRepository;
import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.security.UsuarioPrincipal;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;
    private final UsuarioRepository usuarioRepository;

    // Usar mensajes controlados por la aplicación, nunca contraseñas ni tokens.
    // Si hay una transacción de escritura abierta, el registro participa en ella.
    @Transactional
    public void registrar(TipoAccion accion, String entidad, Long entidadId, String descripcion) {
        Usuario actor = obtenerActor();
        auditoriaRepository.save(new Auditoria(actor, accion, entidad, entidadId, descripcion));
    }

    // Para los eventos de Spring Security usamos la identidad acreditada por el evento.
    @Transactional
    public void registrarAcceso(UsuarioPrincipal principal, TipoAccion accion, String descripcion) {
        Usuario actor = principal == null ? null : buscarActor(principal);
        Long usuarioId = actor == null ? null : actor.getId();
        auditoriaRepository.save(new Auditoria(actor, accion, "Usuario", usuarioId, descripcion));
    }

    // Al pasar de página, los registros creados después de abrir la lista quedan fuera.
    @Transactional(readOnly = true)
    public long obtenerCorte(Long corte) {
        long ultimo = auditoriaRepository.ultimoId();
        return corte == null || corte < 0 ? ultimo : Math.min(corte, ultimo);
    }

    @Transactional(readOnly = true)
    public Page<FilaAuditoria> buscar(FiltroAuditoria filtro, long corte, int pagina) {
        Sort orden = Sort.by("fechaHora", "id");
        if (!"asc".equals(filtro.getOrden())) {
            orden = orden.descending();
        }
        int tamano = 10;
        int numero = (pagina < 0 || pagina > Integer.MAX_VALUE / tamano) ? 0 : pagina;
        PageRequest solicitud = PageRequest.of(numero, tamano, orden);

        // El límite superior excluye la medianoche siguiente e incluye todo el último día.
        LocalDateTime desde = filtro.getDesde() == null ? null : filtro.getDesde().atStartOfDay();
        LocalDate hasta = filtro.getHasta();
        LocalDateTime fin = hasta == null || hasta.equals(LocalDate.of(9999, 12, 31))
                ? null : hasta.plusDays(1).atStartOfDay();
        String actor = filtro.getActor() == null ? "" : filtro.getActor().strip();
        Page<FilaAuditoria> filas = auditoriaRepository.buscar(actor, filtro.getAccion(), desde, fin, corte, solicitud);
        if (numero > 0 && filas.isEmpty()) {
            int ultima = Math.max(0, filas.getTotalPages() - 1);
            filas = auditoriaRepository.buscar(actor, filtro.getAccion(), desde, fin, corte, solicitud.withPage(ultima));
        }
        return filas;
    }

    private Usuario obtenerActor() {
        Authentication sesion = SecurityContextHolder.getContext().getAuthentication();
        if (sesion == null || !sesion.isAuthenticated() || sesion instanceof AnonymousAuthenticationToken) {
            return null;
        }
        // El formulario y OAuth2 usan la misma clase UsuarioPrincipal.
        if (!(sesion.getPrincipal() instanceof UsuarioPrincipal principal)) {
            throw new IllegalStateException("Tipo de usuario autenticado no reconocido");
        }
        return buscarActor(principal);
    }

    private Usuario buscarActor(UsuarioPrincipal principal) {
        return usuarioRepository.findById(principal.getId())
                .orElseThrow(() -> new IllegalStateException("El usuario de la sesión ya no existe"));
    }
}
