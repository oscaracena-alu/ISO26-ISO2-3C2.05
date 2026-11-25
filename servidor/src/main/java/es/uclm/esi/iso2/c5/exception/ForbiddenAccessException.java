package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando un usuario autenticado carece del rol requerido para acceder al recurso.
 */
public class ForbiddenAccessException extends RuntimeException {

    public ForbiddenAccessException(String message) {
        super(message);
    }
}
