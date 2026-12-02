package com.example.pacoteturismospring.DTO;

import com.example.pacoteturismospring.PacoteTurismoSpringApplication;
import com.example.pacoteturismospring.model.Pacote;

public class PacoteInputDTO {
    private String destino;
    // itens também precisa ser adicionado????

    public PacoteInputDTO(){}

    public String getDestino() {
        return destino;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public Pacote build(){
        Pacote pacote = new Pacote();
        pacote.setDestino(this.destino);
        return pacote;
    }
}
