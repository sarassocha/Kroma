package com.kroma.ecommerce.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.kroma.ecommerce.exception.RecursoNoEncontradoException;
import com.kroma.ecommerce.exception.ReglaNegocioException;

/**
 * Manejo centralizado de errores (4.1: codificacion).
 *
 * Los servicios lanzan excepciones de dominio y aqui se traducen a HTTP.
 * Esa traduccion vive en un solo lugar, de modo que ningun servicio conoce
 * codigos HTTP y ningun controlador repite try/catch.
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
        return respuesta(HttpStatus.BAD_REQUEST,
                detalle.isBlank() ? "Datos de entrada invalidos." : detalle);
    }

    /** Recurso inexistente (producto, pedido, item de la bolsa): 404. */
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> manejarNoEncontrado(RecursoNoEncontradoException ex) {
        return respuesta(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /** Regla de negocio incumplida (stock, plazo de garantia...): 400. */
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<Map<String, Object>> manejarReglaNegocio(ReglaNegocioException ex) {
        return respuesta(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Cualquier IllegalArgumentException no clasificada por las entidades: 400. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> manejarArgumento(IllegalArgumentException ex) {
        return respuesta(HttpStatus.BAD_REQUEST,
                ex.getMessage() != null ? ex.getMessage() : "Solicitud invalida.");
    }

    private ResponseEntity<Map<String, Object>> respuesta(HttpStatus status, String mensaje) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", false);
        body.put("mensaje", mensaje != null ? mensaje : "Solicitud invalida.");
        return ResponseEntity.status(status).body(body);
    }
}
