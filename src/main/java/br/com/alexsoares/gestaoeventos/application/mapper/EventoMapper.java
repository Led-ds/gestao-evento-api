package br.com.alexsoares.gestaoeventos.application.mapper;

import br.com.alexsoares.gestaoeventos.application.dto.EventoPaginaResposta;
import br.com.alexsoares.gestaoeventos.application.dto.EventoRequisicao;
import br.com.alexsoares.gestaoeventos.application.dto.EventoResposta;
import br.com.alexsoares.gestaoeventos.domain.entities.Evento;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

@Component
public class EventoMapper {

    public Evento paraEntidade(EventoRequisicao requisicao, OffsetDateTime agora) {
        return Evento.construtor()
                .titulo(requisicao.titulo())
                .descricao(requisicao.descricao())
                .inicioEm(requisicao.inicioEm())
                .terminoEm(requisicao.terminoEm())
                .local(requisicao.local())
                .capacidade(requisicao.capacidade())
                .agora(agora)
                .criar();
    }

    public EventoResposta paraResposta(Evento evento) {
        return new EventoResposta(
                evento.getId(),
                evento.getTitulo(),
                evento.getDescricao(),
                evento.getInicioEm(),
                evento.getTerminoEm(),
                evento.getLocal(),
                evento.getCapacidade(),
                evento.getTotalInscritos(),
                evento.getVagasDisponiveis(),
                evento.getSituacao().getCodigoPersistido(),
                evento.getCriadoEm(),
                evento.getAtualizadoEm(),
                evento.getVersao()
        );
    }

    public EventoPaginaResposta paraPaginaResposta(Page<Evento> paginaEventos) {
        List<EventoResposta> conteudo = paginaEventos.getContent()
                .stream()
                .map(this::paraResposta)
                .toList();

        return new EventoPaginaResposta(
                conteudo,
                paginaEventos.getNumber(),
                paginaEventos.getSize(),
                paginaEventos.getTotalElements(),
                paginaEventos.getTotalPages(),
                paginaEventos.isFirst(),
                paginaEventos.isLast()
        );
    }
}
