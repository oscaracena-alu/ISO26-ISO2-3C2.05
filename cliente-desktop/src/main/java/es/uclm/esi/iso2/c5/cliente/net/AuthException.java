package es.uclm.esi.iso2.c5.cliente.net;

/**
 * Error controlado de autenticación.
 *
 * El {@link Kind} permite al controlador decidir el mensaje de interfaz sin
 * acoplarse a códigos HTTP concretos.
 */
public class AuthException extends Exception {

    public enum Kind {
        /** HTTP 401: credenciales incorrectas. */
        INVALID_CREDENTIALS,
        /** HTTP 403: cuenta bloqueada o inactiva. */
        ACCOUNT_LOCKED,
        /** HTTP 400: payload inválido. */
        VALIDATION_ERROR,
        /** HTTP 5xx: error interno del servidor. */
        SERVER_ERROR,
        /** Fallo de red, DNS, timeout o conexión rechazada. */
        CONNECTIVITY_ERROR,
        /** Respuesta no esperada o contrato incumplido. */
        UNEXPECTED_RESPONSE
    }

    private final Kind kind;
    private final int httpStatus;

    public AuthException(Kind kind, String message) {
        this(kind, -1, message, null);
    }

    public AuthException(Kind kind, String message, Throwable cause) {
        this(kind, -1, message, cause);
    }

    public AuthException(Kind kind, int httpStatus, String message) {
        this(kind, httpStatus, message, null);
    }

    public AuthException(Kind kind, int httpStatus, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
        this.httpStatus = httpStatus;
    }

    public Kind getKind() {
        return kind;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
