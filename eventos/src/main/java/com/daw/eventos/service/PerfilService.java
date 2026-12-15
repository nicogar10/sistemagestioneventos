package com.daw.eventos.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.daw.eventos.dto.PerfilForm;
import com.daw.eventos.exception.PerfilException;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.UsuarioRepository;

@Service
public class PerfilService {

    public static final Path CARPETA_FOTOS = Paths.get("uploads", "perfiles");
    private static final String PREFIJO_URL = "/uploads/perfiles/";
    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final Map<String, String> EXTENSIONES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png");

    private final UsuarioRepository usuarioRepository;
    private final RandomUserService randomUserService;

    public PerfilService(UsuarioRepository usuarioRepository, RandomUserService randomUserService) {
        this.usuarioRepository = usuarioRepository;
        this.randomUserService = randomUserService;
    }

    @Transactional(readOnly = true)
    public Usuario obtener(Long usuarioId) {
        return buscar(usuarioId);
    }

    @Transactional
    public Usuario actualizarDatos(Long usuarioId, PerfilForm form) {
        Usuario usuario = buscar(usuarioId);
        usuario.setNombre(form.getNombre().trim());
        usuario.setApellidos(form.getApellidos().trim());
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario subirFoto(Long usuarioId, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new PerfilException("Selecciona una imagen.");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new PerfilException("La imagen no puede superar 2 MB.");
        }
        String extension = EXTENSIONES.get(archivo.getContentType());
        if (extension == null) {
            throw new PerfilException("Formato no válido. Usa JPG o PNG.");
        }
        try {
            BufferedImage imagen = ImageIO.read(archivo.getInputStream());
            if (imagen == null) {
                throw new PerfilException("El archivo no es una imagen válida.");
            }
            Files.createDirectories(CARPETA_FOTOS);
            String nombre = UUID.randomUUID() + extension;
            try (InputStream in = archivo.getInputStream()) {
                Files.copy(in, CARPETA_FOTOS.resolve(nombre));
            }
            Usuario usuario = buscar(usuarioId);
            borrarFotoLocal(usuario.getFotoUrl());
            usuario.setFotoUrl(PREFIJO_URL + nombre);
            return usuarioRepository.save(usuario);
        } catch (IOException e) {
            throw new PerfilException("No se ha podido guardar la imagen.");
        }
    }

    @Transactional
    public Usuario fotoAleatoria(Long usuarioId) {
        String url = randomUserService.obtenerUrlFoto()
                .orElseThrow(() -> new PerfilException(
                        "El servicio de imágenes no está disponible ahora mismo. Inténtalo más tarde."));
        Usuario usuario = buscar(usuarioId);
        borrarFotoLocal(usuario.getFotoUrl());
        usuario.setFotoUrl(url);
        return usuarioRepository.save(usuario);
    }

    private Usuario buscar(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new PerfilException("Usuario no encontrado."));
    }

    private void borrarFotoLocal(String fotoUrl) {
        if (fotoUrl == null || !fotoUrl.startsWith(PREFIJO_URL)) {
            return;
        }
        String nombre = Paths.get(fotoUrl.substring(PREFIJO_URL.length())).getFileName().toString();
        try {
            Files.deleteIfExists(CARPETA_FOTOS.resolve(nombre));
        } catch (IOException e) {
            // no es crítico: la foto antigua se queda en disco
        }
    }
}
