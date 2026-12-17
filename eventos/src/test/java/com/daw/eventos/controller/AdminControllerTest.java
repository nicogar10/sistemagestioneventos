package com.daw.eventos.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
