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
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

public enum SimuladorTurismo {
    PASSAGENS("/api/passagens", 0, Destino::passagem),
    HOTEIS("/api/hoteis", 1, Destino::hotel),
    CARROS("/api/carros", 2, Destino::carro),
    SEGUROS("/api/seguros", 3, Destino::seguro);

    private record Destino(String nome, int passagem, int hotel, int carro, int seguro) {
    }

    private static final List<Destino> CATALOGO = List.of(
            new Destino("Belém", 650, 400, 150, 50),
            new Destino("Manaus", 720, 360, 170, 55),
            new Destino("Macapá", 680, 290, 155, 48),
            new Destino("Boa Vista", 760, 310, 185, 58),
            new Destino("Porto Velho", 790, 320, 165, 53),
            new Destino("Rio Branco", 830, 280, 175, 54),
            new Destino("Palmas", 570, 305, 160, 46),
            new Destino("São Luís", 610, 340, 145, 47),
            new Destino("Teresina", 590, 255, 135, 41),
            new Destino("Fortaleza", 540, 390, 168, 49),
            new Destino("Natal", 620, 375, 158, 45),
            new Destino("João Pessoa", 560, 325, 148, 43),
            new Destino("Recife", 580, 385, 152, 51),
            new Destino("Maceió", 630, 420, 157, 52),
            new Destino("Aracaju", 600, 315, 142, 44),
            new Destino("Salvador", 555, 410, 163, 56),
            new Destino("Brasília", 470, 355, 172, 42),
            new Destino("Goiânia", 495, 300, 138, 40),
            new Destino("Cuiabá", 710, 330, 190, 57),
            new Destino("Campo Grande", 665, 295, 182, 47),
            new Destino("Belo Horizonte", 460, 365, 156, 39),
            new Destino("Vitória", 510, 350, 149, 46),
            new Destino("Rio de Janeiro", 520, 490, 198, 62),
            new Destino("São Paulo", 450, 455, 205, 60),
            new Destino("Curitiba", 530, 345, 154, 44),
            new Destino("Florianópolis", 660, 465, 187, 59),
            new Destino("Porto Alegre", 640, 380, 173, 52),
            new Destino("Foz do Iguaçu", 750, 405, 177, 56),
            new Destino("Santarém", 690, 335, 162, 49),
            new Destino("Bonito", 870, 510, 210, 65)
    );

    private final String rota;
    private final int deslocamentoPorta;
    private final ToIntFunction<Destino> preco;

    SimuladorTurismo(String rota, int deslocamentoPorta, ToIntFunction<Destino> preco) {
        this.rota = rota;
        this.deslocamentoPorta = deslocamentoPorta;
        this.preco = preco;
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

            byte[] corpo = ofertas(uri.getRawQuery()).getBytes(StandardCharsets.UTF_8);
            requisicao.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            requisicao.sendResponseHeaders(200, corpo.length);
            requisicao.getResponseBody().write(corpo);
        }
    }

    private String ofertas(String consulta) {
        if (consulta == null || consulta.isEmpty()) {
            return CATALOGO.stream().map(this::jsonOferta)
                    .collect(Collectors.joining(",", "[", "]"));
        }

        String destino = Arrays.stream(consulta.split("&"))
                .filter(parametro -> parametro.startsWith("destino="))
                .map(parametro -> URLDecoder.decode(parametro.substring("destino=".length()),
                        StandardCharsets.UTF_8).strip())
                .findFirst().orElse("");

        return CATALOGO.stream()
                .filter(oferta -> oferta.nome().equalsIgnoreCase(destino))
                .findFirst().map(this::jsonOferta).orElse("[]");
    }

    private String jsonOferta(Destino destino) {
        return "{\"destino\":\"" + destino.nome() + "\",\"valor\":" + preco.applyAsInt(destino) + "}";
    }
}
