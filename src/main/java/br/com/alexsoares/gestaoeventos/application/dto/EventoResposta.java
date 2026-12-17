package br.com.alexsoares.gestaoeventos.application.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

@Schema(name = "EventoResposta", description = "Representação de um evento retornado pela API")
public record EventoResposta(

        @Schema(description = "Identificador único do evento", example = "1")
        @JsonProperty("id")
        Long id,

        @Schema(description = "Título do evento", example = "Fórum Nacional de Inovação Portuária 2027")
        @JsonProperty("title")
        String titulo,

        @Schema(description = "Descrição detalhada do evento", example = "Encontro sobre automação de terminais, logística marítima e descarbonização portuária")
        @JsonProperty("description")
        String descricao,

        @Schema(description = "Data e hora de início do evento", example = "2027-05-10T09:00:00Z")
        @JsonProperty("startAt")
        OffsetDateTime inicioEm,

        @Schema(description = "Data e hora de término do evento", example = "2027-05-10T18:00:00Z")
        @JsonProperty("endAt")
        OffsetDateTime terminoEm,

        @Schema(description = "Local do evento", example = "Terminal de Passageiros - Porto de Santos")
        @JsonProperty("location")
        String local,

        @Schema(description = "Capacidade máxima de participantes", example = "150")
        @JsonProperty("capacity")
        Integer capacidade,

        @Schema(description = "Total de participantes inscritos", example = "0")
        @JsonProperty("registeredCount")
        Integer totalInscritos,

        @Schema(description = "Quantidade de vagas ainda disponíveis", example = "150")
        @JsonProperty("availableSeats")
        Integer vagasDisponiveis,

        @Schema(description = "Situação atual do evento", example = "PUBLISHED", allowableValues = {"PUBLISHED", "CANCELLED"})
        @JsonProperty("status")
        String situacao,

        @Schema(description = "Data e hora de criação do registro", example = "2026-12-15T10:00:00Z")
        @JsonProperty("createdAt")
        OffsetDateTime criadoEm,

        @Schema(description = "Data e hora da última atualização", example = "2026-12-15T10:00:00Z")
        @JsonProperty("updatedAt")
        OffsetDateTime atualizadoEm,

        @Schema(description = "Versão de controle de concorrência otimista", example = "0")
        @JsonProperty("version")
        Long versao
) {
}
