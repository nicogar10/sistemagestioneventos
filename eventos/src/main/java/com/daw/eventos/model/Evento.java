package com.daw.eventos.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "eventos")
@Getter
@Setter
@NoArgsConstructor
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @Size(max = 2000,
            message = "La descripción no puede superar los 2000 caracteres")
    @Column(length = 2000)
    private String descripcion;

    @NotNull(message = "La fecha de inicio es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fechaInicio;

    @NotNull(message = "La fecha de fin es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fechaFin;

    @NotBlank(message = "La categoría es obligatoria")
    private String categoria;

    @NotNull(message = "El aforo es obligatorio")
    @Min(value = 1, message = "El aforo debe ser mayor que 0")
    private Integer aforoMaximo;

    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(value = "0.0", message = "El precio no puede ser negativo")
    @Digits(integer = 8, fraction = 2,
            message = "El precio admite un máximo de dos decimales")
    @Column(precision = 10, scale = 2)
    private BigDecimal precio;

    private boolean aireLibre;

    @Pattern(regexp = "^$|^https?://[^\\s]+$",
            message = "Introduce una URL de imagen válida")
    private String imagenUrl;

    @NotNull(message = "El estado es obligatorio")
    @Enumerated(EnumType.STRING)
    private EstadoEvento estado = EstadoEvento.BORRADOR;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @NotNull(message = "Debes seleccionar un lugar")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(nullable = false)
    private Lugar lugar;

    @NotNull(message = "Debes seleccionar un organizador")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(nullable = false)
    private Organizador organizador;

    @PrePersist
    public void antesDeGuardar() {

        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }
}