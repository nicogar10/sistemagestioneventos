package com.daw.eventos.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Lugar;
import com.daw.eventos.model.Organizador;
import com.daw.eventos.repository.EventoRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    @Mock
    private EventoRepository eventoRepository;

    @Mock
    private LugarService lugarService;

    @Mock
    private OrganizadorService organizadorService;

    @InjectMocks
    private EventoService eventoService;

    private Evento evento;
    private Lugar lugar;
    private Organizador organizador;

    @BeforeEach
    void prepararDatos() {

        lugar = new Lugar();
        lugar.setId(1L);
        lugar.setNombre("Lugar de prueba");
        lugar.setCapacidad(500);

        organizador = new Organizador();
        organizador.setId(1L);
        organizador.setNombre("Organizador de prueba");

        evento = new Evento();
        evento.setNombre("Concierto");
        evento.setCategoria("Música");
        evento.setFechaInicio(LocalDateTime.now().plusDays(1));
        evento.setFechaFin(evento.getFechaInicio().plusHours(3));
        evento.setAforoMaximo(200);
        evento.setPrecio(BigDecimal.TEN);
        evento.setLugar(lugar);
        evento.setOrganizador(organizador);
    }

    private void prepararRelaciones() {

        when(lugarService.buscarPorId(1L)).thenReturn(lugar);

        when(organizadorService.buscarPorId(1L))
                .thenReturn(organizador);
    }

    @Test
    void guardarEventoCorrecto() {

        prepararRelaciones();

        when(eventoRepository.save(evento)).thenReturn(evento);

        Evento resultado = eventoService.guardar(evento);

        assertEquals(evento, resultado);

        verify(eventoRepository).save(evento);
    }

    @Test
    void rechazarFechasIncorrectas() {

        prepararRelaciones();

        evento.setFechaFin(evento.getFechaInicio().minusHours(1));

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
    }

    @Test
    void rechazarAforoSuperiorALaCapacidad() {

        prepararRelaciones();

        evento.setAforoMaximo(1000);

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
    }

    @Test
    void rechazarAforoNegativo() {

        prepararRelaciones();

        evento.setAforoMaximo(-10);

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
    }

    @Test
    void rechazarPrecioNegativo() {

        prepararRelaciones();

        evento.setPrecio(BigDecimal.valueOf(-20));

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
    }

    @Test
    void permitirEventoGratuito() {

        prepararRelaciones();

        evento.setPrecio(BigDecimal.ZERO);

        when(eventoRepository.save(evento)).thenReturn(evento);

        Evento resultado = eventoService.guardar(evento);

        assertEquals(BigDecimal.ZERO, resultado.getPrecio());
    }

    @Test
    void rechazarEventoSinLugar() {

        evento.setLugar(null);

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
    }

    @Test
    void rechazarEventoSinOrganizador() {

        evento.setOrganizador(null);

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
    }
}