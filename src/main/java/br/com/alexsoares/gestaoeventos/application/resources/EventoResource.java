package br.com.alexsoares.gestaoeventos.application.resources;

import br.com.alexsoares.gestaoeventos.application.dto.EventoPaginaResposta;
import br.com.alexsoares.gestaoeventos.application.dto.EventoRequisicao;
import br.com.alexsoares.gestaoeventos.application.dto.EventoResposta;
import br.com.alexsoares.gestaoeventos.application.openapi.EventoResourceOpenApi;
import br.com.alexsoares.gestaoeventos.domain.entities.SituacaoEvento;
import br.com.alexsoares.gestaoeventos.domain.exceptions.InvalidEventDataException;
import br.com.alexsoares.gestaoeventos.domain.services.EventoFiltro;
import br.com.alexsoares.gestaoeventos.domain.services.EventoServico;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/events")
public class EventoResource implements EventoResourceOpenApi {

    private static final int TAMANHO_MAXIMO_PAGINA = 100;

    private final EventoServico eventoServico;

    public EventoResource(EventoServico eventoServico) {
        this.eventoServico = eventoServico;
    }

    @Override
    @GetMapping
    public ResponseEntity<EventoPaginaResposta> listar(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "startFrom", required = false) String startFrom,
            @RequestParam(name = "startTo", required = false) String startTo
    ) {
        Pageable paginacao = criarPaginacao(page, size);
        EventoFiltro filtro = new EventoFiltro(
                search,
                converterStatus(status),
                converterDataHora(startFrom, "startFrom"),
                converterDataHora(startTo, "startTo")
        );
        EventoPaginaResposta resposta = eventoServico.listar(filtro, paginacao);
        return ResponseEntity.ok(resposta);
    }

    @Override
    @GetMapping("/{id}")
    public ResponseEntity<EventoResposta> buscarPorId(@PathVariable Long id) {
        EventoResposta resposta = eventoServico.buscarPorId(id);
        return ResponseEntity.ok(resposta);
    }

    @Override
    @PostMapping
    public ResponseEntity<EventoResposta> cadastrar(@Valid @RequestBody EventoRequisicao requisicao) {
        EventoResposta eventoCriado = eventoServico.cadastrar(requisicao);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(eventoCriado.id())
                .toUri();
        return ResponseEntity.created(localizacao).body(eventoCriado);
    }

    @Override
    @PutMapping("/{id}")
    public ResponseEntity<EventoResposta> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody EventoRequisicao requisicao
    ) {
        EventoResposta eventoAtualizado = eventoServico.atualizar(id, requisicao);
        return ResponseEntity.ok(eventoAtualizado);
    }

    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        eventoServico.excluir(id);
        return ResponseEntity.noContent().build();
    }

    private Pageable criarPaginacao(int page, int size) {
        if (page < 0) {
            throw new InvalidEventDataException("O parâmetro 'page' deve ser maior ou igual a zero.");
        }
        if (size < 1 || size > TAMANHO_MAXIMO_PAGINA) {
            throw new InvalidEventDataException(
                    "O parâmetro 'size' deve estar entre 1 e %d.".formatted(TAMANHO_MAXIMO_PAGINA)
            );
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "inicioEm"));
    }

    private SituacaoEvento converterStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String valor = status.trim();
        for (SituacaoEvento situacao : SituacaoEvento.values()) {
            if (situacao.getCodigoPersistido().equals(valor)) {
                return situacao;
            }
        }
        throw new InvalidEventDataException(
                "Parâmetro 'status' inválido: '%s'. Valores aceitos: PUBLISHED, CANCELLED.".formatted(valor)
        );
    }

    private OffsetDateTime converterDataHora(String valor, String nomeParametro) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(valor.trim());
        } catch (DateTimeParseException ex) {
            throw new InvalidEventDataException(
                    "Parâmetro '%s' inválido: '%s'. Informe data e hora no formato ISO-8601 com offset ou Z."
                            .formatted(nomeParametro, valor.trim())
            );
        }
    }
}
