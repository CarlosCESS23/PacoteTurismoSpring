package com.example.pacoteturismospring.controller;

import com.example.pacoteturismospring.DTO.PacoteInputDTO;
import com.example.pacoteturismospring.DTO.PacoteOutputDTO;
import com.example.pacoteturismospring.service.PacoteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/pacotes")
public class PacoteController {
    private final PacoteService pacoteService;

    public PacoteController(PacoteService pacoteService) {
        this.pacoteService = pacoteService;
    }

    @PostMapping
    public ResponseEntity<PacoteOutputDTO> criar(
            @RequestBody PacoteInputDTO inputDTO) {

        PacoteOutputDTO pacoteCriado = pacoteService.create(inputDTO);

        return ResponseEntity.status(HttpStatus.CREATED).body(pacoteCriado);
    }

    @GetMapping
    public ResponseEntity<List<PacoteOutputDTO>> listarTodos() {
        return ResponseEntity.ok(pacoteService.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PacoteOutputDTO> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(pacoteService.buscar(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        pacoteService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
