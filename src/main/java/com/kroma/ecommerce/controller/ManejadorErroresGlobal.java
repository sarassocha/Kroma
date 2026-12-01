package com.kroma.ecommerce.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Manejo centralizado de errores (4.1: codificacion).
 * Evita repetir try/catch en cada endpoint y garantiza que toda
 * entrada invalida devuelva un 400 uniforme con mensaje legible,
 * en lugar de un 500 con un stacktrace.
 */
@RestControllerAdvice(basePackages = "com.kroma.ecommerce.controller")
public class ManejadorErroresGlobal {

    /** Errores de validacion de DTOs (@Valid): 400 con el detalle por campo. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> manejarValidacion(MethodArgumentNotValidException ex) {
        String detalle = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining(" "));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", false);
        body.put("mensaje", detalle.isBlank() ? "Datos de entrada invalidos." : detalle);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /** Reglas de negocio (validar() de las entidades): 400 en lugar de 500. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> manejarReglaNegocio(IllegalArgumentException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", false);
        body.put("mensaje", ex.getMessage() != null ? ex.getMessage() : "Solicitud invalida.");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
}
