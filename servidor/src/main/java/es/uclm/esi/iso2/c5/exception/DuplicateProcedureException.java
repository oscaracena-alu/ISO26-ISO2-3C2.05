package es.uclm.esi.iso2.c5.exception;

/**
 * Exception thrown when attempting to create or update a procedure
 * with a name that already exists.
 * Mapped to HTTP 409 Conflict.
 */
public class DuplicateProcedureException extends RuntimeException {

    public DuplicateProcedureException(String message) {
        super(message);
    }
}