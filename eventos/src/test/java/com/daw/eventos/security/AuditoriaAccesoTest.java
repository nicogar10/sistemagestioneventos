package com.daw.eventos.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.daw.eventos.model.TipoToken;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.AuditoriaRepository;
import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.service.EmailService;
import com.daw.eventos.service.TokenService;
import com.daw.eventos.service.UsuarioService;

@SpringBootTest
@Transactional
class AuditoriaAccesoTest {

    @Autowired private WebApplicationContext contexto;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private UsuarioService cuentas;
    @Autowired private AuditoriaRepository auditorias;
    @Autowired private PasswordEncoder encoder;
    @Autowired private TokenService tokens;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private EmailService correo;

    private MockMvc mvc;
    private long corte;
    private final String email = UUID.randomUUID() + "@example.invalid";
    private final String clave = UUID.randomUUID().toString();

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        corte = auditorias.ultimoId();
    }

    private Usuario cuentaConfirmada() {
        Usuario u = new Usuario();
        u.setNombre("Inés");
        u.setApellidos("Prueba");
        u.setEmail(email);
        u.setPassword(encoder.encode(clave));
        u.setEmailConfirmado(true);
        return usuarios.saveAndFlush(u);
    }

    private record Fila(String accion, Long actor, Long recurso, String nombre, String descripcion) {}

    private List<Fila> registros() {
        return jdbc.query("""
                select accion, usuario_id, entidad_id, nombre_usuario, descripcion
                from auditorias where id > ? and entidad = 'Usuario' order by id
                """, (rs, i) -> new Fila(rs.getString(1), rs.getObject(2, Long.class),
                rs.getObject(3, Long.class), rs.getString(4), rs.getString(5)), corte);
    }

    @Test
    void inicioYCierrePorFormularioConservanAlActorSinDuplicar() throws Exception {
        Usuario u = cuentaConfirmada();
        var resultado = mvc.perform(post("/login").with(csrf()).param("email", email).param("password", clave))
                .andExpect(redirectedUrl("/")).andReturn();
        var sesion = (MockHttpSession) resultado.getRequest().getSession(false);
        assertNotNull(sesion);
        mvc.perform(post("/logout").session(sesion).with(csrf())).andExpect(redirectedUrl("/"));
        var filas = registros();
        assertEquals(List.of("LOGIN", "LOGOUT"), filas.stream().map(Fila::accion).toList());
        for (Fila fila : filas) {
            assertEquals(u.getId(), fila.actor());
            assertEquals(u.getId(), fila.recurso());
            assertEquals("Inés Prueba", fila.nombre());
            assertFalse(fila.descripcion().contains(clave));
        }
    }

    @Test
    void falloNoAtribuyeUnaIdentidadNiGuardaElCorreo() throws Exception {
        cuentaConfirmada();
        mvc.perform(post("/login").with(csrf()).param("email", email).param("password", clave + "x"))
                .andExpect(redirectedUrl("/login?error"));
        var filas = registros();
        assertEquals(1, filas.size());
        var fallo = filas.getFirst();
        assertEquals("LOGIN_FALLIDO", fallo.accion());
        assertNull(fallo.actor());
        assertNull(fallo.recurso());
        assertEquals("Anónimo", fallo.nombre());
        assertFalse(fallo.descripcion().contains(email));
        assertFalse(fallo.descripcion().contains(clave));
    }

    @Test
    void registroYConfirmacionConCorreoSimuladoYTokenDeUnSoloUso() {
        when(correo.enviar(anyString(), anyString(), anyString())).thenReturn(true);
        Usuario u = cuentas.registrar("Inés", "Prueba", email, clave);
        String token = tokens.crear(u, TipoToken.CONFIRMACION_EMAIL, Duration.ofMinutes(10));
        assertTrue(cuentas.confirmarEmail(token));
        assertFalse(cuentas.confirmarEmail(token));
        var filas = registros();
        assertEquals(List.of("REGISTRO", "ENVIAR_EMAIL", "ENVIAR_EMAIL", "MODIFICAR"),
                filas.stream().map(Fila::accion).toList());
        assertTrue(filas.stream().allMatch(f -> u.getId().equals(f.recurso()) && f.actor() == null));
        assertFalse(filas.toString().contains(token));
        assertFalse(filas.toString().contains(clave));
    }

    @Test
    void restablecimientoNoRegistraEnviosFallidosNiTokens() {
        Usuario u = cuentaConfirmada();
        when(correo.enviar(anyString(), anyString(), anyString())).thenReturn(false);
        cuentas.solicitarRecuperacion(email);
        assertTrue(registros().isEmpty());
        String token = tokens.crear(u, TipoToken.RESET_PASSWORD, Duration.ofMinutes(10));
        String nueva = UUID.randomUUID().toString();
        assertTrue(cuentas.restablecerPassword(token, nueva));
        assertFalse(cuentas.restablecerPassword(token, nueva));
        var filas = registros();
        assertEquals(1, filas.size());
        assertEquals("MODIFICAR", filas.getFirst().accion());
        assertEquals(u.getId(), filas.getFirst().recurso());
        assertFalse(filas.toString().contains(token));
        assertFalse(filas.toString().contains(nueva));
    }

    @Test
    void altaOAuthYEventoDeAccesoSimuladoTienenDistintoActor() {
        String externo = UUID.randomUUID().toString();
        Usuario u = cuentas.procesarOAuth("google", externo, email, true, "Inés", "Prueba", null);
        cuentas.procesarOAuth("google", externo, email, true, "Inés", "Prueba", null);
        var principal = new UsuarioPrincipal(u);
        var acceso = new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "google");
        contexto.publishEvent(new InteractiveAuthenticationSuccessEvent(acceso, getClass()));
        var filas = registros();
        assertEquals(List.of("REGISTRO", "LOGIN"), filas.stream().map(Fila::accion).toList());
        assertNull(filas.getFirst().actor());
        assertEquals(u.getId(), filas.getLast().actor());
        assertFalse(filas.toString().contains(externo));
    }

    @Test
    void vincularProveedorNoDuplicaElAlta() {
        Usuario u = cuentaConfirmada();
        String externo = UUID.randomUUID().toString();
        cuentas.procesarOAuth("github", externo, email, true, "Inés", "Prueba", null);
        var filas = registros();
        assertEquals(1, filas.size());
        assertEquals("MODIFICAR", filas.getFirst().accion());
        assertEquals(u.getId(), filas.getFirst().recurso());
        assertFalse(filas.toString().contains(externo));
    }
}
