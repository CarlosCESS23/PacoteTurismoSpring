package com.example.pacoteturismospring.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class HotelClient {
    private final RestClient restClient;
    private final String rota;

    public HotelClient(
            @Value("${api.hoteis.url}") String baseUrl,
            @Value("${api.hoteis.rota:/hoteis}") String rota) {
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
