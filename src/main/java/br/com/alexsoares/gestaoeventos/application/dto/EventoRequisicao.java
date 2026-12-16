package br.com.alexsoares.gestaoeventos.application.dto;

import br.com.alexsoares.gestaoeventos.domain.entities.Evento;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

@Schema(name = "EventoRequisicao", description = "Dados enviados para cadastrar ou atualizar um evento")
public record EventoRequisicao(

        @Schema(description = "Título do evento", example = "Fórum Nacional de Inovação Portuária 2027")
        @JsonProperty("title")
        @NotBlank(message = "O título do evento é obrigatório.")
        @Size(
                min = Evento.TAMANHO_MINIMO_TITULO,
                max = Evento.TAMANHO_MAXIMO_TITULO,
                message = "O título deve ter entre 3 e 150 caracteres."
        )
        String titulo,

        @Schema(description = "Descrição detalhada do evento", example = "Encontro sobre automação de terminais, logística marítima e descarbonização portuária")
        @JsonProperty("description")
        @Size(
                max = Evento.TAMANHO_MAXIMO_DESCRICAO,
                message = "A descrição deve ter no máximo 2000 caracteres."
        )
        String descricao,

        @Schema(description = "Data e hora de início do evento", example = "2027-05-10T09:00:00Z")
        @JsonProperty("startAt")
        @NotNull(message = "A data de início do evento é obrigatória.")
        @FutureOrPresent(message = "A data de início do evento não pode estar no passado.")
        OffsetDateTime inicioEm,

        @Schema(description = "Data e hora de término do evento", example = "2027-05-10T18:00:00Z")
        @JsonProperty("endAt")
        @NotNull(message = "A data de término do evento é obrigatória.")
        OffsetDateTime terminoEm,

        @Schema(description = "Local onde o evento será realizado", example = "Terminal de Passageiros - Porto de Santos")
        @JsonProperty("location")
        @NotBlank(message = "O local do evento é obrigatório.")
        @Size(
                min = Evento.TAMANHO_MINIMO_LOCAL,
                max = Evento.TAMANHO_MAXIMO_LOCAL,
                message = "O local deve ter entre 3 e 255 caracteres."
        )
        String local,

        @Schema(description = "Capacidade máxima de participantes", example = "150")
        @JsonProperty("capacity")
        @NotNull(message = "A capacidade do evento é obrigatória.")
        @Min(
                value = Evento.CAPACIDADE_MINIMA,
                message = "A capacidade do evento deve ser de pelo menos 1 vaga."
        )
        Integer capacidade
) {
}
