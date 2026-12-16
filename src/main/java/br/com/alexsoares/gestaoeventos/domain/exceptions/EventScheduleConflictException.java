package br.com.alexsoares.gestaoeventos.domain.exceptions;

public class EventScheduleConflictException extends DomainException {

    public static final String CODE = "EVENT_SCHEDULE_CONFLICT";

    public EventScheduleConflictException(String location) {
        super(CODE, "Já existe um evento ativo agendado no local '%s' para o período informado.".formatted(location));
    }
}
