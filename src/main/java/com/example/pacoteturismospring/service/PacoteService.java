package com.example.pacoteturismospring.service;

import com.example.pacoteturismospring.DTO.PacoteInputDTO;
import com.example.pacoteturismospring.DTO.PacoteOutputDTO;
import com.example.pacoteturismospring.client.CarroClient;
import com.example.pacoteturismospring.client.HotelClient;
import com.example.pacoteturismospring.client.PassagemClient;
import com.example.pacoteturismospring.client.SeguroClient;
import com.example.pacoteturismospring.ennum.ItemServico;
import com.example.pacoteturismospring.model.Item;
import com.example.pacoteturismospring.model.Pacote;
import com.example.pacoteturismospring.repository.ItemRepository;
import com.example.pacoteturismospring.repository.PacoteRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Service
public class PacoteService {

    private final PacoteRepository pacoteRepository;
    private final ItemRepository itemRepository;
    private final PassagemClient passagemClient;
    private final HotelClient hotelClient;
    private final CarroClient carroClient;
    private final SeguroClient seguroClient;

    @Value("${api.passagens.campo-valor:valor}")
    private String campoValorPassagem;

    @Value("${api.hoteis.campo-valor:valor}")
    private String campoValorHotel;

    @Value("${api.carros.campo-valor:valor}")
    private String campoValorCarro;

    @Value("${api.seguros.campo-valor:valor}")
    private String campoValorSeguro;

    public PacoteService(PacoteRepository pacoteRepository, ItemRepository itemRepository,
                         PassagemClient passagemClient, HotelClient hotelClient,
                         CarroClient carroClient, SeguroClient seguroClient) {
        this.pacoteRepository = pacoteRepository;
        this.itemRepository = itemRepository;
        this.passagemClient = passagemClient;
        this.hotelClient = hotelClient;
        this.carroClient = carroClient;
        this.seguroClient = seguroClient;
    }

    @Transactional
    public PacoteOutputDTO create(PacoteInputDTO inputDTO) {
        String destinoInformado = inputDTO.getDestino();

        if (destinoInformado == null || destinoInformado.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Informe o destino.");
        }

        String destino = destinoInformado.trim();
        Pacote pacote = inputDTO.build();
        pacote.setDestino(destino);

        List<Item> itens = List.of(
                consultarItem(ItemServico.AEREO, campoValorPassagem, () -> passagemClient.buscarPorDestino(destino))
//                consultarItem(ItemServico.HOTEL, campoValorHotel, () -> hotelClient.buscarPorDestino(destino)),
//                consultarItem(ItemServico.CARRO, campoValorCarro, () -> carroClient.buscarPorDestino(destino)),
//                consultarItem(ItemServico.SEGURO, campoValorSeguro, () -> seguroClient.buscarPorDestino(destino))
        );

        for (Item item : itemRepository.saveAll(itens)) {
            pacote.adicionarItens(item);
        }

        return new PacoteOutputDTO(pacoteRepository.save(pacote));
    }

    @Transactional(readOnly = true)
    public PacoteOutputDTO buscar(Long id) {
        return pacoteRepository.findById(id)
                .map(PacoteOutputDTO::new)
                .orElseThrow(() -> pacoteNaoEncontrado(id));
    }

    @Transactional(readOnly = true)
    public List<PacoteOutputDTO> listarTodos() {
        return pacoteRepository.findAll().stream()
                .map(PacoteOutputDTO::new)
                .toList();
    }

    @Transactional
    public void excluir(Long id) {
        Pacote pacote = pacoteRepository.buscarParaExclusao(id)
                .orElseThrow(() -> pacoteNaoEncontrado(id));
        List<Long> idsItens = pacote.getItens().stream().map(Item::getId).toList();

        pacoteRepository.delete(pacote);
        pacoteRepository.flush();
        if (!idsItens.isEmpty()) {
            itemRepository.excluirSemPacote(idsItens);
        }
    }

    private ResponseStatusException pacoteNaoEncontrado(Long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Pacote " + id + " não encontrado.");
    }

    private Item consultarItem(ItemServico tipo, String campoValor, Supplier<Object> consulta) {
        Object resposta;
        try {
            resposta = consulta.get();
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Falha ao consultar o serviço " + tipo + ".", e);
        }

        if (resposta instanceof List<?> opcoes) {
            if (opcoes.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Nenhuma opção encontrada para " + tipo + " no destino informado.");
            }
            resposta = opcoes.get(0);
        }

        if (resposta instanceof Map<?, ?> dados && dados.get(campoValor) != null) {
            try {
                double valor = Double.parseDouble(dados.get(campoValor).toString());
                if (Double.isFinite(valor) && valor >= 0) {
                    return new Item(tipo, valor);
                }
            } catch (NumberFormatException e) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Valor inválido retornado pelo serviço " + tipo + ".", e);
            }
        }

        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "A resposta de " + tipo + " não contém um valor válido no campo " + campoValor + ".");
    }
}
