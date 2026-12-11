package com.daw.eventos.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.UsuarioRepository;

import jakarta.transaction.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, EmailService emailService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Transactional
    public Usuario registrar(String nombre, String apellidos, String email, String password) {
        String emailLimpio = email.trim().toLowerCase();

        if (usuarioRepository.existsByEmail(emailLimpio)) {
            throw new IllegalArgumentException("Ya existe un usuario con ese email");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(nombre);
        usuario.setApellidos(apellidos);
        usuario.setEmail(emailLimpio);
        usuario.setPassword(passwordEncoder.encode(password));

        Usuario guardado = usuarioRepository.save(usuario);
        enviarBienvenida(guardado);
        return guardado;
    }

    private void enviarBienvenida(Usuario usuario) {
        String nombre = HtmlUtils.htmlEscape(usuario.getNombre());
        String html = "<h2>¡Bienvenido/a, " + nombre + "!</h2>"
                + "<p>Tu cuenta en el Sistema de Gestión de Eventos se ha creado correctamente.</p>";
        emailService.enviar(usuario.getEmail(), "Bienvenido/a al Sistema de Gestión de Eventos", html);
    }

}