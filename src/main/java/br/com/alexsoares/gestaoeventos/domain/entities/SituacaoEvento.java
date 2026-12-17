package br.com.alexsoares.gestaoeventos.domain.entities;

public enum SituacaoEvento {
    PUBLICADO("PUBLISHED"),
    CANCELADO("CANCELLED");

    private final String codigoPersistido;

    SituacaoEvento(String codigoPersistido) {
        this.codigoPersistido = codigoPersistido;
    }

    public String getCodigoPersistido() {
        return codigoPersistido;
    }

    public boolean podeTransicionarPara(SituacaoEvento destino) {
        return this == PUBLICADO && destino == CANCELADO;
    }

    public boolean permiteEdicao() {
        return this == PUBLICADO;
    }

    public boolean ehFinal() {
        return this == CANCELADO;
    }
}
