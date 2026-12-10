package com.daw.eventos.service;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.daw.eventos.model.Organizador;
import com.daw.eventos.repository.OrganizadorRepository;

import jakarta.persistence.EntityNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganizadorServiceTest {

    @Mock
    private OrganizadorRepository organizadorRepository;

    @InjectMocks
    private OrganizadorService organizadorService;

    private Organizador organizador;

    @BeforeEach
    void prepararDatos() {

        organizador = new Organizador();

        organizador.setId(1L);
        organizador.setNombre("Organizador de prueba");
        organizador.setEmail("organizador@example.com");
        organizador.setTelefono("600123456");
    }

    @Test
    void guardarOrganizador() {

        when(organizadorRepository.save(organizador))
                .thenReturn(organizador);

        Organizador resultado =
                organizadorService.guardar(organizador);

        assertEquals(organizador, resultado);

        verify(organizadorRepository).save(organizador);
    }

    @Test
    void listarOrganizadores() {

        when(organizadorRepository.findAll())
                .thenReturn(List.of(organizador));

        List<Organizador> resultado =
                organizadorService.listar();

        assertEquals(1, resultado.size());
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
    void eliminarOrganizador() {

        organizadorService.eliminar(1L);

        verify(organizadorRepository).deleteById(1L);
    }
}