package br.com.alexsoares.gestaoeventos.domain.exceptions;

public class EventCapacityExceededException extends DomainException {

    public static final String CODE = "EVENT_CAPACITY_EXCEEDED";

    public EventCapacityExceededException(String message) {
        super(CODE, message);
    }
}
