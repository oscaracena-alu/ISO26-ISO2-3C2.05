package es.uclm.esi.iso2.c5.exception;

/**
 * Excepción lanzada cuando no existe la prescripción indicada (CU-ADM-04).
 */
public class PrescriptionNotFoundException extends RuntimeException {

    public PrescriptionNotFoundException(String message) {
        super(message);
    }
}
