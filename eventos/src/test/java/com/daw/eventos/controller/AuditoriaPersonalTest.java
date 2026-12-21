package com.daw.eventos.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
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
import com.daw.eventos.repository.AuditoriaRepository;
import com.daw.eventos.repository.EventoRepository;
import com.daw.eventos.repository.LugarRepository;
import com.daw.eventos.repository.OrganizadorRepository;
import com.daw.eventos.repository.TicketRepository;
import com.daw.eventos.repository.UsuarioRepository;
import com.daw.eventos.security.UsuarioPrincipal;
import com.daw.eventos.service.EmailService;
import com.daw.eventos.service.RandomUserService;

@SpringBootTest
@Transactional
class AuditoriaPersonalTest {
    @Autowired private WebApplicationContext contexto;
    @Autowired private LugarRepository lugares;
    @Autowired private OrganizadorRepository organizadores;
    @Autowired private EventoRepository eventos;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private TicketRepository tickets;
    @Autowired private AsistenteRepository asistentes;
    @Autowired private AuditoriaRepository auditorias;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private RandomUserService randomUser;
    @MockitoBean private EmailService correo; // Nunca enviar correos reales desde las pruebas.

    private MockMvc mvc;
    private Evento evento;
    private String ruta;
    private UsuarioPrincipal titular;
    private long corte;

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
        titular = cuenta();
        corte = auditorias.ultimoId();
    }

    private UsuarioPrincipal cuenta() {
        Usuario u = new Usuario();
        u.setNombre("Laura");
        u.setApellidos("Prueba");
        u.setEmail(UUID.randomUUID() + "@example.invalid");
        u.setEmailConfirmado(true);
        u.setRol(Rol.USER);
        return new UsuarioPrincipal(usuarios.saveAndFlush(u));
    }

    private record Registro(String accion, String entidad, Long recurso, String descripcion) {}

    // Solo se consultan las acciones del usuario creado para esta prueba.
    private List<Registro> registros(UsuarioPrincipal actor) {
        return jdbc.query("""
                SELECT accion, entidad, entidad_id, descripcion
                FROM auditorias WHERE usuario_id = ? AND id > ? ORDER BY id
                """, (rs, i) -> new Registro(rs.getString(1), rs.getString(2),
                        rs.getObject(3, Long.class), rs.getString(4)), actor.getId(), corte);
    }

    private void inscribir() throws Exception {
        mvc.perform(post(ruta + "/inscribir").with(user(titular)).with(csrf()))
                .andExpect(flash().attributeExists("mensaje"));
    }

    private Long ticketId() {
        var asistente = asistentes.findByUsuarioIdAndEventoId(titular.getId(), evento.getId()).orElseThrow();
        return tickets.findByAsistenteId(asistente.getId()).orElseThrow().getId();
    }

    @Test
    void altaCancelacionYReactivacionSoloEmitenUnTicket() throws Exception {
        // El servidor de correo simulado devuelve false por defecto.
        inscribir();
        Long ticket = ticketId();
        mvc.perform(post(ruta + "/cancelar").with(user(titular)).with(csrf()))
                .andExpect(flash().attributeExists("mensaje"));
        inscribir();

        var filas = registros(titular);
        assertEquals(List.of("INSCRIBIR", "CREAR", "CANCELAR", "INSCRIBIR"),
                filas.stream().map(Registro::accion).toList());
        Long id = asistentes.findByUsuarioIdAndEventoId(titular.getId(), evento.getId()).orElseThrow().getId();
        assertEquals("Asistente", filas.get(0).entidad());
        assertEquals(id, filas.get(0).recurso());
        assertEquals("Ticket", filas.get(1).entidad());
        assertEquals(ticket, filas.get(1).recurso());
        assertEquals(id, filas.get(2).recurso());
        assertEquals(id, filas.get(3).recurso());
        assertTrue(filas.get(3).descripcion().contains("reactivada"));
        assertEquals(ticket, ticketId());
    }

    @Test
    void inscripcionDuplicadaYAforoCompletoNoGeneranAltas() throws Exception {
        inscribir();
        corte = auditorias.ultimoId();
        for (var usuario : List.of(titular, cuenta())) {
            mvc.perform(post(ruta + "/inscribir").with(user(usuario)).with(csrf()))
                    .andExpect(flash().attributeExists("error"));
            assertTrue(registros(usuario).isEmpty());
        }
    }

    @Test
    void registraUnaConsultaPorVistaYElIdSoloEnElDetalleDelTicket() throws Exception {
        inscribir();
        Long ticket = ticketId();
        corte = auditorias.ultimoId();
        for (String url : List.of("/dashboard", "/perfil", "/mis-inscripciones", "/mis-tickets",
                "/mis-tickets/" + ticket)) {
            mvc.perform(get(url).with(user(titular))).andExpect(status().isOk());
        }
        var filas = registros(titular);
        assertEquals(List.of("Dashboard", "Usuario", "Asistente", "Ticket", "Ticket"),
                filas.stream().map(Registro::entidad).toList());
        assertTrue(filas.stream().allMatch(f -> f.accion().equals("CONSULTAR")));
        assertNull(filas.get(2).recurso());
        assertNull(filas.get(3).recurso());
        assertEquals(ticket, filas.get(4).recurso());
        String codigo = tickets.findById(ticket).orElseThrow().getCodigo();
        assertTrue(filas.stream().noneMatch(f -> f.descripcion().contains(codigo)));
    }

    @Test
    void noRegistraConsultaDeUnTicketAjeno() throws Exception {
        inscribir();
        var otro = cuenta();
        mvc.perform(get("/mis-tickets/" + ticketId()).with(user(otro)))
                .andExpect(redirectedUrl("/mis-tickets"));
        assertTrue(registros(otro).isEmpty());
    }

    @Test
    void soloRegistraCambiosRealesYValidosDelPerfil() throws Exception {
        mvc.perform(post("/perfil/datos").with(user(titular)).with(csrf())
                .param("nombre", "").param("apellidos", "Prueba")).andExpect(status().isOk());
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/perfil/datos").with(user(titular)).with(csrf())
                    .param("nombre", "Ana").param("apellidos", "Prueba"))
                    .andExpect(redirectedUrl("/perfil"));
        }
        var filas = registros(titular);
        assertEquals(1, filas.size());
        assertEquals("MODIFICAR", filas.getFirst().accion());
        assertEquals(titular.getId(), filas.getFirst().recurso());
        assertFalse(filas.getFirst().descripcion().contains("Ana"));
    }

    @Test
    void fotoAleatoriaSoloSeRegistraCuandoHayImagen() throws Exception {
        when(randomUser.obtenerUrlFoto()).thenReturn(Optional.empty())
                .thenReturn(Optional.of("https://example.invalid/imagen.jpg"));
        mvc.perform(post("/perfil/foto-aleatoria").with(user(titular)).with(csrf()))
                .andExpect(flash().attributeExists("error"));
        assertTrue(registros(titular).isEmpty());
        mvc.perform(post("/perfil/foto-aleatoria").with(user(titular)).with(csrf()))
                .andExpect(flash().attributeExists("mensaje"));
        var filas = registros(titular);
        assertEquals(1, filas.size());
        assertEquals("MODIFICAR", filas.getFirst().accion());
        assertTrue(filas.getFirst().descripcion().contains("Random User"));
        assertFalse(filas.getFirst().descripcion().contains("https://"));
    }

    @Test
    void fotoLocalNoGuardaNombreDeArchivoEnAuditoria() throws Exception {
        var datos = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", datos);
        var imagen = new MockMultipartFile("archivo", "prueba.png", "image/png", datos.toByteArray());
        mvc.perform(multipart("/perfil/foto").file(imagen).with(user(titular)).with(csrf()))
                .andExpect(flash().attributeExists("mensaje"));
        var filas = registros(titular);
        assertEquals(1, filas.size());
        assertEquals("MODIFICAR", filas.getFirst().accion());
        assertTrue(filas.getFirst().descripcion().contains("local"));
        assertFalse(filas.getFirst().descripcion().contains("prueba.png"));
    }

    @Test
    void correoDeConfirmacionYResumenSoloSiElEnvioTieneExito() throws Exception {
        when(correo.enviar(anyString(), anyString(), anyString())).thenReturn(true, false, true);
        inscribir();
        mvc.perform(post("/dashboard/resumen").param("periodo", "DIARIO").with(user(titular)).with(csrf()))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/dashboard/resumen").param("periodo", "SEMANAL").with(user(titular)).with(csrf()))
                .andExpect(flash().attributeExists("mensaje"));
        var envios = registros(titular).stream().filter(f -> f.accion().equals("ENVIAR_EMAIL")).toList();
        assertEquals(2, envios.size());
        assertEquals("Asistente", envios.getFirst().entidad());
        assertTrue(envios.getLast().descripcion().contains("semanal"));
        assertTrue(envios.stream().noneMatch(f -> f.descripcion().contains("@")));
    }
}
