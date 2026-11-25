package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando los criterios de búsqueda de pacientes incumplen el formato o dominio válido.
 */
public class InvalidSearchCriteriaException extends RuntimeException {

    public InvalidSearchCriteriaException(String message) {
        super(message);
    }
}
