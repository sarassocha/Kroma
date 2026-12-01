package com.kroma.ecommerce.exception;

/**
 * Se lanza cuando una operacion incumple una regla de negocio
 * (stock insuficiente, la bolsa esta vacia, la solicitud no procede...).
 * El manejador global la traduce a HTTP 400 con el mensaje de la regla.
 */
public class ReglaNegocioException extends IllegalArgumentException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
