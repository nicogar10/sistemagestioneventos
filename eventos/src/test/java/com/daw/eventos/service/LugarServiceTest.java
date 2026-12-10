package com.daw.eventos.service;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.daw.eventos.model.Lugar;
import com.daw.eventos.repository.LugarRepository;
import com.daw.eventos.repository.EventoRepository;

import jakarta.persistence.EntityNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LugarServiceTest {

    @Mock
    private LugarRepository lugarRepository;

    @Mock
    private EventoRepository eventoRepository;

    @InjectMocks
    private LugarService lugarService;

    private Lugar lugar;

    @BeforeEach
    void prepararDatos() {

        lugar = new Lugar();

        lugar.setNombre("Lugar de prueba");
        lugar.setDireccion("Calle de prueba");
        lugar.setCiudad("El Puerto de Santa María");
        lugar.setProvincia("Cádiz");
        lugar.setCodigoPostal("11500");
        lugar.setCapacidad(500);
        lugar.setLatitud(36.59);
        lugar.setLongitud(-6.23);
    }

    @Test
    void guardarLugarCorrecto() {

        when(lugarRepository.save(lugar)).thenReturn(lugar);

        Lugar resultado = lugarService.guardar(lugar);

        assertEquals(lugar, resultado);

        verify(lugarRepository).save(lugar);
    }

    @Test
    void rechazarCapacidadNegativa() {

        lugar.setCapacidad(-100);

        assertThrows(IllegalArgumentException.class,
                () -> lugarService.guardar(lugar));

        verify(lugarRepository, never()).save(any());
    }

    @Test
    void rechazarCoordenadasIncompletas() {

        lugar.setLongitud(null);

        assertThrows(IllegalArgumentException.class,
                () -> lugarService.guardar(lugar));

        verify(lugarRepository, never()).save(any());
    }

    @Test
    void rechazarCapacidadInsuficiente() {

        lugar.setId(1L);
        lugar.setCapacidad(100);

        when(lugarRepository.findById(1L))
                .thenReturn(Optional.of(lugar));

        when(eventoRepository
                .existsByLugarIdAndAforoMaximoGreaterThan(1L, 100))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> lugarService.guardar(lugar));

        verify(lugarRepository, never()).save(any());
    }

    @Test
    void buscarLugarExistente() {

        lugar.setId(1L);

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
    void eliminarLugar() {

        lugarService.eliminar(1L);

        verify(lugarRepository).deleteById(1L);
    }
}