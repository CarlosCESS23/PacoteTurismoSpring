package com.example.pacoteturismospring;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public enum SimuladorTurismo {
    PASSAGENS("/passagens", 0, 650),
    HOTEIS("/hoteis", 1, 400),
    CARROS("/carros", 2, 150),
    SEGUROS("/seguros", 3, 50);

    private final String rota;
    private final int deslocamentoPorta;
    private final int valor;

    SimuladorTurismo(String rota, int deslocamentoPorta, int valor) {
        this.rota = rota;
        this.deslocamentoPorta = deslocamentoPorta;
        this.valor = valor;
    }

    public static void main(String[] args) throws IOException {
        int portaInicial = args.length == 0 ? 8081 : Integer.parseInt(args[0]);
        if (portaInicial < 1 || portaInicial > 65535 - SEGUROS.deslocamentoPorta) {
            throw new IllegalArgumentException("Informe uma porta inicial entre 1 e 65532.");
        }
        List<HttpServer> servidores = new ArrayList<>();
        try {
            for (SimuladorTurismo simulador : values()) {
                int porta = portaInicial + simulador.deslocamentoPorta;
                servidores.add(simulador.iniciar(porta));
                System.out.printf("http://127.0.0.1:%d%s%n", porta, simulador.rota);
            }
        } catch (IOException | RuntimeException e) {
            servidores.forEach(servidor -> servidor.stop(0));
            throw e;
        }
    }

    HttpServer iniciar(int porta) throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", porta), 0);
        servidor.createContext(rota, this::consultar);
        servidor.start();
        return servidor;
    }

    private void consultar(HttpExchange requisicao) throws IOException {
        try (requisicao) {
            var uri = requisicao.getRequestURI();
            if (!uri.getPath().equals(rota)) {
                requisicao.sendResponseHeaders(404, -1);
                return;
            }
            if (!requisicao.getRequestMethod().equals("GET")) {
                requisicao.getResponseHeaders().set("Allow", "GET");
                requisicao.sendResponseHeaders(405, -1);
                return;
            }

            String consulta = uri.getRawQuery();
            boolean destinoDisponivel = consulta != null && Arrays.stream(consulta.split("&"))
                    .filter(parametro -> parametro.startsWith("destino="))
                    .map(parametro -> URLDecoder.decode(parametro.substring("destino=".length()),
                            StandardCharsets.UTF_8))
                    .anyMatch("Belém"::equalsIgnoreCase);

            String json = destinoDisponivel
                    ? "{\"destino\":\"Belém\",\"valor\":" + valor + "}"
                    : "[]";
            byte[] corpo = json.getBytes(StandardCharsets.UTF_8);
            requisicao.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            requisicao.sendResponseHeaders(200, corpo.length);
            requisicao.getResponseBody().write(corpo);
        }
    }
}
