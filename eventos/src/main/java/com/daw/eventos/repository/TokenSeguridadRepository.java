package com.daw.eventos.repository;

import com.daw.eventos.model.TokenSeguridad;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TokenSeguridadRepository extends JpaRepository<TokenSeguridad, Long> {

    Optional<TokenSeguridad> findByTokenHash(String tokenHash);
    
}