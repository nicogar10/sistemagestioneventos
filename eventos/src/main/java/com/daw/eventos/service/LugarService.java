package com.daw.eventos.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.daw.eventos.model.Lugar;
import com.daw.eventos.repository.LugarRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LugarService {

    private final LugarRepository lugarRepository;

    public List<Lugar> listar() {
        return lugarRepository.findAll();
    }

    public Lugar buscarPorId(Long id) {
        return lugarRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Lugar no encontrado"));
    }

    public Lugar guardar(Lugar lugar) {
        return lugarRepository.save(lugar);
    }

    public void eliminar(Long id) {
        lugarRepository.deleteById(id);
    }
}