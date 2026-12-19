package com.daw.eventos.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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

@SpringBootTest
@Transactional
class ExportacionControllerTest {

    private static final String RUTA = "/admin/auditoria/exportar";
    private static final String CABECERA =
            "\uFEFFid;fecha_hora;usuario_id;nombre_usuario;accion;entidad;entidad_id;descripcion\r\n";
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
    void exportaLasTresPaginasDesdeLaSegundaConElMismoCorteYOrden() throws Exception {
        var ids = new ArrayList<Long>();
        for (int i = 1; i <= 29; i++) {
            ids.add(registrar(TipoAccion.CONSULTAR, "Consulta " + i).getId());
        }
        var resultado = mvc.perform(get("/admin/auditoria").with(user(new UsuarioPrincipal(admin)))
                        .param("pagina", "1").param("actor", admin.getApellidos())
                        .param("accion", "CONSULTAR").param("orden", "asc"))
                .andExpect(status().isOk()).andReturn();
        String html = resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("Exportar CSV (29)"));
        assertTrue(html.contains("form=\"exportarCsv\""));
        assertTrue(html.contains("action=\"" + RUTA + "\""));
        long corte = (Long) resultado.getModelAndView().getModel().get("corte");
        assertTrue(html.contains("name=\"corte\" value=\"" + corte + "\""));
        registrar(TipoAccion.CONSULTAR, "Operación posterior");

        String csv = descargar(peticion(corte).param("accion", "CONSULTAR")
                .param("actor", admin.getApellidos()).param("orden", "asc"));
        assertTrue(csv.startsWith(CABECERA));
        String[] lineas = csv.split("\r\n");
        assertEquals(30, lineas.length);
        for (int i = 0; i < ids.size(); i++) {
            assertTrue(lineas[i + 1].startsWith(ids.get(i) + ";"));
        }
        assertEquals(1, exportaciones());
        assertEquals("CSV de auditoría generado con 29 registros.", jdbc.queryForObject("""
                select descripcion from auditorias where accion = 'EXPORTAR'
                and usuario_id = ? and entidad = 'Auditoria'
                """, String.class, admin.getId()));
    }

    @Test
    void filtraPorNombreAccionYAmbosExtremosDelRango() throws Exception {
        LocalDate dia = LocalDate.of(2026, 12, 18);
        Auditoria anterior = registrar(TipoAccion.ACTIVAR, "Fuera del día");
        Auditoria valida = registrar(TipoAccion.ACTIVAR, "Activación válida");
        jdbc.update("update auditorias set fecha_hora = ? where id = ?",
                dia.minusDays(1).atStartOfDay(), anterior.getId());
        jdbc.update("update auditorias set fecha_hora = ? where id = ?",
                dia.atTime(23, 59, 59), valida.getId());
        registrar(TipoAccion.DESACTIVAR, "Otra acción");
        String csv = descargar(peticion(auditorias.ultimoId())
                .param("actor", admin.getApellidos()).param("accion", "ACTIVAR")
                .param("desde", dia.toString()).param("hasta", dia.toString()));
        assertEquals(2, csv.lines().count());
        assertTrue(csv.contains(valida.getId() + ";2026-12-18 23:59:59.000000;" + admin.getId()));
        assertTrue(csv.contains(";ACTIVAR;\"Usuario\";37;\"Activación válida\""));
    }

    @Test
    void conservaTildesComillasSeparadoresYSaltosDeLinea() throws Exception {
        registrar(TipoAccion.CREAR, "Salón; \"Ágora\"\nMálaga");
        String csv = descargar(peticion(auditorias.ultimoId()).param("actor", admin.getApellidos()));
        assertTrue(csv.contains("\"Salón; \"\"Ágora\"\"\nMálaga\"\r\n"));
    }

    @Test
    void trataLasFormulasComoTexto() throws Exception {
        for (String valor : new String[]{"=1+1", "+1", "-1", "@hola"}) {
            registrar(TipoAccion.CREAR, valor);
        }
        String csv = descargar(peticion(auditorias.ultimoId()).param("actor", admin.getApellidos()));
        for (String valor : new String[]{"=1+1", "+1", "-1", "@hola"}) {
            assertTrue(csv.contains("\"'" + valor + "\""));
        }
    }

    @Test
    void conservaLosRegistrosAnonimosConIdentificadoresVacios() throws Exception {
        String marca = UUID.randomUUID().toString();
        Auditoria anonima = auditorias.save(new Auditoria(null, TipoAccion.CONSULTAR, "Evento", null, marca));
        String csv = descargar(peticion(anonima.getId()).param("actor", "Anónimo"));
        assertTrue(csv.contains(";;\"Anónimo\";CONSULTAR;\"Evento\";;\"" + marca + "\""));
    }

    @Test
    void sinResultadosNoMuestraBotonYElCsvSoloContieneLaCabecera() throws Exception {
        String actor = UUID.randomUUID().toString();
        var resultado = mvc.perform(get("/admin/auditoria").param("actor", actor)
                        .with(user(new UsuarioPrincipal(admin))))
                .andExpect(status().isOk()).andReturn();
        assertFalse(resultado.getResponse().getContentAsString().contains("exportarCsv"));
        assertEquals(CABECERA, descargar(peticion(auditorias.ultimoId()).param("actor", actor)));
    }

    @Test
    void impideExportarSinPermisoOSinCsrf() throws Exception {
        Usuario normal = crearUsuario(Rol.USER);
        mvc.perform(post(RUTA).param("corte", "0").with(csrf()))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post(RUTA).param("corte", "0").with(csrf()).with(user(new UsuarioPrincipal(normal))))
                .andExpect(status().isForbidden());
        mvc.perform(post(RUTA).param("corte", "0").with(user(new UsuarioPrincipal(admin))))
                .andExpect(status().isForbidden());
        assertEquals(0, exportaciones());
    }

    @Test
    void rechazaFiltrosIncorrectosSinRegistrarExito() throws Exception {
        mvc.perform(peticion(0).param("desde", "2026-12-19").param("hasta", "2026-12-18"))
                .andExpect(status().isBadRequest());
        mvc.perform(peticion(0).param("accion", "INEXISTENTE")).andExpect(status().isBadRequest());
        mvc.perform(peticion(-1)).andExpect(status().isBadRequest());
        assertEquals(0, exportaciones());
    }

    private MockHttpServletRequestBuilder peticion(long corte) {
        return post(RUTA).with(user(new UsuarioPrincipal(admin))).with(csrf())
                .param("corte", Long.toString(corte));
    }

    private String descargar(MockHttpServletRequestBuilder peticion) throws Exception {
        var respuesta = mvc.perform(peticion).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andReturn().getResponse();
        String nombre = respuesta.getHeader(HttpHeaders.CONTENT_DISPOSITION);
        assertTrue(nombre.startsWith("attachment; filename=\"auditoria-") && nombre.endsWith(".csv\""));
        return respuesta.getContentAsString(StandardCharsets.UTF_8);
    }

    private Usuario crearUsuario(Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setNombre("Inés");
        usuario.setApellidos(UUID.randomUUID().toString());
        usuario.setEmail(usuario.getApellidos() + "@example.invalid");
        usuario.setEmailConfirmado(true);
        usuario.setRol(rol);
        return usuarios.save(usuario);
    }

    private Auditoria registrar(TipoAccion accion, String descripcion) {
        return auditorias.save(new Auditoria(admin, accion, "Usuario", 37L, descripcion));
    }

    private int exportaciones() {
        return jdbc.queryForObject("select count(*) from auditorias where usuario_id = ? and accion = 'EXPORTAR'",
                Integer.class, admin.getId());
    }
}
