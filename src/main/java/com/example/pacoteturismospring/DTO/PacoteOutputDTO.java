package com.example.pacoteturismospring.DTO;

import com.example.pacoteturismospring.ennum.ItemServico;
import com.example.pacoteturismospring.model.Pacote;

import java.util.List;

public record PacoteOutputDTO(
        Long id,
        String destino,
        List<ItemResumoDTO> itens,
        double total
) {
    public PacoteOutputDTO(Pacote pacote) {
        this(
                pacote.getId(),
                pacote.getDestino(),
                pacote.getItens().stream()
                        .map(item -> new ItemResumoDTO(item.getTipo(), item.getValor()))
                        .toList(),
                pacote.getTotal()
        );
    }

    public record ItemResumoDTO(ItemServico tipo, double valor) {
    }
}