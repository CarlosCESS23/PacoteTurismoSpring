package com.example.pacoteturismospring;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class SimuladorTurismo {

    public static void main(String[] args) throws IOException {
        Map<String, Integer> precos = Map.of(
                "/passagens", 650,
                "/hoteis", 400,
                "/carros", 150,
                "/seguros", 50
        );

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 8081), 0);

        servidor.createContext("/", requisicao -> {
            var uri = requisicao.getRequestURI();
            String consulta = uri.getRawQuery() == null ? ""
                    : URLDecoder.decode(uri.getRawQuery(), StandardCharsets.UTF_8);
            Integer valor = precos.get(uri.getPath());

            boolean encontrado = valor != null && consulta.equalsIgnoreCase("destino=Belém");
            int status = encontrado ? 200 : 404;
            String json = encontrado
                    ? "{\"destino\":\"Belém\",\"valor\":" + valor + "}"
                    : "{\"mensagem\":\"Serviço ou destino não encontrado\"}";

            byte[] corpo = json.getBytes(StandardCharsets.UTF_8);
            requisicao.getResponseHeaders().set("Content-Type", "application/json");
            requisicao.sendResponseHeaders(status, corpo.length);

            try (var resposta = requisicao.getResponseBody()) {
                resposta.write(corpo);
            }

            System.out.printf("GET %s?%s → %d%n", uri.getPath(), consulta, status);
        });

        servidor.start();
        System.out.println("Simulador disponível em http://127.0.0.1:8081");
    }
}