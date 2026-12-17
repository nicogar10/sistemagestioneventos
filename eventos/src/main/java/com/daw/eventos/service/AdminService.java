package com.daw.eventos.service;

import com.daw.eventos.model.Rol;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.UsuarioRepository;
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
}
