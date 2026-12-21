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
        // los enlaces anteriores sin usar dejan de valer
        for (TokenSeguridad antiguo : tokenRepository.findByUsuarioAndTipoAndUtilizadoFalse(usuario, tipo)) {
            antiguo.setUtilizado(true);
        }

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

    // solo comprueba, no gasta el token
    @Transactional(readOnly = true)
    public boolean esValido(String token, TipoToken tipo) {
        return buscarValido(token, tipo).isPresent();
    }

    // si es válido lo marca como usado y devuelve su usuario
    @Transactional
    public Optional<Usuario> consumir(String token, TipoToken tipo) {
        Optional<TokenSeguridad> valido = buscarValido(token, tipo);
        if (valido.isEmpty()) {
            return Optional.empty();
        }
        TokenSeguridad t = valido.get();
        t.setUtilizado(true);
        return Optional.of(t.getUsuario());
    }

    private Optional<TokenSeguridad> buscarValido(String token, TipoToken tipo) {
        return tokenRepository.findByTokenHash(hash(token))
                .filter(t -> t.getTipo() == tipo)
                .filter(t -> !t.isUtilizado())
                .filter(t -> t.getFechaExpiracion().isAfter(LocalDateTime.now()));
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