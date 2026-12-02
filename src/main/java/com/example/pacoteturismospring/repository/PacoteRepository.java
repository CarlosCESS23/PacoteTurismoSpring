package com.example.pacoteturismospring.repository;

import com.example.pacoteturismospring.model.Pacote;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PacoteRepository extends JpaRepository<Pacote, Long> {
}