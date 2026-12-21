package com.daw.eventos.security;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.service.AuditoriaService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AuditoriaAcceso {

    private final AuditoriaService auditoria;

    // Una sola alta por acceso interactivo, aunque se usen varios proveedores.
    @EventListener
    public void entrada(InteractiveAuthenticationSuccessEvent evento) {
        registrarSesion(evento.getAuthentication(), TipoAccion.LOGIN, "Inicio de sesión.");
    }

    @EventListener
    public void salida(LogoutSuccessEvent evento) {
        // Al cerrar sesión, el contexto puede estar vacío. El evento conserva al actor.
        registrarSesion(evento.getAuthentication(), TipoAccion.LOGOUT, "Cierre de sesión.");
    }

    @EventListener
    public void fallo(AbstractAuthenticationFailureEvent evento) {
        // Un intento fallido no acredita la identidad del titular.
        auditoria.registrarAcceso(null, TipoAccion.LOGIN_FALLIDO, "Intento de acceso fallido.");
    }

    private void registrarSesion(Authentication sesion, TipoAccion accion, String mensaje) {
        if (sesion != null && sesion.getPrincipal() instanceof UsuarioPrincipal principal) {
            auditoria.registrarAcceso(principal, accion, mensaje);
        }
    }
}
