package com.example.pacoteturismospring.service;

import com.example.pacoteturismospring.DTO.PacoteOutputDTO;
import com.example.pacoteturismospring.DTO.PacoteInputDTO;
import com.example.pacoteturismospring.model.Pacote;
import com.example.pacoteturismospring.repository.PacoteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PacoteService {

    @Autowired
    private PacoteRepository pacoteRepository;

    public PacoteOutputDTO create(PacoteInputDTO inputDTO){
        Pacote pacote = inputDTO.build();

        var passagem = passagemClient.buscarPorDestino(destino);
        var hotel = hotelClient.buscarPorDestino(destino);
        var carro = carroClient.buscarPorDestino(destino);
        var seguro = seguroClient.buscarPorDestino(destino);

        Pacote salvo = pacoteRepository.save(pacote);
        return new PacoteOutputDTO(salvo);
    }
}
