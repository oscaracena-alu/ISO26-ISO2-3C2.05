package es.uclm.esi.iso2.c5.cliente.security;

/**
 * Error de escritura del almacén local de sesión.
 */
public class TokenPersistenceException extends RuntimeException {

    public TokenPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
