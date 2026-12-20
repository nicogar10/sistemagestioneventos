package com.daw.eventos.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "organizadores")
@Getter
@Setter
@NoArgsConstructor
public class Organizador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "El correo electrónico no es válido")
    private String email;

    @Pattern(regexp = "^$|^(\\+34\\s?)?[0-9]{9}$",
            message = "Introduce un teléfono válido")
    private String telefono;

    @Size(max = 1000,
            message = "La descripción no puede superar los 1000 caracteres")
    @Column(length = 1000)
    private String descripcion;

    @Pattern(regexp = "^$|^https?://[^\\s]+$",
            message = "La web debe comenzar por http:// o https://")
    private String web;
}