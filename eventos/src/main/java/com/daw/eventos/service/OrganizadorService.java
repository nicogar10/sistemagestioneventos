package com.daw.eventos.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.daw.eventos.model.Organizador;
import com.daw.eventos.repository.OrganizadorRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
@RequiredArgsConstructor
public class OrganizadorService {

    private final OrganizadorRepository organizadorRepository;

    public List<Organizador> listar() {
        return organizadorRepository.findAll();
    }

    public Organizador buscarPorId(Long id) {
        return organizadorRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Organizador no encontrado"));
    }

    public Organizador guardar(Organizador organizador) {
        return organizadorRepository.save(organizador);
    }

    public void eliminar(Long id) {
        organizadorRepository.deleteById(id);
    }
    public Page<Organizador> buscarOrganizadores(
        String nombre,
        String email,
        Pageable pageable) {

    return organizadorRepository.buscarOrganizadores(
        nombre,
        email,
        pageable
    );
}
}