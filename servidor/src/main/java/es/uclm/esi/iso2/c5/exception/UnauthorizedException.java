package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando una petición carece de token JWT válido.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
