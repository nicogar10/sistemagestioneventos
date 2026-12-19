package com.daw.eventos.model;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "auditorias")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Un invitado puede consultar el catálogo sin tener cuenta.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    // Copia histórica. No cambia si el usuario edita después su perfil.
    @Column(name = "nombre_usuario", nullable = false, length = 511)
    private String nombreUsuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoAccion accion;

    @Column(nullable = false, length = 80)
    private String entidad;

    // El recurso puede haber sido eliminado o tratarse de una lista.
    @Column(name = "entidad_id")
    private Long entidadId;

    @Column(nullable = false, length = 500)
    private String descripcion;

    @Column(name = "fecha_hora", nullable = false, updatable = false)
    private LocalDateTime fechaHora;

    public Auditoria(Usuario usuario, TipoAccion accion, String entidad,
                     Long entidadId, String descripcion) {
        this.usuario = usuario;
        this.nombreUsuario = usuario == null ? "Anónimo"
                : (usuario.getNombre() + " " + usuario.getApellidos()).strip();
        this.accion = Objects.requireNonNull(accion, "Falta la acción");
        this.entidad = textoValido(entidad, 80);
        this.entidadId = entidadId;
        this.descripcion = textoValido(descripcion, 500);
        this.fechaHora = LocalDateTime.now();
    }

    private static String textoValido(String texto, int limite) {
        if (texto == null || texto.isBlank() || texto.length() > limite) {
            throw new IllegalArgumentException("Texto de auditoría obligatorio, máximo " + limite + " caracteres");
        }
        return texto.strip();
    }
}
