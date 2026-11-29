package com.veranum.corepago.exception;

import com.veranum.corepago.dto.ApiResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> manejarValidaciones(
            MethodArgumentNotValidException ex) {

        Map<String, String> errores = new HashMap<>();

        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errores.put(
                    error.getField(),
                    error.getDefaultMessage()
            );
        }

        return ResponseEntity.badRequest().body(
                new ApiResponse<>(
                        400,
                        "Errores de validación",
                        true,
                        errores
                )
        );
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> manejarNoEncontrado(
            ResourceNotFoundException ex) {

        return ResponseEntity.status(
                HttpStatus.NOT_FOUND
        ).body(
                new ApiResponse<>(
                        404,
                        ex.getMessage(),
                        true,
                        null
                )
        );
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Object>> manejarNegocio(
            BusinessException ex) {

        return ResponseEntity.badRequest().body(
                new ApiResponse<>(
                        400,
                        ex.getMessage(),
                        true,
                        null
                )
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> manejarGeneral(
            Exception ex) {

        return ResponseEntity.status(
                HttpStatus.INTERNAL_SERVER_ERROR
        ).body(
                new ApiResponse<>(
                        500,
                        "Error interno del servidor",
                        true,
                        null
                )
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Object>> manejarAccesoDenegado(
            AccessDeniedException ex) {

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiResponse<>(
                    403,
                    ex.getMessage(),
                    true,
                    null
                ));
    }

    @ExceptionHandler(MicroservicioException.class)
    public ResponseEntity<ApiResponse<Object>> manejarMicroservicio(
            MicroservicioException ex) {

        ResponseEntity.BodyBuilder response =
            ResponseEntity.status(ex.getStatus());

        if (ex.getStatus() == HttpStatus.UNAUTHORIZED) {
            response.header(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        }

        return response.body(new ApiResponse<>(
            ex.getStatus().value(),
            ex.getMessage(),
            true,
            null
        ));
    }
}
