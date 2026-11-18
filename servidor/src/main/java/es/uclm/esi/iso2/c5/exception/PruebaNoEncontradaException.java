package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando no existe una prueba con el identificador indicado.
 * Se mapea a HTTP 404 Not Found.
 */
public class PruebaNoEncontradaException extends RuntimeException {

    public PruebaNoEncontradaException(String message) {
        super(message);
    }
}
