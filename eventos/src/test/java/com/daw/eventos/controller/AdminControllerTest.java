package com.daw.eventos.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import com.daw.eventos.model.Auditoria;
import com.daw.eventos.model.Rol;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.security.UsuarioPrincipal;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class AdminControllerTest {

    @Autowired private WebApplicationContext contexto;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private EntityManager em;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    @Test
    void invitadoNecesitaLogin() throws Exception {
        mvc.perform(get("/admin")).andExpect(redirectedUrl("/login"));
    }

    @Test
    void usuarioNormalNoPuedeAbrirElPanel() throws Exception {
        Usuario normal = crearUsuario(Rol.USER);
        mvc.perform(get("/admin").with(user(new UsuarioPrincipal(normal))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminVeElListadoYQuedaRegistradoComoActor() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN);
        mvc.perform(get("/admin").with(user(new UsuarioPrincipal(admin))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/index"))
                .andExpect(model().attributeExists("usuarios"));

        em.flush();
        em.clear();
        Auditoria log = em.createQuery("select a from Auditoria a where a.usuario.id = :id", Auditoria.class)
                .setParameter("id", admin.getId()).getSingleResult();
        assertEquals(TipoAccion.CONSULTAR, log.getAccion());
        assertEquals("Usuario", log.getEntidad());
        assertNull(log.getEntidadId());
    }

    @Test
    void paginaDeDiezEnDiez() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN);
        for (int i = 0; i < 10; i++) {
            crearUsuario(Rol.USER);
        }
        var resultado = mvc.perform(get("/admin").param("pagina", "1")
                        .with(user(new UsuarioPrincipal(admin))))
                .andExpect(status().isOk()).andReturn();
        Page<?> pagina = (Page<?>) resultado.getModelAndView().getModel().get("usuarios");
        assertEquals(1, pagina.getNumber());
        assertEquals(10, pagina.getSize());
        assertTrue(pagina.hasContent());
        assertEquals(usuarios.count(), pagina.getTotalElements());
    }

    @Test
    void desactivarConservaPaginaYRegistraQuienCambioQueCuenta() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN);
        Usuario destino = crearUsuario(Rol.USER);
        UsuarioPrincipal sesionAnterior = new UsuarioPrincipal(destino);
        mvc.perform(post("/admin/usuarios/{id}/desactivar", destino.getId())
                        .param("pagina", "1").with(csrf()).with(user(new UsuarioPrincipal(admin))))
                .andExpect(redirectedUrl("/admin?pagina=1"))
                .andExpect(flash().attribute("exito", "Cuenta desactivada."));

        em.flush();
        em.clear();
        assertFalse(usuarios.findById(destino.getId()).orElseThrow().isActivo());
        comprobarRegistro(admin, destino, TipoAccion.DESACTIVAR);
        mvc.perform(get("/").with(user(sesionAnterior)))
                .andExpect(redirectedUrl("/login?desactivada"));
    }

    @Test
    void activarNoConfirmaElCorreoYRepetirNoDuplicaElCambio() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN);
        Usuario destino = crearUsuario(Rol.USER);
        destino.setActivo(false);
        destino.setEmailConfirmado(false);
        em.flush();
        em.clear();

        mvc.perform(post("/admin/usuarios/{id}/activar", destino.getId())
                        .with(csrf()).with(user(new UsuarioPrincipal(admin))))
                .andExpect(flash().attributeExists("exito"));
        mvc.perform(post("/admin/usuarios/{id}/activar", destino.getId())
                        .with(csrf()).with(user(new UsuarioPrincipal(admin))))
                .andExpect(flash().attributeExists("aviso"));

        em.flush();
        em.clear();
        Usuario guardado = usuarios.findById(destino.getId()).orElseThrow();
        assertTrue(guardado.isActivo());
        assertFalse(guardado.isEmailConfirmado());
        comprobarRegistro(admin, destino, TipoAccion.ACTIVAR);
    }

    @Test
    void noPuedeDesactivarseAunqueEnvieElFormularioDirectamente() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN);
        mvc.perform(post("/admin/usuarios/{id}/desactivar", admin.getId())
                        .with(csrf()).with(user(new UsuarioPrincipal(admin))))
                .andExpect(flash().attributeExists("aviso"));
        assertTrue(admin.isActivo());
        comprobarSinCambios(admin);
    }

    @Test
    void usuarioNormalNoPuedeDesactivarCuentas() throws Exception {
        Usuario normal = crearUsuario(Rol.USER);
        Usuario destino = crearUsuario(Rol.USER);
        mvc.perform(post("/admin/usuarios/{id}/desactivar", destino.getId())
                        .with(csrf()).with(user(new UsuarioPrincipal(normal))))
                .andExpect(status().isForbidden());
        assertTrue(destino.isActivo());
        comprobarSinCambios(normal);
    }

    @Test
    void sinTokenCsrfSeRechazaElCambio() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN);
        Usuario destino = crearUsuario(Rol.USER);
        mvc.perform(post("/admin/usuarios/{id}/desactivar", destino.getId())
                        .with(user(new UsuarioPrincipal(admin))))
                .andExpect(status().isForbidden());
        assertTrue(destino.isActivo());
        comprobarSinCambios(admin);
    }

    @Test
    void cuentaInexistenteDevuelveAviso() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN);
        mvc.perform(post("/admin/usuarios/-1/desactivar")
                        .with(csrf()).with(user(new UsuarioPrincipal(admin))))
                .andExpect(redirectedUrl("/admin?pagina=0"))
                .andExpect(flash().attributeExists("aviso"));
        comprobarSinCambios(admin);
    }

    @Test
    void siElAdministradorPerdioSuRolNoBastaConLaSesionAntigua() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN);
        Usuario destino = crearUsuario(Rol.USER);
        UsuarioPrincipal sesionAntigua = new UsuarioPrincipal(admin);
        admin.setRol(Rol.USER);
        em.flush();
        mvc.perform(post("/admin/usuarios/{id}/desactivar", destino.getId())
                        .with(csrf()).with(user(sesionAntigua)))
                .andExpect(flash().attributeExists("aviso"));
        assertTrue(destino.isActivo());
        comprobarSinCambios(admin);
    }

    private void comprobarRegistro(Usuario admin, Usuario destino, TipoAccion accion) {
        Auditoria registro = em.createQuery("select a from Auditoria a where a.usuario.id = :id", Auditoria.class)
                .setParameter("id", admin.getId()).getSingleResult();
        assertEquals(accion, registro.getAccion());
        assertEquals("Usuario", registro.getEntidad());
        assertEquals(destino.getId(), registro.getEntidadId());
    }

    private void comprobarSinCambios(Usuario actor) {
        Long total = em.createQuery("select count(a) from Auditoria a where a.usuario.id = :id", Long.class)
                .setParameter("id", actor.getId()).getSingleResult();
        assertEquals(0L, total);
    }

    private Usuario crearUsuario(Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setNombre("Prueba");
        usuario.setApellidos("Panel");
        usuario.setEmail(UUID.randomUUID() + "@example.invalid");
        usuario.setEmailConfirmado(true);
        usuario.setRol(rol);
        return usuarios.save(usuario);
    }
}
