package br.com.alexsoares.gestaoeventos.domain.services;

import br.com.alexsoares.gestaoeventos.application.dto.EventoPaginaResposta;
import br.com.alexsoares.gestaoeventos.application.dto.EventoRequisicao;
import br.com.alexsoares.gestaoeventos.application.dto.EventoResposta;
import br.com.alexsoares.gestaoeventos.application.mapper.EventoMapper;
import br.com.alexsoares.gestaoeventos.domain.entities.Evento;
import br.com.alexsoares.gestaoeventos.domain.entities.SituacaoEvento;
import br.com.alexsoares.gestaoeventos.domain.exceptions.EventNotFoundException;
import br.com.alexsoares.gestaoeventos.domain.exceptions.EventScheduleConflictException;
import br.com.alexsoares.gestaoeventos.domain.exceptions.InvalidEventDataException;
import br.com.alexsoares.gestaoeventos.infrastructure.repositories.EventRepository;
import br.com.alexsoares.gestaoeventos.infrastructure.repositories.EventSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
public class EventoServicoImpl implements EventoServico {

    private final EventRepository eventRepository;
    private final EventoMapper eventoMapper;
    private final Clock clock;

    public EventoServicoImpl(EventRepository eventRepository, EventoMapper eventoMapper, Clock clock) {
        this.eventRepository = eventRepository;
        this.eventoMapper = eventoMapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public EventoResposta cadastrar(EventoRequisicao requisicao) {
        if (requisicao == null) {
            throw new InvalidEventDataException("Os dados do evento são obrigatórios.");
        }

        Evento evento = eventoMapper.paraEntidade(requisicao, horarioAtual());

        boolean possuiConflito = eventRepository.existeConflitoDeAgenda(
                evento.getLocal(),
                evento.getInicioEm(),
                evento.getTerminoEm(),
                SituacaoEvento.CANCELADO
        );
        if (possuiConflito) {
            throw new EventScheduleConflictException(evento.getLocal());
        }

        Evento eventoSalvo = eventRepository.save(evento);
        return eventoMapper.paraResposta(eventoSalvo);
    }

    @Override
    @Transactional(readOnly = true)
    public EventoResposta buscarPorId(Long id) {
        return eventoMapper.paraResposta(buscarEventoAtivo(id));
    }

    @Override
    @Transactional(readOnly = true)
    public EventoPaginaResposta listar(EventoFiltro filtro, Pageable paginacao) {
        if (filtro != null
                && filtro.inicioDe() != null
                && filtro.inicioAte() != null
                && filtro.inicioAte().isBefore(filtro.inicioDe())) {
            throw new InvalidEventDataException("A data final do filtro não pode ser anterior à data inicial.");
        }
        Page<Evento> pagina = eventRepository.findAll(EventSpecifications.porFiltro(filtro), paginacao);
        return eventoMapper.paraPaginaResposta(pagina);
    }

    @Override
    @Transactional
    public EventoResposta atualizar(Long id, EventoRequisicao requisicao) {
        if (requisicao == null) {
            throw new InvalidEventDataException("Os dados de atualização do evento são obrigatórios.");
        }

        Evento evento = buscarEventoAtivo(id);
        evento.atualizarDetalhes(
                requisicao.titulo(),
                requisicao.descricao(),
                requisicao.inicioEm(),
                requisicao.terminoEm(),
                requisicao.local(),
                requisicao.capacidade(),
                horarioAtual()
        );

        boolean possuiConflito = eventRepository.existeConflitoDeAgendaExcluindoId(
                id,
                evento.getLocal(),
                evento.getInicioEm(),
                evento.getTerminoEm(),
                SituacaoEvento.CANCELADO
        );
        if (possuiConflito) {
            throw new EventScheduleConflictException(evento.getLocal());
        }

        Evento eventoAtualizado = eventRepository.save(evento);
        return eventoMapper.paraResposta(eventoAtualizado);
    }

    @Override
    @Transactional
    public EventoResposta publicar(Long id) {
        Evento evento = buscarEventoAtivo(id);
        evento.publicar(horarioAtual());
        return eventoMapper.paraResposta(eventRepository.save(evento));
    }

    @Override
    @Transactional
    public EventoResposta cancelar(Long id) {
        Evento evento = buscarEventoAtivo(id);
        evento.cancelar(horarioAtual());
        return eventoMapper.paraResposta(eventRepository.save(evento));
    }

    @Override
    @Transactional
    public EventoResposta concluir(Long id) {
        Evento evento = buscarEventoAtivo(id);
        evento.concluir(horarioAtual());
        return eventoMapper.paraResposta(eventRepository.save(evento));
    }

    @Override
    @Transactional
    public EventoResposta reservarVagas(Long id, int quantidade) {
        Evento evento = buscarEventoAtivo(id);
        evento.reservarVagas(quantidade, horarioAtual());
        return eventoMapper.paraResposta(eventRepository.save(evento));
    }

    @Override
    @Transactional
    public EventoResposta liberarVagas(Long id, int quantidade) {
        Evento evento = buscarEventoAtivo(id);
        evento.liberarVagas(quantidade, horarioAtual());
        return eventoMapper.paraResposta(eventRepository.save(evento));
    }

    @Override
    @Transactional
    public void excluir(Long id) {
        Evento evento = buscarEventoAtivo(id);
        evento.excluirLogicamente(horarioAtual());
        eventRepository.save(evento);
    }

    private Evento buscarEventoAtivo(Long id) {
        if (id == null) {
            throw new InvalidEventDataException("O identificador do evento é obrigatório.");
        }
        return eventRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new EventNotFoundException(id));
    }

    private OffsetDateTime horarioAtual() {
        return OffsetDateTime.now(clock).withOffsetSameInstant(ZoneOffset.UTC);
    }
}
