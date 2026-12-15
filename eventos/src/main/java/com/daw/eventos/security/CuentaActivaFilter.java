package com.daw.eventos.security;

import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

public class CuentaActivaFilter extends OncePerRequestFilter {

    private final UsuarioRepository usuarioRepository;

    public CuentaActivaFilter(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getServletPath();
        return ruta.startsWith("/css/") || ruta.startsWith("/js/") || ruta.startsWith("/img/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // solo afecta a quien tiene sesión; un invitado llega con otro tipo de principal
        if (auth != null && auth.getPrincipal() instanceof UsuarioPrincipal principal) {
            boolean activa = usuarioRepository.findById(principal.getId())
                    .map(Usuario::isActivo)
                    .orElse(false);

            if (!activa) {
                new SecurityContextLogoutHandler().logout(request, response, auth);
                response.sendRedirect(request.getContextPath() + "/login?desactivada");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}