package br.com.alexsoares.gestaoeventos.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(name = "EventoPaginaResposta", description = "Resposta paginada de eventos ativos")
public record EventoPaginaResposta(

        @Schema(description = "Lista de eventos da página atual")
        @JsonProperty("content")
        List<EventoResposta> conteudo,

        @Schema(description = "Índice da página atual (base 0)", example = "0")
        @JsonProperty("page")
        int pagina,

        @Schema(description = "Quantidade máxima de itens por página", example = "10")
        @JsonProperty("size")
        int tamanho,

        @Schema(description = "Total de eventos ativos encontrados", example = "25")
        @JsonProperty("totalElements")
        long totalElementos,

        @Schema(description = "Total de páginas disponíveis", example = "3")
        @JsonProperty("totalPages")
        int totalPaginas,

        @Schema(description = "Indica se esta é a primeira página", example = "true")
        @JsonProperty("first")
        boolean primeira,

        @Schema(description = "Indica se esta é a última página", example = "false")
        @JsonProperty("last")
        boolean ultima
) {
}
