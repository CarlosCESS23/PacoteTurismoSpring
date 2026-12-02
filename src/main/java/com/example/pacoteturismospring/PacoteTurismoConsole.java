package com.example.pacoteturismospring;

import com.example.pacoteturismospring.DTO.PacoteOutputDTO;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.Scanner;
import java.util.Map;

public class PacoteTurismoConsole {
    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("Qual o seu destino?:");
        String destino= scanner.nextLine().trim();

        PacoteOutputDTO pacote = RestClient.create("http://localhost:8080")
                .post()
                .uri("/api/pacotes")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("destino", destino))
                .retrieve()
                .body(PacoteOutputDTO.class);
    }
}
