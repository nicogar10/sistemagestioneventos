package com.daw.eventos.service;

import com.daw.eventos.model.TipoToken;
import com.daw.eventos.model.TokenSeguridad;
import com.daw.eventos.model.Usuario;
import com.daw.eventos.repository.TokenSeguridadRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class TokenService {

    private final TokenSeguridadRepository tokenRepository;
    private final SecureRandom random = new SecureRandom();

    public TokenService(TokenSeguridadRepository tokenRepository) {

        this.tokenRepository = tokenRepository;

    }

    @Transactional
    public String crear(Usuario usuario, TipoToken tipo, Duration validez) {

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        TokenSeguridad t = new TokenSeguridad();
        t.setTokenHash(hash(token));
        t.setTipo(tipo);
        t.setFechaExpiracion(LocalDateTime.now().plus(validez));
        t.setUsuario(usuario);
        tokenRepository.save(t);

        return token;

    }

    @Transactional
    public Optional<Usuario> consumir(String token, TipoToken tipo) {

        Optional<TokenSeguridad> encontrado = tokenRepository.findByTokenHash(hash(token));
        if (encontrado.isEmpty()) {
            return Optional.empty();
        }

        TokenSeguridad t = encontrado.get();
        if (t.getTipo() != tipo || t.isUtilizado()
                || t.getFechaExpiracion().isBefore(LocalDateTime.now())) {
            return Optional.empty();
        }

        t.setUtilizado(true);
        return Optional.of(t.getUsuario());

    }

    private String hash(String token) {

        try {

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(token.getBytes(StandardCharsets.UTF_8)));

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(e);
            
        }

    }

}