package br.com.alexsoares.gestaoeventos.domain.entities;

import br.com.alexsoares.gestaoeventos.domain.exceptions.EventCapacityExceededException;
import br.com.alexsoares.gestaoeventos.domain.exceptions.InvalidEventDataException;
import br.com.alexsoares.gestaoeventos.domain.exceptions.InvalidEventStateException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

@Getter
@Entity(name = "Event")
@Table(name = "events")
public class Evento {

    public static final int TAMANHO_MINIMO_TITULO = 3;
    public static final int TAMANHO_MAXIMO_TITULO = 150;
    public static final int TAMANHO_MAXIMO_DESCRICAO = 2000;
    public static final int TAMANHO_MINIMO_LOCAL = 3;
    public static final int TAMANHO_MAXIMO_LOCAL = 255;
    public static final int CAPACIDADE_MINIMA = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = TAMANHO_MAXIMO_TITULO)
    private String titulo;

    @Column(name = "description", length = TAMANHO_MAXIMO_DESCRICAO)
    private String descricao;

    @Column(name = "start_at", nullable = false)
    private OffsetDateTime inicioEm;

    @Column(name = "end_at", nullable = false)
    private OffsetDateTime terminoEm;

    @Column(name = "location", nullable = false, length = TAMANHO_MAXIMO_LOCAL)
    private String local;

    @Column(name = "capacity", nullable = false)
    private Integer capacidade;

    @Column(name = "registered_count", nullable = false)
    private Integer totalInscritos;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SituacaoEvento situacao;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadoEm;

    @Column(name = "deleted_at")
    private OffsetDateTime excluidoEm;

    @Version
    @Column(name = "version", nullable = false)
    private Long versao;

    protected Evento() {
        // Construtor exigido pelo JPA
    }

    @Builder(builderMethodName = "construtor", buildMethodName = "criar", builderClassName = "Construtor")
    private Evento(
            String titulo,
            String descricao,
            OffsetDateTime inicioEm,
            OffsetDateTime terminoEm,
            String local,
            Integer capacidade,
            OffsetDateTime agora
    ) {
        OffsetDateTime dataHoraReferencia = validarDataHoraReferencia(agora);
        this.titulo = validarTitulo(titulo);
        this.descricao = validarDescricao(descricao);
        this.local = validarLocal(local);
        validarPeriodo(inicioEm, terminoEm);
        if (!inicioEm.isAfter(dataHoraReferencia)) {
            throw new InvalidEventDataException("A data de início do evento deve estar no futuro.");
        }
        this.inicioEm = inicioEm;
        this.terminoEm = terminoEm;
        this.capacidade = validarCapacidade(capacidade);
        this.totalInscritos = 0;
        this.situacao = SituacaoEvento.RASCUNHO;
        this.criadoEm = dataHoraReferencia;
        this.atualizadoEm = dataHoraReferencia;
    }

    public void atualizarDetalhes(
            String titulo,
            String descricao,
            OffsetDateTime inicioEm,
            OffsetDateTime terminoEm,
            String local,
            Integer capacidade,
            OffsetDateTime agora
    ) {
        OffsetDateTime dataHoraReferencia = validarDataHoraReferencia(agora);
        garantirNaoExcluido();
        if (!this.situacao.permiteEdicao()) {
            throw new InvalidEventStateException(
                    "Não é possível editar um evento com situação %s.".formatted(this.situacao)
            );
        }

        String tituloValidado = validarTitulo(titulo);
        String descricaoValidada = validarDescricao(descricao);
        String localValidado = validarLocal(local);
        validarPeriodo(inicioEm, terminoEm);
        Integer capacidadeValidada = validarCapacidade(capacidade);

        if (capacidadeValidada < this.totalInscritos) {
            throw new EventCapacityExceededException(
                    "A capacidade (%d) não pode ser menor que o total de inscritos (%d)."
                            .formatted(capacidadeValidada, this.totalInscritos)
            );
        }

        this.titulo = tituloValidado;
        this.descricao = descricaoValidada;
        this.inicioEm = inicioEm;
        this.terminoEm = terminoEm;
        this.local = localValidado;
        this.capacidade = capacidadeValidada;
        this.atualizadoEm = dataHoraReferencia;
    }

    public void publicar(OffsetDateTime agora) {
        OffsetDateTime dataHoraReferencia = validarDataHoraReferencia(agora);
        garantirNaoExcluido();
        garantirTransicaoPermitida(SituacaoEvento.PUBLICADO);
        if (!this.inicioEm.isAfter(dataHoraReferencia)) {
            throw new InvalidEventStateException("Não é possível publicar um evento cuja data de início já passou.");
        }
        this.situacao = SituacaoEvento.PUBLICADO;
        this.atualizadoEm = dataHoraReferencia;
    }

    public void cancelar(OffsetDateTime agora) {
        OffsetDateTime dataHoraReferencia = validarDataHoraReferencia(agora);
        garantirNaoExcluido();
        garantirTransicaoPermitida(SituacaoEvento.CANCELADO);
        this.situacao = SituacaoEvento.CANCELADO;
        this.atualizadoEm = dataHoraReferencia;
    }

    public void concluir(OffsetDateTime agora) {
        OffsetDateTime dataHoraReferencia = validarDataHoraReferencia(agora);
        garantirNaoExcluido();
        garantirTransicaoPermitida(SituacaoEvento.CONCLUIDO);
        this.situacao = SituacaoEvento.CONCLUIDO;
        this.atualizadoEm = dataHoraReferencia;
    }

    public void reservarVagas(int quantidade, OffsetDateTime agora) {
        OffsetDateTime dataHoraReferencia = validarDataHoraReferencia(agora);
        garantirNaoExcluido();
        if (this.situacao != SituacaoEvento.PUBLICADO) {
            throw new InvalidEventStateException("Somente eventos publicados aceitam reserva de vagas.");
        }
        if (!dataHoraReferencia.isBefore(this.terminoEm)) {
            throw new InvalidEventStateException("Não é possível reservar vagas para um evento já encerrado.");
        }
        if (quantidade <= 0) {
            throw new InvalidEventDataException("A quantidade de vagas para reserva deve ser maior que zero.");
        }
        if (!possuiVagasDisponiveis(quantidade)) {
            throw new EventCapacityExceededException("Não há vagas disponíveis suficientes para a reserva solicitada.");
        }
        this.totalInscritos += quantidade;
        this.atualizadoEm = dataHoraReferencia;
    }

    public void liberarVagas(int quantidade, OffsetDateTime agora) {
        OffsetDateTime dataHoraReferencia = validarDataHoraReferencia(agora);
        garantirNaoExcluido();
        if (quantidade <= 0) {
            throw new InvalidEventDataException("A quantidade de vagas para liberação deve ser maior que zero.");
        }
        if (quantidade > this.totalInscritos) {
            throw new InvalidEventDataException("Não é possível liberar mais vagas do que o total já inscrito.");
        }
        this.totalInscritos -= quantidade;
        this.atualizadoEm = dataHoraReferencia;
    }

    public void excluirLogicamente(OffsetDateTime agora) {
        OffsetDateTime dataHoraReferencia = validarDataHoraReferencia(agora);
        garantirNaoExcluido();
        this.excluidoEm = dataHoraReferencia;
        this.atualizadoEm = dataHoraReferencia;
    }

    public int getVagasDisponiveis() {
        return this.capacidade - this.totalInscritos;
    }

    public boolean possuiVagasDisponiveis(int quantidade) {
        return quantidade > 0 && quantidade <= getVagasDisponiveis();
    }

    public boolean estaExcluido() {
        return this.excluidoEm != null;
    }

    private void garantirNaoExcluido() {
        if (estaExcluido()) {
            throw new InvalidEventStateException("Não é possível realizar operações em um evento excluído.");
        }
    }

    private void garantirTransicaoPermitida(SituacaoEvento destino) {
        if (!this.situacao.podeTransicionarPara(destino)) {
            throw new InvalidEventStateException(
                    "Transição de situação inválida: %s -> %s.".formatted(this.situacao, destino)
            );
        }
    }

    private static OffsetDateTime validarDataHoraReferencia(OffsetDateTime agora) {
        if (agora == null) {
            throw new InvalidEventDataException("A data/hora de referência é obrigatória.");
        }
        return agora;
    }

    private static String validarTitulo(String titulo) {
        if (titulo == null || titulo.isBlank()) {
            throw new InvalidEventDataException("O título do evento é obrigatório.");
        }
        String tituloNormalizado = titulo.trim();
        if (tituloNormalizado.length() < TAMANHO_MINIMO_TITULO || tituloNormalizado.length() > TAMANHO_MAXIMO_TITULO) {
            throw new InvalidEventDataException(
                    "O título deve ter entre %d e %d caracteres."
                            .formatted(TAMANHO_MINIMO_TITULO, TAMANHO_MAXIMO_TITULO)
            );
        }
        return tituloNormalizado;
    }

    private static String validarDescricao(String descricao) {
        if (descricao == null || descricao.isBlank()) {
            return null;
        }
        String descricaoNormalizada = descricao.trim();
        if (descricaoNormalizada.length() > TAMANHO_MAXIMO_DESCRICAO) {
            throw new InvalidEventDataException(
                    "A descrição deve ter no máximo %d caracteres.".formatted(TAMANHO_MAXIMO_DESCRICAO)
            );
        }
        return descricaoNormalizada;
    }

    private static String validarLocal(String local) {
        if (local == null || local.isBlank()) {
            throw new InvalidEventDataException("O local do evento é obrigatório.");
        }
        String localNormalizado = local.trim();
        if (localNormalizado.length() < TAMANHO_MINIMO_LOCAL || localNormalizado.length() > TAMANHO_MAXIMO_LOCAL) {
            throw new InvalidEventDataException(
                    "O local deve ter entre %d e %d caracteres."
                            .formatted(TAMANHO_MINIMO_LOCAL, TAMANHO_MAXIMO_LOCAL)
            );
        }
        return localNormalizado;
    }

    private static void validarPeriodo(OffsetDateTime inicioEm, OffsetDateTime terminoEm) {
        if (inicioEm == null) {
            throw new InvalidEventDataException("A data de início do evento é obrigatória.");
        }
        if (terminoEm == null) {
            throw new InvalidEventDataException("A data de término do evento é obrigatória.");
        }
        if (!terminoEm.isAfter(inicioEm)) {
            throw new InvalidEventDataException("A data de término deve ser posterior à data de início.");
        }
    }

    private static Integer validarCapacidade(Integer capacidade) {
        if (capacidade == null || capacidade < CAPACIDADE_MINIMA) {
            throw new InvalidEventDataException(
                    "A capacidade do evento deve ser de pelo menos %d vaga.".formatted(CAPACIDADE_MINIMA)
            );
        }
        return capacidade;
    }
}
