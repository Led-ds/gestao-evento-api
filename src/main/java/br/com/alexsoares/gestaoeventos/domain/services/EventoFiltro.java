package br.com.alexsoares.gestaoeventos.domain.services;

import br.com.alexsoares.gestaoeventos.domain.entities.SituacaoEvento;

import java.time.OffsetDateTime;

public record EventoFiltro(
        String busca,
        SituacaoEvento situacao,
        OffsetDateTime inicioDe,
        OffsetDateTime inicioAte
) {

    public static EventoFiltro vazio() {
        return new EventoFiltro(null, null, null, null);
    }
}
