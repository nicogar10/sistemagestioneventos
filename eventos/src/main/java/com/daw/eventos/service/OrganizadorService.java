package com.daw.eventos.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.daw.eventos.model.Organizador;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.repository.OrganizadorRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrganizadorService {

    private final OrganizadorRepository organizadorRepository;
    private final AuditoriaService auditoriaService;

    public List<Organizador> listar() {

        return organizadorRepository.findAll();
    }

    public Organizador buscarPorId(Long id) {

        return organizadorRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Organizador no encontrado"));
    }

    @Transactional
    public Organizador guardar(Organizador organizador) {

        boolean nuevo = organizador.getId() == null;

        Organizador guardado =
                organizadorRepository.save(organizador);

        auditoriaService.registrar(
                nuevo ? TipoAccion.CREAR : TipoAccion.MODIFICAR,
                "Organizador",
                guardado.getId(),
                nuevo ? "Organizador creado." : "Organizador modificado.");

        return guardado;
    }

    @Transactional
    public void eliminar(Long id) {

        // Comprobamos que el organizador existe
        buscarPorId(id);

        organizadorRepository.deleteById(id);

        auditoriaService.registrar(
                TipoAccion.ELIMINAR,
                "Organizador",
                id,
                "Organizador eliminado.");
    }

    public Page<Organizador> buscarOrganizadores(
            String nombre,
            String email,
            Pageable pageable) {

        return organizadorRepository.buscarOrganizadores(
                nombre,
                email,
                pageable);
    }
}