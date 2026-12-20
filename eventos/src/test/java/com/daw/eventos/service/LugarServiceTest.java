package com.daw.eventos.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.daw.eventos.model.Lugar;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.repository.LugarRepository;
import com.daw.eventos.repository.EventoRepository;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class LugarServiceTest {

    @Mock
    private LugarRepository lugarRepository;

    @Mock
    private EventoRepository eventoRepository;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private LugarService lugarService;

    private Lugar lugar;

    @BeforeEach
    void preparar() {

        lugar = new Lugar();

        lugar.setNombre("Lugar de prueba");
        lugar.setDireccion("Calle de prueba");
        lugar.setCiudad("Cádiz");
        lugar.setProvincia("Cádiz");
        lugar.setCodigoPostal("11001");
        lugar.setCapacidad(100);
        lugar.setLatitud(36.52);
        lugar.setLongitud(-6.28);
    }

    @Test
    void listarLugares() {

        when(lugarRepository.findAll())
                .thenReturn(List.of(lugar));

        assertEquals(1, lugarService.listar().size());
    }

    @Test
    void buscarLugarExistente() {

        when(lugarRepository.findById(1L))
                .thenReturn(Optional.of(lugar));

        assertEquals(lugar, lugarService.buscarPorId(1L));
    }

    @Test
    void buscarLugarInexistente() {

        when(lugarRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> lugarService.buscarPorId(99L));
    }

    @Test
    void guardarLugarCorrecto() {

        when(lugarRepository.save(lugar))
                .thenAnswer(invocacion -> {
                    lugar.setId(1L);
                    return lugar;
                });

        Lugar resultado = lugarService.guardar(lugar);

        assertEquals(1L, resultado.getId());

        verify(auditoriaService).registrar(
                TipoAccion.CREAR,
                "Lugar",
                1L,
                "Lugar creado.");
    }

    @Test
    void modificarLugarCorrecto() {

        lugar.setId(1L);

        when(lugarRepository.findById(1L))
                .thenReturn(Optional.of(lugar));

        when(eventoRepository
                .existsByLugarIdAndAforoMaximoGreaterThan(1L, 100))
                .thenReturn(false);

        when(lugarRepository.save(lugar))
                .thenReturn(lugar);

        lugarService.guardar(lugar);

        verify(lugarRepository).save(lugar);

        verify(auditoriaService).registrar(
                TipoAccion.MODIFICAR,
                "Lugar",
                1L,
                "Lugar modificado.");
    }

    @Test
    void guardarLugarConCapacidadIncorrecta() {

        lugar.setCapacidad(0);

        assertThrows(IllegalArgumentException.class,
                () -> lugarService.guardar(lugar));

        verify(lugarRepository, never()).save(any());
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void guardarLugarConUnaSolaCoordenada() {

        lugar.setLongitud(null);

        assertThrows(IllegalArgumentException.class,
                () -> lugarService.guardar(lugar));

        verify(lugarRepository, never()).save(any());
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void reducirCapacidadPorDebajoDelAforo() {

        lugar.setId(1L);
        lugar.setCapacidad(20);

        when(lugarRepository.findById(1L))
                .thenReturn(Optional.of(lugar));

        when(eventoRepository
                .existsByLugarIdAndAforoMaximoGreaterThan(1L, 20))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> lugarService.guardar(lugar));

        verify(lugarRepository, never()).save(any());
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void eliminarLugar() {

        when(lugarRepository.findById(1L))
                .thenReturn(Optional.of(lugar));

        lugarService.eliminar(1L);

        verify(lugarRepository).deleteById(1L);

        verify(auditoriaService).registrar(
                TipoAccion.ELIMINAR,
                "Lugar",
                1L,
                "Lugar eliminado.");
    }

    @Test
    void eliminarLugarInexistente() {

        when(lugarRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> lugarService.eliminar(99L));

        verify(lugarRepository, never()).deleteById(99L);
        verifyNoInteractions(auditoriaService);
    }
}