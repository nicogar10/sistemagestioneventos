package com.daw.eventos.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.daw.eventos.model.Asistente;
import com.daw.eventos.model.EstadoEvento;
import com.daw.eventos.model.EstadoInscripcion;
import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Lugar;
import com.daw.eventos.model.Organizador;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.AsistenteRepository;
import com.daw.eventos.repository.EventoRepository;
import com.daw.eventos.repository.LugarRepository;
import com.daw.eventos.repository.OrganizadorRepository;
import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.security.UsuarioPrincipal;
import com.daw.eventos.service.DashboardService;

@SpringBootTest
@Transactional
class PanelPersonalTest {
    @Autowired private WebApplicationContext contexto;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private LugarRepository lugares;
    @Autowired private OrganizadorRepository organizadores;
    @Autowired private EventoRepository eventos;
    @Autowired private AsistenteRepository asistentes;
    @Autowired private DashboardService panel;
    private MockMvc mvc;
    private Usuario titular;
    private final LocalDateTime ahora = LocalDateTime.now().withNano(0);

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        titular = cuenta();
    }

    private Usuario cuenta() {
        Usuario u = new Usuario();
        u.setNombre("Iván");
        u.setApellidos("Cabrera Lara");
        u.setEmail(UUID.randomUUID() + "@example.invalid");
        u.setEmailConfirmado(true);
        return usuarios.saveAndFlush(u);
    }

    private Asistente alta(Usuario u, String nombre, int dias, EstadoEvento estado) {
        Lugar lugar = new Lugar();
        lugar.setNombre("Playa de la Caleta");
        lugar.setDireccion("Avenida Duque de Nájera");
        lugar.setCiudad("Cádiz");
        lugar.setProvincia("Cádiz");
        lugar.setCodigoPostal("11002");
        lugar.setCapacidad(200);
        Organizador organizador = new Organizador();
        organizador.setNombre("Organización de prueba");
        organizador.setEmail(UUID.randomUUID() + "@example.invalid");

        Evento evento = new Evento();
        evento.setLugar(lugares.save(lugar));
        evento.setOrganizador(organizadores.save(organizador));
        evento.setNombre(nombre);
        evento.setCategoria("Deporte");
        evento.setAforoMaximo(100);
        evento.setPrecio(BigDecimal.ZERO);
        evento.setEstado(estado);
        evento.setFechaInicio(ahora.plusDays(dias).withHour(18).withMinute(0));
        evento.setFechaFin(evento.getFechaInicio().plusHours(2));

        Asistente a = new Asistente();
        a.setUsuario(u);
        a.setEvento(eventos.save(evento));
        a.setEstado(EstadoInscripcion.CONFIRMADA);
        a.setFechaInscripcion(ahora.minusDays(2));
        return asistentes.saveAndFlush(a);
    }

    private String pagina(String ruta) throws Exception {
        return mvc.perform(get(ruta).with(user(new UsuarioPrincipal(titular))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void elInicioDistingueSesionEInvitado() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/eventos"));
        mvc.perform(get("/").with(user(new UsuarioPrincipal(titular)))).andExpect(redirectedUrl("/dashboard"));
        mvc.perform(get("/dashboard")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/perfil")).andExpect(redirectedUrl("/login"));
    }

    @Test
    void elPanelVacioNoIncluyeActividadAjena() throws Exception {
        alta(cuenta(), "Evento de otra cuenta", 5, EstadoEvento.PUBLICADO);
        String html = pagina("/dashboard");
        assertFalse(html.contains("Evento de otra cuenta"));
        assertTrue(html.contains("Aún no tienes eventos próximos"));
        assertTrue(html.contains("href=\"/eventos\""));
    }

    @Test
    void soloMuestraLosTresPrimerosPeroCuentaTodaLaAgenda() {
        for (int dia : new int[]{8, 6, 2, 4}) {
            alta(titular, "Evento " + dia, dia, EstadoEvento.PUBLICADO);
        }
        alta(titular, "Ya celebrado", -1, EstadoEvento.PUBLICADO);
        alta(titular, "Suspendido", 1, EstadoEvento.CANCELADO);
        var resumen = panel.resumen(titular.getId());
        assertEquals(4, resumen.totalProximos());
        assertEquals(3, resumen.proximos().size());
        assertEquals("Evento 2", resumen.proximos().getFirst().getEvento().getNombre());
        assertEquals("Evento 6", resumen.proximos().getLast().getEvento().getNombre());
    }

    @Test
    void unaCancelacionRecienteSubeEnActividadYDesapareceDeLaAgenda() throws Exception {
        Asistente baja = alta(titular, "Conferencia tecnológica - Cádiz 5", 5, EstadoEvento.PUBLICADO);
        baja.setFechaInscripcion(ahora.minusDays(4));
        baja.setEstado(EstadoInscripcion.CANCELADA);
        baja.setFechaCancelacion(ahora);
        Asistente activa = alta(titular, "Torneo deportivo - Cádiz 4", 4, EstadoEvento.PUBLICADO);
        var resumen = panel.resumen(titular.getId());
        assertEquals(1, resumen.confirmadas());
        assertEquals(1, resumen.canceladas());
        assertEquals(1, resumen.totalProximos());
        assertEquals(baja.getId(), resumen.recientes().getFirst().getId());
        String html = pagina("/dashboard");
        assertTrue(html.contains("href=\"/eventos/" + activa.getEvento().getId() + "\""));
        assertFalse(html.contains("href=\"/eventos/" + baja.getEvento().getId() + "\""));
        assertTrue(html.contains("Playa de la Caleta"));
    }

    @Test
    void elPerfilMantieneFormulariosYCorreoDeSoloLectura() throws Exception {
        titular.setFotoUrl("https://example.invalid/avatar.jpg");
        String html = pagina("/perfil");
        assertTrue(html.contains("src=\"https://example.invalid/avatar.jpg\""));
        assertTrue(html.contains("readonly"));
        assertTrue(html.contains("action=\"/perfil/datos\""));
        assertTrue(html.contains("action=\"/perfil/foto\""));
        assertTrue(html.contains("action=\"/perfil/foto-aleatoria\""));
        assertTrue(html.contains("multipart/form-data"));
        assertTrue(html.contains("name=\"_csrf\""));
    }
}
