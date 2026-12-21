package com.daw.eventos.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "lugares")
@Getter
@Setter
@NoArgsConstructor
public class Lugar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotBlank(message = "La dirección es obligatoria")
    private String direccion;

    @NotBlank(message = "La ciudad es obligatoria")
    private String ciudad;

    @NotBlank(message = "La provincia es obligatoria")
    private String provincia;

    @NotBlank(message = "El código postal es obligatorio")
    @Pattern(regexp = "[0-9]{5}",
            message = "El código postal debe tener 5 dígitos")
    private String codigoPostal;

    @DecimalMin(value = "-90", message = "Latitud no válida")
    @DecimalMax(value = "90", message = "Latitud no válida")
    private Double latitud;

    @DecimalMin(value = "-180", message = "Longitud no válida")
    @DecimalMax(value = "180", message = "Longitud no válida")
    private Double longitud;

    @NotNull(message = "La capacidad es obligatoria")
    @Min(value = 1, message = "La capacidad debe ser mayor que 0")
    private Integer capacidad;
}