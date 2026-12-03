package com.example.pacoteturismospring;

import com.example.pacoteturismospring.DTO.PacoteOutputDTO;
import com.example.pacoteturismospring.DTO.PacoteOutputDTO.ItemResumoDTO;
import com.example.pacoteturismospring.client.PassagemClient;
import com.example.pacoteturismospring.ennum.ItemServico;
import com.example.pacoteturismospring.repository.ItemRepository;
import com.example.pacoteturismospring.repository.PacoteRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:turismo-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PacoteTurismoSpringApplicationTests {

    private static final Map<SimuladorTurismo, HttpServer> SERVIDORES = new EnumMap<>(SimuladorTurismo.class);
    private static final String PACOTES = "/api/pacotes";

    @LocalServerPort
    private int porta;

    @Autowired
    private PacoteRepository pacoteRepository;

    @Autowired
    private ItemRepository itemRepository;

    @DynamicPropertySource
    static void configurarSimuladores(DynamicPropertyRegistry propriedades) throws IOException {
        try {
            for (SimuladorTurismo simulador : SimuladorTurismo.values()) {
                HttpServer servidor = simulador.iniciar(0);
                SERVIDORES.put(simulador, servidor);
                String servico = simulador.name().toLowerCase(Locale.ROOT);
                propriedades.add("api." + servico + ".url",
                        () -> "http://127.0.0.1:" + servidor.getAddress().getPort());
            }
        } catch (IOException | RuntimeException e) {
            pararSimuladores();
            throw e;
        }
    }

    @AfterAll
    static void pararSimuladores() {
        SERVIDORES.values().forEach(servidor -> servidor.stop(0));
        SERVIDORES.clear();
    }

    @Test
    void criaConsultaEExcluiPacoteComOsQuatroServicos() {
        RestClient api = cliente();
        long pacotesAntes = pacoteRepository.count();
        long itensAntes = itemRepository.count();

        var criacao = api.post().uri(PACOTES).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("destino", "  Belém  ")).retrieve().toEntity(PacoteOutputDTO.class);

        assertThat(criacao.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        PacoteOutputDTO pacote = criacao.getBody();
        assertThat(pacote).isNotNull();
        assertThat(pacote.id()).isPositive();
        assertThat(pacote.destino()).isEqualTo("Belém");
        assertThat(pacote.total()).isEqualTo(1250.0);
        assertThat(pacote.itens()).containsExactlyInAnyOrder(
                new ItemResumoDTO(ItemServico.AEREO, 650.0),
                new ItemResumoDTO(ItemServico.HOTEL, 400.0),
                new ItemResumoDTO(ItemServico.CARRO, 150.0),
                new ItemResumoDTO(ItemServico.SEGURO, 50.0));
        assertThat(pacoteRepository.count()).isEqualTo(pacotesAntes + 1);
        assertThat(itemRepository.count()).isEqualTo(itensAntes + 4);

        var listagem = api.get().uri(PACOTES).retrieve().toEntity(PacoteOutputDTO[].class);
        assertThat(listagem.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(listagem.getBody()).filteredOn(item -> item.id().equals(pacote.id()))
                .singleElement().satisfies(item -> {
                    assertThat(item.destino()).isEqualTo(pacote.destino());
                    assertThat(item.total()).isEqualTo(pacote.total());
                    assertThat(item.itens()).containsExactlyInAnyOrderElementsOf(pacote.itens());
                });

        String rota = PACOTES + "/" + pacote.id();
        var consulta = api.get().uri(rota).retrieve().toEntity(PacoteOutputDTO.class);
        assertThat(consulta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(consulta.getBody()).isNotNull();
        assertThat(consulta.getBody().itens()).containsExactlyInAnyOrderElementsOf(pacote.itens());

        assertThat(api.delete().uri(rota).retrieve().toBodilessEntity().getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(api.get().uri(rota).retrieve().toBodilessEntity().getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(api.delete().uri(rota).retrieve().toBodilessEntity().getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(pacoteRepository.count()).isEqualTo(pacotesAntes);
        assertThat(itemRepository.count()).isEqualTo(itensAntes);
    }

    @Test
    void criaPacotesParaOsTrintaDestinosDosCatalogos() {
        Map<ItemServico, Map<String, Integer>> catalogos = Map.of(
                ItemServico.AEREO, catalogo(SimuladorTurismo.PASSAGENS, "/api/passagens"),
                ItemServico.HOTEL, catalogo(SimuladorTurismo.HOTEIS, "/api/hoteis"),
                ItemServico.CARRO, catalogo(SimuladorTurismo.CARROS, "/api/carros"),
                ItemServico.SEGURO, catalogo(SimuladorTurismo.SEGUROS, "/api/seguros"));
        var destinos = catalogos.get(ItemServico.AEREO).keySet();
        assertThat(destinos).hasSize(30).contains("Manaus", "Foz do Iguaçu", "Bonito");
        catalogos.values().forEach(ofertas -> assertThat(ofertas.keySet()).isEqualTo(destinos));

        RestClient api = cliente();
        for (String destino : destinos) {
            var criacao = api.post().uri(PACOTES).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("destino", destino)).retrieve().toEntity(PacoteOutputDTO.class);

            assertThat(criacao.getStatusCode()).as("Criação para %s", destino).isEqualTo(HttpStatus.CREATED);
            PacoteOutputDTO pacote = criacao.getBody();
            assertThat(pacote).isNotNull();
            assertThat(pacote.destino()).isEqualTo(destino);
            List<ItemResumoDTO> itensEsperados = catalogos.entrySet().stream()
                    .map(entrada -> new ItemResumoDTO(entrada.getKey(), entrada.getValue().get(destino)))
                    .toList();
            assertThat(pacote.itens()).containsExactlyInAnyOrderElementsOf(itensEsperados);
            assertThat(pacote.total()).isEqualTo(itensEsperados.stream().mapToDouble(ItemResumoDTO::valor).sum());
        }
    }

    @Test
    void filtraCatalogoAereoPorCodigoIataQuandoServidorNaoAplicaFiltro() {
        HttpServer servidor = SERVIDORES.get(SimuladorTurismo.PASSAGENS);
        servidor.createContext("/catalogo-aereo", requisicao -> {
            try (requisicao) {
                byte[] corpo = """
                        [{"destino":"MCP","preco":400},{"destino":"BEL","preco":550},
                         {"destino":"BEL","preco":650}]
                        """.getBytes(StandardCharsets.UTF_8);
                requisicao.getResponseHeaders().set("Content-Type", "application/json");
                requisicao.sendResponseHeaders(200, corpo.length);
                requisicao.getResponseBody().write(corpo);
            }
        });
        PassagemClient client = new PassagemClient(
                "http://127.0.0.1:" + servidor.getAddress().getPort(), "/catalogo-aereo", true);

        assertThat(client.buscarPorDestino("Belém")).isEqualTo(List.of(Map.of("destino", "BEL", "preco", 550)));
        assertThat(client.buscarPorDestino("Manaus")).isEqualTo(List.of());
    }

    @Test
    void destinoSemOfertaNaoGravaPacoteNemItens() {
        long pacotesAntes = pacoteRepository.count();
        long itensAntes = itemRepository.count();

        var resposta = cliente().post().uri(PACOTES).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("destino", "Cidade sem oferta")).retrieve().toBodilessEntity();

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(pacoteRepository.count()).isEqualTo(pacotesAntes);
        assertThat(itemRepository.count()).isEqualTo(itensAntes);
    }

    private Map<String, Integer> catalogo(SimuladorTurismo simulador, String rota) {
        int portaServico = SERVIDORES.get(simulador).getAddress().getPort();
        Oferta[] ofertas = RestClient.create("http://127.0.0.1:" + portaServico)
                .get().uri(rota).retrieve().body(Oferta[].class);

        assertThat(ofertas).hasSize(30);
        return List.of(ofertas).stream().collect(Collectors.toMap(Oferta::destino, Oferta::valor));
    }

    private record Oferta(String destino, int valor) {
    }

    private RestClient cliente() {
        return RestClient.builder()
                .baseUrl("http://127.0.0.1:" + porta)
                .defaultStatusHandler(status -> status.isError(), (requisicao, resposta) -> { })
                .build();
    }
}
