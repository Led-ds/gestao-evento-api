package br.com.alexsoares.gestaoeventos.domain.services;

import br.com.alexsoares.gestaoeventos.application.dto.EventoRequisicao;
import br.com.alexsoares.gestaoeventos.application.dto.EventoResposta;
import br.com.alexsoares.gestaoeventos.application.mapper.EventoMapper;
import br.com.alexsoares.gestaoeventos.domain.entities.Evento;
import br.com.alexsoares.gestaoeventos.domain.entities.SituacaoEvento;
import br.com.alexsoares.gestaoeventos.domain.exceptions.EventNotFoundException;
import br.com.alexsoares.gestaoeventos.infrastructure.repositories.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventServiceImplTest {

    private static final Instant INSTANTE_FIXO = Instant.parse("2026-12-15T10:00:00Z");
    private static final OffsetDateTime AGORA = OffsetDateTime.ofInstant(INSTANTE_FIXO, ZoneOffset.UTC);
    private static final OffsetDateTime INICIO = AGORA.plusDays(3);
    private static final OffsetDateTime TERMINO = INICIO.plusHours(2);

    @Mock
    private EventRepository eventRepository;

    private EventoServicoImpl eventoServico;

    @BeforeEach
    void setUp() {
        Clock clockFixo = Clock.fixed(INSTANTE_FIXO, ZoneOffset.UTC);
        eventoServico = new EventoServicoImpl(eventRepository, new EventoMapper(), clockFixo);
    }

    @Test
    @DisplayName("Deve cadastrar evento já como PUBLISHED quando não há conflito de agenda")
    void deveCadastrarEventoSemConflito() {
        EventoRequisicao requisicao = new EventoRequisicao(
                "Fórum Nacional de Inovação Portuária 2027",
                "Encontro sobre logística marítima e automação de terminais",
                INICIO,
                TERMINO,
                "Terminal de Passageiros - Porto de Santos",
                150
        );

        when(eventRepository.existeConflitoDeAgenda(
                "Terminal de Passageiros - Porto de Santos", INICIO, TERMINO
        )).thenReturn(false);
        when(eventRepository.save(any(Evento.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EventoResposta criado = eventoServico.cadastrar(requisicao);

        assertThat(criado.titulo()).isEqualTo("Fórum Nacional de Inovação Portuária 2027");
        assertThat(criado.situacao()).isEqualTo("PUBLISHED");
        assertThat(criado.criadoEm()).isEqualTo(AGORA);
        verify(eventRepository).save(any(Evento.class));
    }

    @Test
    @DisplayName("Deve buscar evento ativo por ID ou lançar EventNotFoundException")
    void deveBuscarEventoAtivoPorIdOuLancarExcecao() {
        Evento evento = criarEvento("Simpósio de Operações Portuárias", "Porto de Santos", 80);
        when(eventRepository.findByIdAndExcluidoEmIsNull(1L)).thenReturn(Optional.of(evento));
        when(eventRepository.findByIdAndExcluidoEmIsNull(99L)).thenReturn(Optional.empty());

        EventoResposta resposta = eventoServico.buscarPorId(1L);

        assertThat(resposta.titulo()).isEqualTo("Simpósio de Operações Portuárias");
        assertThat(resposta.local()).isEqualTo("Porto de Santos");
        assertThat(resposta.situacao()).isEqualTo("PUBLISHED");
        assertThatThrownBy(() -> eventoServico.buscarPorId(99L))
                .isInstanceOf(EventNotFoundException.class);
    }

    @Test
    @DisplayName("Deve excluir evento logicamente preenchendo deleted_at e sincronizando situação para CANCELADO")
    void deveExcluirEventoLogicamente() {
        Evento evento = criarEvento("Workshop de Cabotagem", "Porto de Paranaguá", 50);
        when(eventRepository.findByIdAndExcluidoEmIsNull(1L)).thenReturn(Optional.of(evento));
        when(eventRepository.save(evento)).thenReturn(evento);

        eventoServico.excluir(1L);

        assertThat(evento.estaExcluido()).isTrue();
        assertThat(evento.getExcluidoEm()).isEqualTo(AGORA);
        assertThat(evento.getSituacao()).isEqualTo(SituacaoEvento.CANCELADO);
        verify(eventRepository).save(evento);
    }

    @Test
    @DisplayName("Deve expor apenas PUBLISHED e CANCELLED como valores do enum SituacaoEvento")
    void devePossuirApenasDoisEstadosDeNegocio() {
        assertThat(SituacaoEvento.values())
                .containsExactly(SituacaoEvento.PUBLICADO, SituacaoEvento.CANCELADO);
        assertThat(SituacaoEvento.PUBLICADO.getCodigoPersistido()).isEqualTo("PUBLISHED");
        assertThat(SituacaoEvento.CANCELADO.getCodigoPersistido()).isEqualTo("CANCELLED");
    }

    private Evento criarEvento(String titulo, String local, Integer capacidade) {
        return Evento.construtor()
                .titulo(titulo)
                .descricao(null)
                .inicioEm(INICIO)
                .terminoEm(TERMINO)
                .local(local)
                .capacidade(capacidade)
                .agora(AGORA)
                .criar();
    }
}
