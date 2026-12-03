package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando las credenciales no son válidas o el usuario no existe.
 * Se mapea a HTTP 401 Unauthorized.
 */
public class BadCredentialsException extends RuntimeException {

    public BadCredentialsException(String message) {
        super(message);
    }
}
