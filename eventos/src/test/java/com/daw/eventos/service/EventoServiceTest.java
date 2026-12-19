package com.daw.eventos.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.daw.eventos.model.Evento;
import com.daw.eventos.model.Lugar;
import com.daw.eventos.model.Organizador;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.repository.EventoRepository;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    @Mock
    private EventoRepository eventoRepository;

    @Mock
    private LugarService lugarService;

    @Mock
    private OrganizadorService organizadorService;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private EventoService eventoService;

    private Evento evento;
    private Lugar lugar;
    private Organizador organizador;

    @BeforeEach
    void preparar() {

        lugar = new Lugar();
        lugar.setId(1L);
        lugar.setNombre("Recinto de prueba");
        lugar.setCapacidad(100);

        organizador = new Organizador();
        organizador.setId(1L);
        organizador.setNombre("Organizador de prueba");

        evento = new Evento();
        evento.setNombre("Evento de prueba");
        evento.setCategoria("Música");
        evento.setFechaInicio(LocalDateTime.now().plusDays(1));
        evento.setFechaFin(evento.getFechaInicio().plusHours(2));
        evento.setAforoMaximo(50);
        evento.setPrecio(new BigDecimal("10.00"));
        evento.setLugar(lugar);
        evento.setOrganizador(organizador);
    }

    private void prepararRelaciones() {

        when(lugarService.buscarPorId(1L))
                .thenReturn(lugar);

        when(organizadorService.buscarPorId(1L))
                .thenReturn(organizador);
    }

    @Test
    void listarEventos() {

        when(eventoRepository.findAll())
                .thenReturn(List.of(evento));

        assertEquals(1, eventoService.listar().size());
    }

    @Test
    void buscarEventoExistente() {

        when(eventoRepository.findById(1L))
                .thenReturn(Optional.of(evento));

        assertEquals(evento, eventoService.buscarPorId(1L));
    }

    @Test
    void buscarEventoInexistente() {

        when(eventoRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> eventoService.buscarPorId(99L));
    }

    @Test
    void guardarEventoCorrecto() {

        prepararRelaciones();

        when(eventoRepository.save(evento))
                .thenAnswer(invocacion -> {
                    evento.setId(1L);
                    return evento;
                });

        Evento resultado = eventoService.guardar(evento);

        assertEquals(1L, resultado.getId());

        verify(eventoRepository).save(evento);

        verify(auditoriaService).registrar(
                TipoAccion.CREAR,
                "Evento",
                1L,
                "Evento creado.");
    }

    @Test
    void modificarEventoCorrecto() {

        prepararRelaciones();

        evento.setId(1L);

        Evento original = new Evento();
        original.setFechaCreacion(LocalDateTime.now().minusDays(1));

        when(eventoRepository.findById(1L))
                .thenReturn(Optional.of(original));

        when(eventoRepository.save(evento))
                .thenReturn(evento);

        Evento resultado = eventoService.guardar(evento);

        assertEquals(original.getFechaCreacion(),
                resultado.getFechaCreacion());

        verify(auditoriaService).registrar(
                TipoAccion.MODIFICAR,
                "Evento",
                1L,
                "Evento modificado.");
    }

    @Test
    void guardarEventoSinLugar() {

        evento.setLugar(null);

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void guardarEventoSinOrganizador() {

        evento.setOrganizador(null);

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void guardarEventoConFechasIncorrectas() {

        prepararRelaciones();

        evento.setFechaFin(
                evento.getFechaInicio().minusHours(1));

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void guardarEventoConAforoIncorrecto() {

        prepararRelaciones();

        evento.setAforoMaximo(0);

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void guardarEventoConAforoSuperiorALaCapacidad() {

        prepararRelaciones();

        evento.setAforoMaximo(200);

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void guardarEventoConPrecioNegativo() {

        prepararRelaciones();

        evento.setPrecio(new BigDecimal("-10.00"));

        assertThrows(IllegalArgumentException.class,
                () -> eventoService.guardar(evento));

        verify(eventoRepository, never()).save(any());
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void eliminarEvento() {

        when(eventoRepository.findById(1L))
                .thenReturn(Optional.of(evento));

        eventoService.eliminar(1L);

        verify(eventoRepository).deleteById(1L);

        verify(auditoriaService).registrar(
                TipoAccion.ELIMINAR,
                "Evento",
                1L,
                "Evento eliminado.");
    }

    @Test
    void eliminarEventoInexistente() {

        when(eventoRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> eventoService.eliminar(99L));

        verify(eventoRepository, never()).deleteById(99L);
        verifyNoInteractions(auditoriaService);
    }
}