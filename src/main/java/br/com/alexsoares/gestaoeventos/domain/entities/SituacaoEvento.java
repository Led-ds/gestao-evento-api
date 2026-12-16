package br.com.alexsoares.gestaoeventos.domain.entities;

import jakarta.persistence.EnumeratedValue;

public enum SituacaoEvento {
    RASCUNHO("DRAFT"),
    PUBLICADO("PUBLISHED"),
    CANCELADO("CANCELLED"),
    CONCLUIDO("COMPLETED");

    @EnumeratedValue
    private final String codigoPersistido;

    SituacaoEvento(String codigoPersistido) {
        this.codigoPersistido = codigoPersistido;
    }

    public String getCodigoPersistido() {
        return codigoPersistido;
    }

    public boolean podeTransicionarPara(SituacaoEvento destino) {
        return switch (this) {
            case RASCUNHO -> destino == PUBLICADO || destino == CANCELADO;
            case PUBLICADO -> destino == CONCLUIDO || destino == CANCELADO;
            case CANCELADO, CONCLUIDO -> false;
        };
    }

    public boolean permiteEdicao() {
        return this == RASCUNHO || this == PUBLICADO;
    }

    public boolean ehFinal() {
        return this == CANCELADO || this == CONCLUIDO;
    }
}
