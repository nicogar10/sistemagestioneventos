package com.daw.eventos.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.util.HtmlUtils;

import com.daw.eventos.dto.FilaAuditoria;
import com.daw.eventos.model.Auditoria;
import com.daw.eventos.model.Rol;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.AuditoriaRepository;
import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.security.UsuarioPrincipal;

@SpringBootTest
@Transactional
class AuditoriaControllerTest {

    private static final String RUTA = "/admin/auditoria";
    @Autowired private WebApplicationContext contexto;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private AuditoriaRepository auditorias;
    @Autowired private JdbcTemplate jdbc;
    private MockMvc mvc;
    private Usuario admin;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        admin = crearUsuario(Rol.ADMIN);
    }

    @Test
    void invitadoYUsuarioNoPuedenVerLosRegistros() throws Exception {
        Usuario normal = crearUsuario(Rol.USER);
        long total = auditorias.count();
        mvc.perform(get(RUTA)).andExpect(redirectedUrl("/login"));
        mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(normal))))
                .andExpect(status().isForbidden());
        assertEquals(total, auditorias.count());
    }

    @Test
    void alAbrirElHistorialSeMuestranDiezPorPaginaYSeRegistraLaConsulta() throws Exception {
        long anteriores = auditorias.count();
        MvcResult resultado = mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(admin))))
                .andExpect(status().isOk()).andExpect(view().name("admin/auditoria")).andReturn();
        assertEquals(anteriores, filas(resultado).getTotalElements());
        assertEquals(10, filas(resultado).getSize());
        assertEquals(anteriores + 1, auditorias.count());

        // Al pulsar Buscar con campos vacíos, se incluyen las operaciones nuevas.
        MvcResult actualizado = mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(admin)))
                        .param("actor", "").param("accion", "").param("desde", "").param("hasta", "")
                        .param("orden", "desc"))
                .andExpect(status().isOk()).andReturn();
        assertEquals(anteriores + 1, filas(actualizado).getTotalElements());
    }

    @Test
    void combinaNombreAccionYDiaCompletoEnOrdenAscendente() throws Exception {
        LocalDate dia = LocalDate.of(2026, 12, 17);
        registrar(dia.minusDays(1).atTime(23, 59, 59), TipoAccion.CREAR);
        Long primero = registrar(dia.atStartOfDay(), TipoAccion.CREAR);
        registrar(dia.atTime(12, 0), TipoAccion.MODIFICAR);
        Long ultimo = registrar(dia.atTime(23, 59, 59, 999000000), TipoAccion.CREAR);
        registrar(dia.plusDays(1).atStartOfDay(), TipoAccion.CREAR);
        admin.setNombre("Nombre posterior");

        MvcResult resultado = mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(admin)))
                        .param("actor", "  ana " + admin.getApellidos() + "  ").param("accion", "CREAR")
                        .param("desde", dia.toString()).param("hasta", dia.toString()).param("orden", "asc"))
                .andExpect(status().isOk()).andExpect(view().name("admin/auditoria")).andReturn();

        Page<FilaAuditoria> pagina = filas(resultado);
        assertEquals(2, pagina.getTotalElements());
        assertEquals(primero, pagina.getContent().get(0).id());
        assertEquals(ultimo, pagina.getContent().get(1).id());
        assertEquals(admin.getId(), pagina.getContent().get(0).usuarioId());
        assertTrue(pagina.getContent().get(0).nombreUsuario().startsWith("Ana "));
    }

    @Test
    void incluyeInvitadosYEscapaLaDescripcion() throws Exception {
        Auditoria visita = auditorias.save(new Auditoria(null, TipoAccion.CONSULTAR,
                "Evento", null, "Visita <prueba>"));
        MvcResult resultado = mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(admin)))
                        .param("actor", "Anónimo").param("accion", "CONSULTAR"))
                .andExpect(status().isOk()).andReturn();
        FilaAuditoria fila = filas(resultado).getContent().stream()
                .filter(f -> f.id().equals(visita.getId())).findFirst().orElseThrow();
        assertNull(fila.usuarioId());
        assertNull(fila.entidadId());
        assertTrue(resultado.getResponse().getContentAsString().contains("Visita &lt;prueba&gt;"));
    }

    @Test
    void siguienteMantieneLosFiltrosYSoloMuestraLasFilasPendientes() throws Exception {
        LocalDateTime instante = LocalDateTime.now().minusMinutes(1);
        Long primera = registrar(instante, TipoAccion.CONSULTAR);
        for (int i = 0; i < 10; i++) {
            registrar(instante, TipoAccion.CONSULTAR);
        }
        MvcResult resultado = mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(admin)))
                        .param("actor", admin.getApellidos()).param("accion", "CONSULTAR").param("orden", "desc"))
                .andExpect(status().isOk()).andReturn();
        assertEquals(11, filas(resultado).getTotalElements());
        assertEquals(10, filas(resultado).getNumberOfElements());

        // La visita al historial también ha creado una operación CONSULTAR.
        assertEquals(1, jdbc.queryForObject("""
                select count(*) from auditorias
                where usuario_id = ? and accion = 'CONSULTAR' and entidad = 'Auditoria'
                """, Integer.class, admin.getId()));
        String html = resultado.getResponse().getContentAsString();
        var enlace = Pattern.compile("href=\"([^\"]+)\">Siguiente").matcher(html);
        assertTrue(enlace.find());
        URI url = URI.create(HtmlUtils.htmlUnescape(enlace.group(1)));
        assertTrue(url.getQuery().contains("actor=" + admin.getApellidos()));
        assertTrue(url.getQuery().contains("accion=CONSULTAR"));
        assertTrue(url.getQuery().contains("corte="));
        MvcResult siguiente = mvc.perform(get(url).with(user(new UsuarioPrincipal(admin))))
                .andExpect(status().isOk()).andReturn();
        assertEquals(11, filas(siguiente).getTotalElements());
        assertEquals(1, filas(siguiente).getNumberOfElements());
        assertEquals(primera, filas(siguiente).getContent().getFirst().id());
    }

    @Test
    void fechasInvertidasOAccionDesconocidaMuestranAviso() throws Exception {
        mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(admin)))
                        .param("desde", "2026-12-19").param("hasta", "2026-12-18"))
                .andExpect(status().isOk()).andExpect(model().attributeExists("errorFiltros"))
                .andExpect(model().attributeDoesNotExist("registros"));
        mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(admin))).param("accion", "NO_EXISTE"))
                .andExpect(status().isOk()).andExpect(model().attributeExists("errorFiltros"));
    }

    @Test
    void busquedaSinResultadosDevuelveUnaPaginaVacia() throws Exception {
        MvcResult resultado = mvc.perform(get(RUTA).with(user(new UsuarioPrincipal(admin)))
                        .param("actor", UUID.randomUUID().toString()).param("pagina", "999"))
                .andExpect(status().isOk()).andReturn();
        assertTrue(filas(resultado).isEmpty());
        assertEquals(0, filas(resultado).getNumber());
        assertTrue(resultado.getResponse().getContentAsString().contains("No hay operaciones"));
    }

    private Usuario crearUsuario(Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setNombre("Ana");
        usuario.setApellidos(UUID.randomUUID().toString());
        usuario.setEmail(usuario.getApellidos() + "@example.invalid");
        usuario.setEmailConfirmado(true);
        usuario.setRol(rol);
        return usuarios.save(usuario);
    }

    private Long registrar(LocalDateTime fecha, TipoAccion accion) {
        Auditoria registro = auditorias.saveAndFlush(new Auditoria(admin, accion, "Evento", 7L, "Prueba"));
        // Solo la prueba fija la fecha. En la aplicación la genera la entidad.
        jdbc.update("update auditorias set fecha_hora = ? where id = ?", fecha, registro.getId());
        return registro.getId();
    }

    @SuppressWarnings("unchecked")
    private Page<FilaAuditoria> filas(MvcResult resultado) {
        return (Page<FilaAuditoria>) resultado.getModelAndView().getModel().get("registros");
    }
}
