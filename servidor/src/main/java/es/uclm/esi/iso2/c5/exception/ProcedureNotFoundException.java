package es.uclm.esi.iso2.c5.exception;

/**
 * Exception thrown when no procedure exists with the specified ID.
 * Mapped to HTTP 404 Not Found.
 */
public class ProcedureNotFoundException extends RuntimeException {

    public ProcedureNotFoundException(String message) {
        super(message);
    }
}