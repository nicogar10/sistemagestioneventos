package com.daw.eventos.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.model.TipoToken;
import org.springframework.beans.factory.annotation.Value;
import java.time.Duration;
import java.util.Optional;

import jakarta.transaction.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final TokenService tokenService;
    private final String baseUrl;
    private final AuditoriaService auditoria;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, EmailService emailService, TokenService tokenService,
            AuditoriaService auditoria, @Value("${app.base-url}") String baseUrl) {
        
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.tokenService = tokenService;
        this.baseUrl = baseUrl;
        this.auditoria = auditoria;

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
        auditoria.registrar(TipoAccion.REGISTRO, "Usuario", guardado.getId(), "Registro por formulario.");
        enviarBienvenida(guardado);
        enviarConfirmacion(guardado);
        return guardado;

    }

    private void enviarBienvenida(Usuario usuario) {

        String nombre = HtmlUtils.htmlEscape(usuario.getNombre());
        String html = "<h2>¡Bienvenido/a, " + nombre + "!</h2>"
                + "<p>Tu cuenta en el Sistema de Gestión de Eventos se ha creado correctamente.</p>";
        if (emailService.enviar(usuario.getEmail(), "Bienvenido/a al Sistema de Gestión de Eventos", html)) {
            auditoria.registrar(TipoAccion.ENVIAR_EMAIL, "Usuario", usuario.getId(), "Envío del correo de bienvenida.");
        }

    }

    private void enviarConfirmacion(Usuario usuario) {

        String token = tokenService.crear(usuario, TipoToken.CONFIRMACION_EMAIL, Duration.ofHours(24));
        String enlace = baseUrl + "/confirmar?token=" + token;
        String html = "<p>Confirma tu cuenta pulsando el enlace (válido 24 horas):</p>"
                + "<p><a href=\"" + enlace + "\">Confirmar mi cuenta</a></p>";
        if (emailService.enviar(usuario.getEmail(), "Confirma tu cuenta", html)) {
            auditoria.registrar(TipoAccion.ENVIAR_EMAIL, "Usuario", usuario.getId(), "Envío del correo de confirmación.");
        }

    }
    
    @Transactional
    public boolean confirmarEmail(String token) {

        Optional<Usuario> usuario = tokenService.consumir(token, TipoToken.CONFIRMACION_EMAIL);

        if (usuario.isEmpty()) {
            return false;
        }

        usuario.get().setEmailConfirmado(true);
        usuarioRepository.save(usuario.get());
        auditoria.registrar(TipoAccion.MODIFICAR, "Usuario", usuario.get().getId(), "Correo confirmado.");
        return true;

    }

    @Transactional
    public void solicitarRecuperacion(String email) {

        Optional<Usuario> encontrado = usuarioRepository.findByEmail(email.trim().toLowerCase());

        if (encontrado.isEmpty() || !encontrado.get().isActivo()) {
            return;
        }

        Usuario usuario = encontrado.get();
        String token = tokenService.crear(usuario, TipoToken.RESET_PASSWORD, Duration.ofHours(1));
        String enlace = baseUrl + "/restablecer?token=" + token;
        String html = "<p>Has pedido restablecer tu contraseña. El enlace es válido 1 hora:</p>"
                + "<p><a href=\"" + enlace + "\">Restablecer contraseña</a></p>"
                + "<p>Si no lo has pedido tú, ignora este correo.</p>";
        if (emailService.enviar(usuario.getEmail(), "Restablecer contraseña", html)) {
            auditoria.registrar(TipoAccion.ENVIAR_EMAIL, "Usuario", usuario.getId(),
                    "Envío del correo de recuperación de contraseña.");
        }

    }

    public boolean tokenRecuperacionValido(String token) {

        return tokenService.esValido(token, TipoToken.RESET_PASSWORD);

    }

    @Transactional
    public boolean restablecerPassword(String token, String nuevaPassword) {

        Optional<Usuario> usuario = tokenService.consumir(token, TipoToken.RESET_PASSWORD);

        if (usuario.isEmpty() || !usuario.get().isActivo()) {
            return false;
        }

        usuario.get().setPassword(passwordEncoder.encode(nuevaPassword));
        usuario.get().setEmailConfirmado(true); 
        usuarioRepository.save(usuario.get());
        auditoria.registrar(TipoAccion.MODIFICAR, "Usuario", usuario.get().getId(), "Contraseña restablecida.");
        return true;
        
    }

    @Transactional
    public Usuario procesarOAuth(String proveedor, String idProveedor, String email, boolean emailVerificado, String nombre, String apellidos, String foto) {

        // 1. ya había entrado antes con este proveedor
        Optional<Usuario> existente = proveedor.equals("google")
                ? usuarioRepository.findByGoogleId(idProveedor)
                : usuarioRepository.findByGithubId(idProveedor);
        if (existente.isPresent()) {
            return existente.get();
        }

        // sin email verificado no se crea ni se vincula nada
        if (email == null || !emailVerificado) {
            throw new IllegalArgumentException("email_no_verificado");
        }
        String emailLimpio = email.trim().toLowerCase();

        // 2. ya hay una cuenta con ese email: se vincula
        Optional<Usuario> porEmail = usuarioRepository.findByEmail(emailLimpio);
        if (porEmail.isPresent()) {
            Usuario u = porEmail.get();
            asignarProveedor(u, proveedor, idProveedor);
            if (!u.isEmailConfirmado()) {
                // quien creó esa cuenta nunca demostró ser dueño del email, así que se anula su contraseña
                u.setEmailConfirmado(true);
                u.setPassword(null);
            }
            Usuario vinculada = usuarioRepository.save(u);
            auditoria.registrar(TipoAccion.MODIFICAR, "Usuario", vinculada.getId(), "Cuenta vinculada a OAuth2.");
            return vinculada;
        }

        // 3. cuenta nueva
        Usuario u = new Usuario();
        u.setEmail(emailLimpio);
        u.setNombre(nombre == null || nombre.isBlank() ? "Usuario" : nombre);
        u.setApellidos(apellidos == null ? "" : apellidos);
        u.setFotoUrl(foto);
        u.setEmailConfirmado(true);
        asignarProveedor(u, proveedor, idProveedor);

        Usuario guardado = usuarioRepository.save(u);
        auditoria.registrar(TipoAccion.REGISTRO, "Usuario", guardado.getId(), "Registro mediante OAuth2.");
        enviarBienvenida(guardado);
        return guardado;
    }

    private void asignarProveedor(Usuario u, String proveedor, String id) {
        if (proveedor.equals("google")) {
            u.setGoogleId(id);
        } else {
            u.setGithubId(id);
        }
    }

    public Optional<Usuario> buscarPorId(Long id) {
        return usuarioRepository.findById(id);
    }

}