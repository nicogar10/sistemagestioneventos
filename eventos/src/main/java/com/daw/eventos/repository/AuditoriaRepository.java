package com.daw.eventos.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.daw.eventos.model.Auditoria;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {
}
