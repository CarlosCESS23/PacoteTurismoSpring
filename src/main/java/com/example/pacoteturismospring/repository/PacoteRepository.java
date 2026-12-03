package com.example.pacoteturismospring.repository;

import com.example.pacoteturismospring.model.Pacote;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PacoteRepository extends JpaRepository<Pacote, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select pacote from Pacote pacote where pacote.id = :id")
    Optional<Pacote> buscarParaExclusao(@Param("id") Long id);
}
