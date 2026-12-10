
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

    @NotBlank
    @Column(nullable = false)
    private String nombre;

    @NotBlank
    @Column(nullable = false)
    private String direccion;

    @NotBlank
    @Column(nullable = false)
    private String ciudad;

    @NotBlank
    @Column(nullable = false)
    private String provincia;

    @NotBlank
    @Column(name = "codigo_postal", nullable = false)
    private String codigoPostal;

    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    private Double latitud;

    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    private Double longitud;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer capacidad;

}
