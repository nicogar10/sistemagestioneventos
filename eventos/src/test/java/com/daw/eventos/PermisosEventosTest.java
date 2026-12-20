package com.daw.eventos;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.daw.eventos.service.AuditoriaService;

@SpringBootTest
class PermisosEventosTest {

    @Autowired
    private WebApplicationContext contexto;

    @MockitoBean
    private AuditoriaService auditoriaService;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {

        mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .apply(springSecurity())
                .build();
    }

    @Test
    void inicioAbreCatalogo() throws Exception {

        mvc.perform(get("/"))
                .andExpect(redirectedUrl("/eventos"));
    }

    @Test
    void invitadoConsultaCatalogo() throws Exception {

        mvc.perform(get("/eventos"))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/catalogo"));
    }

    @Test
    void detalleInexistenteEs404SinPedirLogin() throws Exception {

        mvc.perform(get("/eventos/9223372036854775807"))
                .andExpect(status().isNotFound());
    }

    @Test
    void invitadoNoAccedeAAdministracion() throws Exception {

        mvc.perform(get("/admin/eventos"))
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void usuarioNoAdminRecibe403() throws Exception {

        mvc.perform(get("/admin/eventos")
                .with(user("normal").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminPuedeVerGestionDeEventos() throws Exception {

        mvc.perform(get("/admin/eventos")
                .with(user("administrador").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos/listado"));
    }

    @Test
    void invitadoNoPuedeInscribirseInclusoConCsrf()
            throws Exception {

        mvc.perform(post("/eventos/1/inscribir").with(csrf()))
                .andExpect(redirectedUrl("/login"));
    }
}