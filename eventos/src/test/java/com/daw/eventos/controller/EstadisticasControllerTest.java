package com.daw.eventos.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.daw.eventos.model.Auditoria;
import com.daw.eventos.model.Rol;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.AuditoriaRepository;
import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.security.UsuarioPrincipal;
import com.daw.eventos.service.EstadisticasService;
import com.daw.eventos.service.EstadisticasService.Resumen;

@SpringBootTest
@Transactional
class EstadisticasControllerTest {
    private static final String RUTA = "/admin/estadisticas";
    @Autowired private WebApplicationContext contexto;
    @Autowired private EstadisticasService servicio;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private AuditoriaRepository auditorias;
    @Autowired private JdbcTemplate jdbc;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    @Test
    void requiereLoginYPermisoDeAdministrador() throws Exception {
        Usuario normal = crearUsuario(Rol.USER, true);
        long total = auditorias.count();
        mvc.perform(get(RUTA)).andExpect(redirectedUrl("/login"));
        mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(normal)))).andExpect(status().isForbidden());
        assertEquals(total, auditorias.count());
    }

    @Test
    void elPanelEnlazaLasEstadisticas() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN, true);
        var respuesta = mvc.perform(get("/admin").with(user(new UsuarioPrincipal(admin))))
                .andExpect(status().isOk()).andReturn().getResponse();
        assertTrue(respuesta.getContentAsString().contains("href=\"/admin/estadisticas\""));
    }

    @Test
    void muestraEstadisticasYRegistraUnaConsultaDespuesDelCalculo() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN, true);
        long total = auditorias.count();
        var resultado = mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(admin))))
                .andExpect(status().isOk()).andExpect(view().name("admin/estadisticas")).andReturn();
        Resumen resumen = (Resumen) resultado.getModelAndView().getModel().get("resumen");
        assertEquals(total, resumen.operaciones());
        assertEquals(7, resumen.dias().size());
        assertEquals(total + 1, auditorias.count());
        assertEquals(1, jdbc.queryForObject("""
                select count(*) from auditorias
                where entidad='Estadisticas' and accion='CONSULTAR' and usuario_id=? and id>?
                """, Integer.class, admin.getId(), resumen.corte()));
    }

    @Test
    void separaCuentasActivasYDesactivadas() {
        Resumen antes = servicio.calcular(7);
        crearUsuario(Rol.USER, true);
        crearUsuario(Rol.USER, false);
        Resumen despues = servicio.calcular(7);
        assertEquals(antes.usuarios() + 2, despues.usuarios());
        assertEquals(antes.activas() + 1, despues.activas());
        assertEquals(antes.desactivadas() + 1, despues.desactivadas());
        assertEquals(despues.usuarios(), despues.activas() + despues.desactivadas());
    }

    @Test
    void incluyeHoyYLosSeisDiasAnterioresSinContarManana() {
        LocalDate hoy = LocalDate.now();
        Resumen antes = servicio.calcular(7);
        registrar(hoy.minusDays(7).atTime(23, 59, 59));
        registrar(hoy.minusDays(6).atStartOfDay());
        registrar(hoy.atTime(23, 59, 59));
        registrar(hoy.plusDays(1).atStartOfDay());
        Resumen despues = servicio.calcular(7);
        assertEquals(antes.operacionesPeriodo() + 2, despues.operacionesPeriodo());
        assertEquals(antes.dias().getFirst().cantidad() + 1, despues.dias().getFirst().cantidad());
        assertEquals(antes.dias().getLast().cantidad() + 1, despues.dias().getLast().cantidad());
        for (int i = 0; i < 7; i++) {
            assertEquals(hoy.minusDays(6 - i), despues.dias().get(i).fecha());
        }
    }

    @Test
    void admiteTreintaDiasYLimitaPeriodosNoPrevistos() throws Exception {
        Usuario admin = crearUsuario(Rol.ADMIN, true);
        var resultado = mvc.perform(get(RUTA).param("periodo", "30")
                        .with(user(new UsuarioPrincipal(admin))))
                .andExpect(status().isOk()).andReturn();
        Resumen resumen = (Resumen) resultado.getModelAndView().getModel().get("resumen");
        assertEquals(30, resumen.dias().size());
        assertEquals(LocalDate.now().minusDays(29), resumen.dias().getFirst().fecha());
        assertEquals(7, servicio.calcular(-1).dias().size());
        assertEquals(7, servicio.calcular(999999).dias().size());
    }

    @Test
    void lasAccionesIncluyenInvitadosYCoincidenConElHistorialCompleto() {
        Resumen antes = servicio.calcular(7);
        registrar(LocalDate.now().minusDays(45).atStartOfDay());
        Resumen despues = servicio.calcular(7);
        assertEquals(antes.operaciones() + 1, despues.operaciones());
        assertEquals(antes.operacionesPeriodo(), despues.operacionesPeriodo());
        assertEquals(auditorias.count(), despues.operaciones());
        long consultas = despues.acciones().stream().filter(a -> a.tipo() == TipoAccion.CONSULTAR)
                .findFirst().orElseThrow().cantidad();
        assertEquals(jdbc.queryForObject("select count(*) from auditorias where accion='CONSULTAR'", Long.class),
                consultas);
    }

    private Usuario crearUsuario(Rol rol, boolean activo) {
        Usuario usuario = new Usuario();
        usuario.setNombre("Prueba");
        usuario.setApellidos("Panel");
        usuario.setEmail(UUID.randomUUID() + "@example.invalid");
        usuario.setEmailConfirmado(true);
        usuario.setRol(rol);
        usuario.setActivo(activo);
        return usuarios.saveAndFlush(usuario);
    }

    private void registrar(LocalDateTime fecha) {
        Auditoria fila = auditorias.saveAndFlush(new Auditoria(null, TipoAccion.CONSULTAR,
                "Evento", null, "Consulta de prueba"));
        jdbc.update("update auditorias set fecha_hora=? where id=?", fecha, fila.getId());
    }
}
