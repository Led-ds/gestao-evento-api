package br.com.alexsoares.gestaoeventos.application.openapi;

import br.com.alexsoares.gestaoeventos.application.dto.EventoPaginaResposta;
import br.com.alexsoares.gestaoeventos.application.dto.EventoRequisicao;
import br.com.alexsoares.gestaoeventos.application.dto.EventoResposta;
import br.com.alexsoares.gestaoeventos.domain.handlers.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Eventos", description = "Endpoints para gerenciamento de eventos")
public interface EventoResourceOpenApi {

    @Operation(
            summary = "Listar eventos com paginação e filtros opcionais",
            description = "Retorna uma página de eventos publicados e cancelados, permitindo filtrar por busca textual, situação e período inicial inclusivo."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Página de eventos retornada com sucesso",
                    content = @Content(schema = @Schema(implementation = EventoPaginaResposta.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Parâmetros de paginação ou filtro inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))
            )
    })
    ResponseEntity<EventoPaginaResposta> listar(
            @Parameter(description = "Número da página (inicia em 0)", example = "0") int page,
            @Parameter(description = "Quantidade de itens por página (entre 1 e 100)", example = "10") int size,
            @Parameter(description = "Busca parcial (case-insensitive) no título ou local do evento", example = "Porto") String search,
            @Parameter(
                    description = "Situação do evento",
                    example = "PUBLISHED",
                    schema = @Schema(allowableValues = {"PUBLISHED", "CANCELLED"})
            ) String status,
            @Parameter(
                    description = "Data/hora inicial mínima (inclusiva) em ISO-8601 com offset ou Z",
                    example = "2027-05-10T09:00:00-03:00"
            ) String startFrom,
            @Parameter(
                    description = "Data/hora inicial máxima (inclusiva) em ISO-8601 com offset ou Z",
                    example = "2027-05-10T18:00:00-03:00"
            ) String startTo
    );

    @Operation(
            summary = "Consultar evento ativo por ID",
            description = "Retorna os detalhes de um evento ativo pelo identificador informado."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Evento encontrado",
                    content = @Content(schema = @Schema(implementation = EventoResposta.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Evento ativo não encontrado",
                    content = @Content(schema = @Schema(implementation = ApiError.class))
            )
    })
    ResponseEntity<EventoResposta> buscarPorId(
            @Parameter(description = "Identificador do evento", example = "1") Long id
    );

    @Operation(
            summary = "Cadastrar novo evento",
            description = "Cria um novo evento em situação inicial publicada e retorna o cabeçalho Location."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Evento criado com sucesso",
                    headers = @Header(
                            name = "Location",
                            description = "URI do evento recém-criado",
                            schema = @Schema(type = "string", example = "/api/events/1")
                    ),
                    content = @Content(schema = @Schema(implementation = EventoResposta.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados de entrada inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Conflito de agenda no local e período informados",
                    content = @Content(schema = @Schema(implementation = ApiError.class))
            )
    })
    ResponseEntity<EventoResposta> cadastrar(EventoRequisicao requisicao);

    @Operation(
            summary = "Atualizar evento existente",
            description = "Atualiza os dados de um evento ativo existente."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Evento atualizado com sucesso",
                    content = @Content(schema = @Schema(implementation = EventoResposta.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados de entrada inválidos",
                    content = @Content(schema = @Schema(implementation = ApiError.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Evento ativo não encontrado",
                    content = @Content(schema = @Schema(implementation = ApiError.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Conflito de estado, capacidade ou agenda",
                    content = @Content(schema = @Schema(implementation = ApiError.class))
            )
    })
    ResponseEntity<EventoResposta> atualizar(
            @Parameter(description = "Identificador do evento", example = "1") Long id,
            EventoRequisicao requisicao
    );

    @Operation(
            summary = "Excluir evento logicamente",
            description = "Realiza a exclusão lógica do evento, preenchendo deleted_at e marcando-o como cancelado, mantendo o registro no banco de dados."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Evento excluído logicamente com sucesso"),
            @ApiResponse(
                    responseCode = "404",
                    description = "Evento ativo não encontrado",
                    content = @Content(schema = @Schema(implementation = ApiError.class))
            )
    })
    ResponseEntity<Void> excluir(
            @Parameter(description = "Identificador do evento", example = "1") Long id
    );
}
