package com.daw.eventos.service;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    private Usuario obtenerActor() {
        Authentication sesion = SecurityContextHolder.getContext().getAuthentication();
        if (sesion == null || !sesion.isAuthenticated() || sesion instanceof AnonymousAuthenticationToken) {
            return null;
        }
        // El formulario y OAuth2 usan la misma clase UsuarioPrincipal.
        if (!(sesion.getPrincipal() instanceof UsuarioPrincipal principal)) {
            throw new IllegalStateException("Tipo de usuario autenticado no reconocido");
        }
        return usuarioRepository.findById(principal.getId())
                .orElseThrow(() -> new IllegalStateException("El usuario de la sesión ya no existe"));
    }
}
