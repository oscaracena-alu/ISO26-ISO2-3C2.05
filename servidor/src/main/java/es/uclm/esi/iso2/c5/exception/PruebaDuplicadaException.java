package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando se intenta crear una prueba con un nombre existente.
 * Se mapea a HTTP 409 Conflict.
 */
public class PruebaDuplicadaException extends RuntimeException {

    public PruebaDuplicadaException(String message) {
        super(message);
    }
}
