package com.daw.eventos.service;

import com.daw.eventos.model.Rol;
import com.daw.eventos.model.TipoAccion;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final int TAMANO_PAGINA = 10;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;
    private final EntityManager em;

    // La vista solo recibe estos datos. No exponemos el hash de contraseña ni los ID de OAuth.
    public record FilaUsuario(Long id, String nombreCompleto, String email,
                              Rol rol, boolean activo, boolean emailConfirmado) {

        static FilaUsuario de(Usuario usuario) {
            String nombre = (usuario.getNombre() + " " + usuario.getApellidos()).strip();
            return new FilaUsuario(usuario.getId(), nombre, usuario.getEmail(),
                    usuario.getRol(), usuario.isActivo(), usuario.isEmailConfirmado());
        }
    }

    @Transactional(readOnly = true)
    public Page<FilaUsuario> listarUsuarios(int pagina) {
        Sort orden = Sort.by("apellidos", "nombre", "id");
        PageRequest solicitud = PageRequest.of(Math.max(0, pagina), TAMANO_PAGINA, orden);
        Page<Usuario> usuarios = usuarioRepository.findAll(solicitud);

        // Si el enlace ya no corresponde a una página existente, mostrar la última.
        if (usuarios.getNumber() > 0 && usuarios.isEmpty()) {
            int ultima = Math.max(0, usuarios.getTotalPages() - 1);
            usuarios = usuarioRepository.findAll(solicitud.withPage(ultima));
        }
        return usuarios.map(FilaUsuario::de);
    }

    public record ResultadoEstado(boolean cambiado, String mensaje) {}

    @Transactional
    public ResultadoEstado cambiarEstado(Long adminId, Long usuarioId, boolean activar) {
        if (adminId.equals(usuarioId)) {
            return new ResultadoEstado(false, "No puedes cambiar el estado de tu propia cuenta.");
        }

        // Pedimos los dos bloqueos en el mismo orden, incluso si dos administradores
        // intentan desactivarse mutuamente. Se liberan al finalizar la transacción.
        Usuario primero = em.find(Usuario.class, Math.min(adminId, usuarioId), LockModeType.PESSIMISTIC_WRITE);
        Usuario segundo = em.find(Usuario.class, Math.max(adminId, usuarioId), LockModeType.PESSIMISTIC_WRITE);
        Usuario admin = adminId < usuarioId ? primero : segundo;
        Usuario destino = adminId < usuarioId ? segundo : primero;

        if (admin == null || destino == null) {
            return new ResultadoEstado(false, "La cuenta ya no existe.");
        }
        // El filtro de sesión puede haber leído al administrador antes del bloqueo.
        em.refresh(admin, LockModeType.PESSIMISTIC_WRITE);
        if (admin.getRol() != Rol.ADMIN || !admin.isActivo() || !admin.isEmailConfirmado()) {
            return new ResultadoEstado(false, "Tu cuenta ya no tiene permiso para realizar este cambio.");
        }
        if (destino.isActivo() == activar) {
            return new ResultadoEstado(false, activar ? "La cuenta ya estaba activa." : "La cuenta ya estaba desactivada.");
        }

        // JPA guarda el cambio al confirmar la misma transacción que la auditoría.
        destino.setActivo(activar);
        String mensaje = activar ? "Cuenta activada." : "Cuenta desactivada.";
        auditoriaService.registrar(activar ? TipoAccion.ACTIVAR : TipoAccion.DESACTIVAR,
                "Usuario", usuarioId, mensaje);
        if (activar && !destino.isEmailConfirmado()) {
            mensaje += " El correo sigue pendiente de confirmación.";
        }
        return new ResultadoEstado(true, mensaje);
    }
}
