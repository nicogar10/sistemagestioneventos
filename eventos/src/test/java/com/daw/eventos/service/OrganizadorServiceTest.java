package com.daw.eventos.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.daw.eventos.model.Organizador;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.repository.OrganizadorRepository;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class OrganizadorServiceTest {

    @Mock
    private OrganizadorRepository organizadorRepository;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private OrganizadorService organizadorService;

    private Organizador organizador;

    @BeforeEach
    void preparar() {

        organizador = new Organizador();
        organizador.setNombre("Organizador de prueba");
        organizador.setEmail("prueba@example.com");
        organizador.setTelefono("600000000");
    }

    @Test
    void listarOrganizadores() {

        when(organizadorRepository.findAll())
                .thenReturn(List.of(organizador));

        assertEquals(1,
                organizadorService.listar().size());
    }

    @Test
    void buscarOrganizadorExistente() {

        when(organizadorRepository.findById(1L))
                .thenReturn(Optional.of(organizador));

        assertEquals(organizador,
                organizadorService.buscarPorId(1L));
    }

    @Test
    void buscarOrganizadorInexistente() {

        when(organizadorRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> organizadorService.buscarPorId(99L));
    }

    @Test
    void guardarOrganizadorCorrecto() {

        when(organizadorRepository.save(organizador))
                .thenAnswer(invocacion -> {
                    organizador.setId(1L);
                    return organizador;
                });

        Organizador resultado =
                organizadorService.guardar(organizador);

        assertEquals(1L, resultado.getId());

        verify(auditoriaService).registrar(
                TipoAccion.CREAR,
                "Organizador",
                1L,
                "Organizador creado.");
    }

    @Test
    void modificarOrganizadorCorrecto() {

        organizador.setId(1L);

        when(organizadorRepository.save(organizador))
                .thenReturn(organizador);

        organizadorService.guardar(organizador);

        verify(organizadorRepository).save(organizador);

        verify(auditoriaService).registrar(
                TipoAccion.MODIFICAR,
                "Organizador",
                1L,
                "Organizador modificado.");
    }

    @Test
    void eliminarOrganizador() {

        when(organizadorRepository.findById(1L))
                .thenReturn(Optional.of(organizador));

        organizadorService.eliminar(1L);

        verify(organizadorRepository).deleteById(1L);

        verify(auditoriaService).registrar(
                TipoAccion.ELIMINAR,
                "Organizador",
                1L,
                "Organizador eliminado.");
    }

    @Test
    void eliminarOrganizadorInexistente() {

        when(organizadorRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> organizadorService.eliminar(99L));

        verify(organizadorRepository, never()).deleteById(99L);
        verifyNoInteractions(auditoriaService);
    }
}