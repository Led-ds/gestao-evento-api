package br.com.alexsoares.gestaoeventos.domain.exceptions;

public class InvalidEventStateException extends DomainException {

    public static final String CODE = "INVALID_EVENT_STATE";

    public InvalidEventStateException(String message) {
        super(CODE, message);
    }
}
