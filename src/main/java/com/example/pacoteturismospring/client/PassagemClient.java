package com.example.pacoteturismospring.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PassagemClient {

    private static final Map<String, String> CODIGOS_POR_CIDADE = Map.of(
            "BELEM", "BEL",
            "BOA VISTA", "BVB",
            "MACAPA", "MCP",
            "PORTO VELHO", "PVH",
            "PALMAS", "PMW");

    private final RestClient restClient;
    private final String rota;
    private final boolean catalogoIata;

    public PassagemClient(
            @Value("${api.passagens.url}") String baseUrl,
            @Value("${api.passagens.rota:/passagens}") String rota,
            @Value("${api.passagens.catalogo-iata:false}") boolean catalogoIata) {
        this.restClient = RestClient.create(baseUrl);
        this.rota = rota;
        this.catalogoIata = catalogoIata;
    }

    public Object buscarPorDestino(String destino) {
        if (catalogoIata) {
            return buscarNoCatalogo(destino);
        }
        return restClient.get()
                .uri(rota + "?destino={destino}", destino)
                .retrieve()
                .body(Object.class);
    }

    private List<?> buscarNoCatalogo(String destino) {
        String cidadeOuCodigo = Normalizer.normalize(destino, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT);
        String codigo = CODIGOS_POR_CIDADE.getOrDefault(cidadeOuCodigo, cidadeOuCodigo);

        // A API da turma devolve todos os voos, mesmo quando recebe ?destino=BEL.
        Object resposta = restClient.get().uri(rota).retrieve().body(Object.class);
        if (!(resposta instanceof List<?> passagens)) {
            throw new RestClientException("A API de passagens deve devolver uma lista.");
        }
        return passagens.stream()
                .filter(passagem -> passagem instanceof Map<?, ?> dados
                        && dados.get("destino") instanceof String aeroporto
                        && codigo.equalsIgnoreCase(aeroporto))
                .limit(1)
                .toList();
    }
}
