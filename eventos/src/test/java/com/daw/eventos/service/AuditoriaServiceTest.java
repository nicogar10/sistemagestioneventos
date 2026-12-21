package com.daw.eventos.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import com.daw.eventos.model.Auditoria;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.AuditoriaRepository;
import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.security.UsuarioPrincipal;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class AuditoriaServiceTest {
    @Autowired private AuditoriaService servicio;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private AuditoriaRepository auditorias;
    @Autowired private EntityManager em;

    @AfterEach
    void limpiarSesion() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registraActorYConservaNombreAlCambiarPerfil() {
        Usuario ana = new Usuario();
        ana.setNombre("Ana");
        ana.setApellidos("Gil");
        ana.setEmail(UUID.randomUUID() + "@example.invalid");
        ana.setEmailConfirmado(true);
        ana = usuarios.save(ana);
        UsuarioPrincipal principal = new UsuarioPrincipal(ana);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));

        String mensaje = "Creación de prueba " + UUID.randomUUID();
        servicio.registrar(TipoAccion.CREAR, "Evento", 42L, mensaje);
        ana.setNombre("Andrea");
        Auditoria registro = leerRegistro(mensaje);
        assertEquals(ana.getId(), registro.getUsuario().getId());
        assertEquals("Ana Gil", registro.getNombreUsuario());
        assertEquals(TipoAccion.CREAR, registro.getAccion());
        assertEquals("Evento", registro.getEntidad());
        assertEquals(42L, registro.getEntidadId());
        assertNotNull(registro.getFechaHora());
    }

    @Test
    void registraConsultaAnonimaSinUsuarioNiRecursoConcreto() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "test", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
        String mensaje = "Consulta de prueba " + UUID.randomUUID();
        servicio.registrar(TipoAccion.CONSULTAR, "Evento", null, mensaje);
        Auditoria registro = leerRegistro(mensaje);
        assertNull(registro.getUsuario());
        assertEquals("Anónimo", registro.getNombreUsuario());
        assertNull(registro.getEntidadId());
    }

    @Test
    void rechazaUnaEntidadVacia() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrar(TipoAccion.CONSULTAR, " ", null, "Consulta"));
    }

    private Auditoria leerRegistro(String mensaje) {
        auditorias.flush();
        em.clear();
        return em.createQuery("select a from Auditoria a where a.descripcion = :mensaje", Auditoria.class)
                .setParameter("mensaje", mensaje).getSingleResult();
    }
}
