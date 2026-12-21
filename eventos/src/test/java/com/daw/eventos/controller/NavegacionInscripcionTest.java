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
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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

@SpringBootTest
@Transactional
class NavegacionInscripcionTest {
    @Autowired private WebApplicationContext contexto;
    @Autowired private LugarRepository lugares;
    @Autowired private OrganizadorRepository organizadores;
    @Autowired private EventoRepository eventos;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private TicketRepository tickets;
    @Autowired private AsistenteRepository asistentes;
    @Autowired private InscripcionService inscripciones;
    @MockitoBean private EmailService correo; // Nunca enviar correos reales desde las pruebas.

    private MockMvc mvc;
    private Evento evento;
    private String ruta;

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
        evento.setNombre("Concierto de prueba");
        evento.setCategoria("Música");
        evento.setFechaInicio(LocalDateTime.now().plusDays(2));
        evento.setFechaFin(evento.getFechaInicio().plusHours(1));
        evento.setAforoMaximo(1);
        evento.setEstado(EstadoEvento.PUBLICADO);
        evento.setPrecio(BigDecimal.ZERO);
        evento = eventos.saveAndFlush(evento);
        ruta = "/eventos/" + evento.getId();
    }

    private UsuarioPrincipal cuenta(Rol rol) {
        Usuario u = new Usuario();
        u.setNombre("Laura");
        u.setApellidos("Prueba");
        u.setEmail(UUID.randomUUID() + "@example.invalid");
        u.setEmailConfirmado(true);
        u.setRol(rol);
        return new UsuarioPrincipal(usuarios.saveAndFlush(u));
    }

    private String detalle(UsuarioPrincipal principal) throws Exception {
        return mvc.perform(get(ruta).with(user(principal))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void invitadoVeAccesoAlLoginSinAccionesPrivadas() throws Exception {
        String html = mvc.perform(get(ruta)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(html.contains("Inicia sesión para inscribirte"));
        assertFalse(html.contains("/dashboard"));
        assertFalse(html.contains(ruta + "/inscribir"));
        mvc.perform(post(ruta + "/inscribir").with(csrf())).andExpect(status().is3xxRedirection());
        assertEquals(0, inscripciones.plazasOcupadas(evento.getId()));
    }

    @Test
    void enlacesPersonalesYAdministracionSegunRol() throws Exception {
        String html = detalle(cuenta(Rol.USER));
        for (String enlace : new String[]{"/dashboard", "/mis-tickets", "/mis-inscripciones", "/perfil"}) {
            assertTrue(html.contains("href=\"" + enlace + "\""));
        }
        assertFalse(html.contains("href=\"/admin\""));
        assertTrue(detalle(cuenta(Rol.ADMIN)).contains("href=\"/admin\""));
    }

    @Test
    void inscribirYCancelarRequierenCsrf() throws Exception {
        var usuario = cuenta(Rol.USER);
        assertTrue(detalle(usuario).contains("name=\"_csrf\""));
        mvc.perform(post(ruta + "/inscribir").with(user(usuario))).andExpect(status().isForbidden());
        inscripciones.inscribir(usuario.getId(), evento.getId());
        mvc.perform(post(ruta + "/cancelar").with(user(usuario))).andExpect(status().isForbidden());
        assertTrue(inscripciones.estaInscrito(usuario.getId(), evento.getId()));
    }

    @Test
    void inscripcionGeneraTicketYCancelacionLiberaLaUltimaPlaza() throws Exception {
        var usuario = cuenta(Rol.USER);
        assertTrue(detalle(usuario).contains("1 plaza libre"));
        mvc.perform(post(ruta + "/inscribir").with(user(usuario)).with(csrf()).header("Referer", ruta))
                .andExpect(redirectedUrl(ruta)).andExpect(flash().attributeExists("mensaje"));
        var asistente = asistentes.findByUsuarioIdAndEventoId(usuario.getId(), evento.getId()).orElseThrow();
        var ticket = tickets.findByAsistenteId(asistente.getId()).orElseThrow();
        assertTrue(inscripciones.ticketValido(ticket));
        String html = detalle(usuario);
        assertTrue(html.contains(ruta + "/cancelar"));
        assertTrue(html.contains("Ver mis tickets"));
        assertFalse(html.contains(ruta + "/inscribir"));
        mvc.perform(post(ruta + "/cancelar").with(user(usuario)).with(csrf()).header("Referer", ruta))
                .andExpect(redirectedUrl(ruta)).andExpect(flash().attributeExists("mensaje"));
        assertFalse(inscripciones.ticketValido(ticket));
        assertEquals(0, inscripciones.plazasOcupadas(evento.getId()));
        assertTrue(detalle(usuario).contains(ruta + "/inscribir"));
    }

    @Test
    void aforoCompletoImpideOtraInscripcionInclusoPorPost() throws Exception {
        inscripciones.inscribir(cuenta(Rol.USER).getId(), evento.getId());
        var otro = cuenta(Rol.USER);
        String html = detalle(otro);
        assertTrue(html.contains("Aforo completo"));
        assertFalse(html.contains(ruta + "/inscribir"));
        assertFalse(html.contains(ruta + "/cancelar"));
        mvc.perform(post(ruta + "/inscribir").with(user(otro)).with(csrf()))
                .andExpect(flash().attributeExists("error"));
        assertFalse(inscripciones.estaInscrito(otro.getId(), evento.getId()));
    }

    @Test
    void eventoYaIniciadoNoPermiteInscripcion() throws Exception {
        evento.setFechaInicio(LocalDateTime.now().minusHours(1));
        eventos.saveAndFlush(evento);
        var usuario = cuenta(Rol.USER);
        String html = detalle(usuario);
        assertTrue(html.contains("Inscripciones cerradas"));
        assertFalse(html.contains(ruta + "/inscribir"));
        mvc.perform(post(ruta + "/inscribir").with(user(usuario)).with(csrf()))
                .andExpect(flash().attributeExists("error"));
        assertEquals(0, inscripciones.plazasOcupadas(evento.getId()));
    }

    @Test
    void elTicketSoloEsVisibleParaSuTitular() throws Exception {
        var titular = cuenta(Rol.USER);
        var asistente = inscripciones.inscribir(titular.getId(), evento.getId());
        var ticket = tickets.findByAsistenteId(asistente.getId()).orElseThrow();
        String url = "/mis-tickets/" + ticket.getId();
        mvc.perform(get(url).with(user(titular))).andExpect(status().isOk());
        mvc.perform(get(url).with(user(cuenta(Rol.USER)))).andExpect(redirectedUrl("/mis-tickets"));
    }
}
