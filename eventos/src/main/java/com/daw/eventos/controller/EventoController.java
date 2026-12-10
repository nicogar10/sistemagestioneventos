package com.daw.eventos.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.daw.eventos.model.Evento;
import com.daw.eventos.model.EstadoEvento;
import com.daw.eventos.service.EventoService;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/eventos")
@RequiredArgsConstructor
public class EventoController {

    private final EventoService eventoService;

    @GetMapping
    public String catalogo(Model model) {

        model.addAttribute("eventos",
                eventoService.listarPublicados());

        return "eventos/catalogo";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model) {

        Evento evento;

        try {
            evento = eventoService.buscarPorId(id);

        } catch (EntityNotFoundException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        if (evento.getEstado() != EstadoEvento.PUBLICADO) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        model.addAttribute("evento", evento);

        return "eventos/detalle";
    }
}