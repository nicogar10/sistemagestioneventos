package com.daw.eventos.repository;

import com.daw.eventos.model.TipoToken;
import com.daw.eventos.model.TokenSeguridad;
import com.daw.eventos.model.Usuario;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TokenSeguridadRepository extends JpaRepository<TokenSeguridad, Long> {

    Optional<TokenSeguridad> findByTokenHash(String tokenHash);

    List<TokenSeguridad> findByUsuarioAndTipoAndUtilizadoFalse(Usuario usuario, TipoToken tipo);
    
}