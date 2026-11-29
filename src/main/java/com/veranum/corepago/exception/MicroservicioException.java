package com.veranum.corepago.exception;

import org.springframework.http.HttpStatus;

public class MicroservicioException extends RuntimeException {

    private final HttpStatus status;

    public MicroservicioException(
            HttpStatus status, String message) {

        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
