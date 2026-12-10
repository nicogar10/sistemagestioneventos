package com.daw.eventos.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import com.daw.eventos.model.Lugar;
import com.daw.eventos.repository.LugarRepository;
import com.daw.eventos.repository.EventoRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LugarService {

    private final LugarRepository lugarRepository;
    private final EventoRepository eventoRepository;

    public List<Lugar> listar() {

        return lugarRepository.findAll();
    }

    public Lugar buscarPorId(Long id) {

        return lugarRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Lugar no encontrado"));
    }

    @Transactional
    public Lugar guardar(Lugar lugar) {

        if (lugar.getCapacidad() == null
                || lugar.getCapacidad() <= 0) {

            throw new IllegalArgumentException(
                    "La capacidad debe ser mayor que 0");
        }

        if ((lugar.getLatitud() == null)
                != (lugar.getLongitud() == null)) {

            throw new IllegalArgumentException(
                    "Debes introducir ambas coordenadas o ninguna");
        }

        if (lugar.getId() != null) {

            buscarPorId(lugar.getId());

            boolean capacidadInsuficiente =
                    eventoRepository
                    .existsByLugarIdAndAforoMaximoGreaterThan(
                            lugar.getId(),
                            lugar.getCapacidad());

            if (capacidadInsuficiente) {

                throw new IllegalArgumentException(
                        "La capacidad es inferior al aforo "
                        + "de algún evento asociado");
            }
        }

        return lugarRepository.save(lugar);
    }

    public void eliminar(Long id) {

        lugarRepository.deleteById(id);
    }

    public Page<Lugar> buscarLugares(
            String nombre,
            String ciudad,
            String provincia,
            Pageable pageable) {

        return lugarRepository.buscarLugares(
                nombre, ciudad, provincia, pageable);
    }
}