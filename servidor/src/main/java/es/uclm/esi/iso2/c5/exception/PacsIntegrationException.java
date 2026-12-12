package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando el PACS/WADO no está disponible o devuelve una respuesta inválida
 * (CU-MED-07). Se traduce a {@code 502 Bad Gateway}.
 */
public class PacsIntegrationException extends RuntimeException {

    public PacsIntegrationException(String message) {
        super(message);
    }

    public PacsIntegrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
