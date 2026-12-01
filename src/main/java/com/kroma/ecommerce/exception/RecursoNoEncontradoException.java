package com.kroma.ecommerce.exception;

/**
 * Se lanza cuando un recurso pedido no existe en el catalogo o en la base.
 * El manejador global la traduce a HTTP 404, de modo que los servicios
 * no necesitan conocer codigos HTTP.
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
