package com.daw.eventos.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.daw.eventos.model.EstadoEvento;
import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Lugar;
import com.daw.eventos.model.Organizador;
import com.daw.eventos.model.Rol;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.AsistenteRepository;
import com.daw.eventos.repository.EventoRepository;
import com.daw.eventos.repository.LugarRepository;
import com.daw.eventos.repository.OrganizadorRepository;
import com.daw.eventos.repository.TicketRepository;
import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.security.UsuarioPrincipal;
import com.daw.eventos.service.EmailService;
import com.daw.eventos.service.InscripcionService;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Transactional
class GestionInscripcionesTest {
    @Autowired private WebApplicationContext contexto;
    @Autowired private LugarRepository lugares;
    @Autowired private OrganizadorRepository organizadores;
    @Autowired private EventoRepository eventos;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private TicketRepository tickets;
    @Autowired private AsistenteRepository asistentes;
    @Autowired private EntityManager em;
    @Autowired private InscripcionService inscripciones;
    @MockitoBean private EmailService correo; // Nunca enviar correos reales desde las pruebas.

    private MockMvc mvc;
    private Evento evento;
    @Autowired private JdbcTemplate jdbc;
    private static final String RUTA = "/admin/inscripciones";
    private UsuarioPrincipal admin;
    private UsuarioPrincipal titular;
    private Long id;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        Lugar lugar = new Lugar();
        lugar.setNombre("Sala de pruebas");
        lugar.setDireccion("Calle Mayor 1");
        lugar.setCiudad("Cádiz");
        lugar.setProvincia("Cádiz");
        lugar.setCodigoPostal("11001");
        lugar.setCapacidad(20);

        Organizador organizador = new Organizador();
        organizador.setNombre("Equipo de pruebas");
        organizador.setEmail(UUID.randomUUID() + "@example.invalid");

        evento = new Evento();
        evento.setLugar(lugares.save(lugar));
        evento.setOrganizador(organizadores.save(organizador));
        evento.setNombre("Concierto de prueba " + UUID.randomUUID().toString().substring(0, 8));
        evento.setCategoria("Música");
        evento.setFechaInicio(LocalDateTime.now().plusDays(2));
        evento.setFechaFin(evento.getFechaInicio().plusHours(1));
        evento.setAforoMaximo(1);
        evento.setEstado(EstadoEvento.PUBLICADO);
        evento.setPrecio(BigDecimal.ZERO);
        evento = eventos.saveAndFlush(evento);
        admin = cuenta(Rol.ADMIN);
        titular = cuenta(Rol.USER);
        id = inscripciones.inscribir(titular.getId(), evento.getId()).getId();
    }

    private UsuarioPrincipal cuenta(Rol rol) {
        Usuario u = new Usuario();
        u.setNombre(rol == Rol.ADMIN ? "Laura" : "Iván");
        u.setApellidos("Prueba");
        u.setEmail(UUID.randomUUID() + "@example.invalid");
        u.setEmailConfirmado(true);
        u.setRol(rol);
        return new UsuarioPrincipal(usuarios.saveAndFlush(u));
    }

    private String accion(String nombre) {
        return RUTA + "/" + id + "/" + nombre;
    }

    private List<String> accionesAdmin() {
        return jdbc.queryForList("select accion from auditorias where usuario_id = ? order by id",
                String.class, admin.getId());
    }

    @Test
    void soloAdministradoresPuedenEntrarOCambiarInscripciones() throws Exception {
        mvc.perform(get(RUTA)).andExpect(status().is3xxRedirection());
        mvc.perform(get(RUTA).with(user(titular))).andExpect(status().isForbidden());
        for (String nombre : List.of("cancelar", "reactivar")) {
            mvc.perform(post(accion(nombre)).with(user(titular)).with(csrf()))
                    .andExpect(status().isForbidden());
            mvc.perform(post(accion(nombre)).with(user(admin))).andExpect(status().isForbidden());
        }
        assertTrue(inscripciones.estaInscrito(titular.getId(), evento.getId()));
        assertTrue(accionesAdmin().isEmpty());
    }

    @Test
    void listadoFiltradoConCodigoAbreviadoYConsultaAuditada() throws Exception {
        var ticket = tickets.findByAsistenteId(id).orElseThrow();
        String html = mvc.perform(get(RUTA).with(user(admin)).param("texto", titular.getUsername())
                .param("estado", "CONFIRMADA")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(html.contains(evento.getNombre()));
        assertTrue(html.contains(ticket.getCodigo().substring(0, 8)));
        assertFalse(html.contains(ticket.getCodigo()));
        assertTrue(html.contains(accion("cancelar")));
        assertTrue(html.contains("_csrf"));
        assertEquals(List.of("CONSULTAR"), accionesAdmin());
        String vacio = mvc.perform(get(RUTA).with(user(admin)).param("texto", titular.getUsername())
                .param("estado", "CANCELADA")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertFalse(vacio.contains(evento.getNombre()));
        assertTrue(vacio.contains("No se han encontrado inscripciones"));
    }

    @Test
    void consultaSinFiltrosYBusquedaPorEventoTrasRecargarDesdeLaBase() throws Exception {
        em.flush();
        em.clear();
        mvc.perform(get(RUTA).with(user(admin))).andExpect(status().isOk());
        String html = mvc.perform(get(RUTA).with(user(admin))
                .param("texto", evento.getNombre().toUpperCase(Locale.ROOT)).param("estado", ""))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(html.contains(titular.getUsername()));
        assertTrue(html.contains("Válido"));
    }

    @Test
    void paginacionRespetaFiltrosYCorrigePaginasFueraDeRango() throws Exception {
        evento.setAforoMaximo(15);
        eventos.saveAndFlush(evento);
        for (int i = 0; i < 10; i++) {
            inscripciones.inscribir(cuenta(Rol.USER).getId(), evento.getId());
        }
        String html = mvc.perform(get(RUTA).with(user(admin)).param("texto", evento.getNombre())
                .param("estado", "CONFIRMADA").param("pagina", "999"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("Página 2 de 2"));
        assertTrue(html.contains("estado=CONFIRMADA"));
        assertTrue(html.contains("pagina=0"));
        assertEquals(1, html.split("/cancelar", -1).length - 1);
    }

    @Test
    void cancelarYReactivarConservaTicketYRegistraAlAdministradorUnaSolaVezPorAccion() throws Exception {
        var ticket = tickets.findByAsistenteId(id).orElseThrow();
        String codigo = ticket.getCodigo();
        mvc.perform(post(accion("cancelar")).with(user(admin)).with(csrf())
                .param("estado", "CONFIRMADA").param("pagina", "1")
                .param("usuarioId", admin.getId().toString()))
                .andExpect(redirectedUrl(RUTA + "?estado=CONFIRMADA&pagina=1"))
                .andExpect(flash().attributeExists("exito"));
        assertFalse(inscripciones.ticketValido(ticket));
        assertEquals(0, inscripciones.plazasOcupadas(evento.getId()));
        assertNotNull(asistentes.findById(id).orElseThrow().getFechaCancelacion());
        mvc.perform(post(accion("reactivar")).with(user(admin)).with(csrf()).param("estado", ""))
                .andExpect(status().is3xxRedirection()).andExpect(flash().attributeExists("exito"));
        assertTrue(inscripciones.estaInscrito(titular.getId(), evento.getId()));
        assertTrue(inscripciones.ticketValido(ticket));
        assertNull(asistentes.findById(id).orElseThrow().getFechaCancelacion());
        assertEquals(codigo, tickets.findByAsistenteId(id).orElseThrow().getCodigo());
        assertEquals(List.of("CANCELAR", "INSCRIBIR"), accionesAdmin());
    }

    @Test
    void noPuedeReactivarSiOtroUsuarioOcupoLaUltimaPlaza() throws Exception {
        inscripciones.cancelar(titular.getId(), evento.getId());
        inscripciones.inscribir(cuenta(Rol.USER).getId(), evento.getId());
        mvc.perform(post(accion("reactivar")).with(user(admin)).with(csrf()))
                .andExpect(flash().attribute("aviso", "No quedan plazas disponibles."));
        assertEquals(1, inscripciones.plazasOcupadas(evento.getId()));
        assertFalse(inscripciones.estaInscrito(titular.getId(), evento.getId()));
        assertTrue(accionesAdmin().isEmpty());
    }

    @Test
    void noReactivaUnaCuentaDesactivada() throws Exception {
        inscripciones.cancelar(titular.getId(), evento.getId());
        Usuario u = usuarios.findById(titular.getId()).orElseThrow();
        u.setActivo(false);
        usuarios.saveAndFlush(u);
        mvc.perform(post(accion("reactivar")).with(user(admin)).with(csrf()))
                .andExpect(flash().attributeExists("aviso"));
        assertFalse(inscripciones.estaInscrito(titular.getId(), evento.getId()));
    }

    @Test
    void noModificaElHistorialDeUnEventoPasado() throws Exception {
        evento.setFechaInicio(LocalDateTime.now().minusDays(2));
        evento.setFechaFin(LocalDateTime.now().minusDays(1));
        eventos.saveAndFlush(evento);
        String html = mvc.perform(get(RUTA).with(user(admin)).param("texto", titular.getUsername()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("Solo consulta"));
        assertTrue(html.contains("No válido"));
        assertFalse(html.contains(accion("cancelar")));
        mvc.perform(post(accion("cancelar")).with(user(admin)).with(csrf()))
                .andExpect(flash().attributeExists("aviso"));
        assertTrue(inscripciones.estaInscrito(titular.getId(), evento.getId()));
    }

    @Test
    void unaSegundaCancelacionNoDuplicaElRegistro() throws Exception {
        mvc.perform(post(accion("cancelar")).with(user(admin)).with(csrf()))
                .andExpect(flash().attributeExists("exito"));
        mvc.perform(post(accion("cancelar")).with(user(admin)).with(csrf()))
                .andExpect(flash().attributeExists("aviso"));
        assertEquals(List.of("CANCELAR"), accionesAdmin());
    }

    @Test
    void panelEnlazaLaGestionYUnaInscripcionInexistenteNoCambiaOtras() throws Exception {
        String html = mvc.perform(get("/admin").with(user(admin))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("href=\"" + RUTA + "\""));
        mvc.perform(post(RUTA + "/-1/cancelar").with(user(admin)).with(csrf()))
                .andExpect(flash().attributeExists("aviso"));
        assertTrue(inscripciones.estaInscrito(titular.getId(), evento.getId()));
    }
}
