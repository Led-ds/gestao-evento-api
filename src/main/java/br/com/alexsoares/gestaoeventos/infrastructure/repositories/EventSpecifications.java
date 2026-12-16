package br.com.alexsoares.gestaoeventos.infrastructure.repositories;

import br.com.alexsoares.gestaoeventos.domain.entities.Evento;
import br.com.alexsoares.gestaoeventos.domain.services.EventoFiltro;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class EventSpecifications {

    private EventSpecifications() {
    }

    public static Specification<Evento> porFiltro(EventoFiltro filtro) {
        return (root, query, cb) -> {
            List<Predicate> predicados = new ArrayList<>();
            predicados.add(cb.isNull(root.get("excluidoEm")));

            if (filtro != null) {
                if (filtro.situacao() != null) {
                    predicados.add(cb.equal(root.get("situacao"), filtro.situacao()));
                }
                if (filtro.busca() != null && !filtro.busca().isBlank()) {
                    String padrao = "%" + filtro.busca().trim().toLowerCase() + "%";
                    Predicate correspondeTitulo = cb.like(cb.lower(root.get("titulo")), padrao);
                    Predicate correspondeLocal = cb.like(cb.lower(root.get("local")), padrao);
                    predicados.add(cb.or(correspondeTitulo, correspondeLocal));
                }
                if (filtro.inicioDe() != null) {
                    predicados.add(cb.greaterThanOrEqualTo(root.get("inicioEm"), filtro.inicioDe()));
                }
                if (filtro.inicioAte() != null) {
                    predicados.add(cb.lessThanOrEqualTo(root.get("inicioEm"), filtro.inicioAte()));
                }
            }

            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }
}
