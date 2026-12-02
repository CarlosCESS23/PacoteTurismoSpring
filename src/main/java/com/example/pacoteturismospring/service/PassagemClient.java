package com.example.pacoteturismospring.service;

import com.example.pacoteturismospring.DTO.OpcaoServicoDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class PassagemClient {

    private final RestClient restClient;

    public PassagemClient(@Value("${api.passagens.url}") String baseUrl) {
        this.restClient = RestClient.create(baseUrl);
    }
    public OpcaoServicoDTO[] buscarPorDestino(String destino) {
        return restClient.get()
                .uri("/passagens?destino={destino}", destino)
                .retrieve()
                .body(OpcaoServicoDTO[].class);
    }
}