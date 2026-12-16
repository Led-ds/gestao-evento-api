package br.com.alexsoares.gestaoeventos.domain.exceptions;

public class EventNotFoundException extends DomainException {

    public static final String CODE = "EVENT_NOT_FOUND";

    public EventNotFoundException(Long id) {
        super(CODE, "Evento com id %d não encontrado.".formatted(id));
    }
}
