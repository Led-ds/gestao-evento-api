package br.com.alexsoares.gestaoeventos.domain.services;

import br.com.alexsoares.gestaoeventos.application.dto.EventoPaginaResposta;
import br.com.alexsoares.gestaoeventos.application.dto.EventoRequisicao;
import br.com.alexsoares.gestaoeventos.application.dto.EventoResposta;
import org.springframework.data.domain.Pageable;

public interface EventoServico {

    EventoResposta cadastrar(EventoRequisicao requisicao);

    EventoResposta buscarPorId(Long id);

    EventoPaginaResposta listar(EventoFiltro filtro, Pageable paginacao);

    EventoResposta atualizar(Long id, EventoRequisicao requisicao);

    EventoResposta publicar(Long id);

    EventoResposta cancelar(Long id);

    EventoResposta concluir(Long id);

    EventoResposta reservarVagas(Long id, int quantidade);

    EventoResposta liberarVagas(Long id, int quantidade);

    void excluir(Long id);
}
