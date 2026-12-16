package br.com.alexsoares.gestaoeventos.domain.exceptions;

public class InvalidEventDataException extends DomainException {

    public static final String CODE = "INVALID_EVENT_DATA";

    public InvalidEventDataException(String message) {
        super(CODE, message);
    }
}
