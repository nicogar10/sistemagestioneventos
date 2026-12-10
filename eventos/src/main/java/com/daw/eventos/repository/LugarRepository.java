package com.daw.eventos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.daw.eventos.model.Lugar;

public interface LugarRepository extends JpaRepository<Lugar, Long> {

}