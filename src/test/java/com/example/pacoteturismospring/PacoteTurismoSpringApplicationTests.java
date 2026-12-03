package com.example.pacoteturismospring;

import com.example.pacoteturismospring.DTO.PacoteOutputDTO;
import com.example.pacoteturismospring.DTO.PacoteOutputDTO.ItemResumoDTO;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:turismo-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PacoteTurismoSpringApplicationTests {

    private static final List<HttpServer> SERVIDORES = new ArrayList<>();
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
                SERVIDORES.add(servidor);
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
        SERVIDORES.forEach(servidor -> servidor.stop(0));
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
    void destinoSemOfertaNaoGravaPacoteNemItens() {
        long pacotesAntes = pacoteRepository.count();
        long itensAntes = itemRepository.count();

        var resposta = cliente().post().uri(PACOTES).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("destino", "Manaus")).retrieve().toBodilessEntity();

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(pacoteRepository.count()).isEqualTo(pacotesAntes);
        assertThat(itemRepository.count()).isEqualTo(itensAntes);
    }

    private RestClient cliente() {
        return RestClient.builder()
                .baseUrl("http://127.0.0.1:" + porta)
                .defaultStatusHandler(status -> status.isError(), (requisicao, resposta) -> { })
                .build();
    }
}
