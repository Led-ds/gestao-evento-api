package br.com.alexsoares.gestaoeventos.infrastructure.repositories;

import br.com.alexsoares.gestaoeventos.domain.entities.Evento;
import br.com.alexsoares.gestaoeventos.domain.entities.SituacaoEvento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Evento, Long>, JpaSpecificationExecutor<Evento> {

    Optional<Evento> findByIdAndExcluidoEmIsNull(Long id);

    @Query("""
            SELECT COUNT(e) > 0
            FROM Event e
            WHERE e.excluidoEm IS NULL
              AND e.situacao <> :situacaoCancelada
              AND LOWER(e.local) = LOWER(:local)
              AND e.inicioEm < :terminoEm
              AND e.terminoEm > :inicioEm
            """)
    boolean existeConflitoDeAgenda(
            @Param("local") String local,
            @Param("inicioEm") OffsetDateTime inicioEm,
            @Param("terminoEm") OffsetDateTime terminoEm,
            @Param("situacaoCancelada") SituacaoEvento situacaoCancelada
    );

    @Query("""
            SELECT COUNT(e) > 0
            FROM Event e
            WHERE e.excluidoEm IS NULL
              AND e.id <> :idIgnorado
              AND e.situacao <> :situacaoCancelada
              AND LOWER(e.local) = LOWER(:local)
              AND e.inicioEm < :terminoEm
              AND e.terminoEm > :inicioEm
            """)
    boolean existeConflitoDeAgendaExcluindoId(
            @Param("idIgnorado") Long idIgnorado,
            @Param("local") String local,
            @Param("inicioEm") OffsetDateTime inicioEm,
            @Param("terminoEm") OffsetDateTime terminoEm,
            @Param("situacaoCancelada") SituacaoEvento situacaoCancelada
    );
}
