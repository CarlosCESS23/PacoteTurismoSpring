package com.example.pacoteturismospring.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class PassagemClient {

    private final RestClient restClient;
    private final String rota;

    public PassagemClient(
            @Value("${api.passagens.url}") String baseUrl,
            @Value("${api.passagens.rota:/passagens}") String rota) {
        this.restClient = RestClient.create(baseUrl);
        this.rota = rota;
    }
    public Object buscarPorDestino(String destino) {
        return restClient.get()
                .uri(rota + "?destino={destino}", destino)
                .retrieve()
                .body(Object.class);
    }
}
